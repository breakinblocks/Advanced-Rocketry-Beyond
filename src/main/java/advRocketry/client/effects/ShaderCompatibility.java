package advRocketry.client.effects;

import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Function;
import net.neoforged.fml.ModList;

/** Optional Iris public API bridge without a mandatory shader-loader dependency. */
public final class ShaderCompatibility {
    private record Api(Object instance, Method active, Method shadow) {}

    private record World(
            Method manager,
            Method pipeline,
            Method overriding,
            Method targets,
            Method phase,
            Method views,
            Field bypass) {}

    private static final Api API = findApi();
    private static final World WORLD = findWorld();
    private static boolean failed;
    private static boolean worldFailed;

    private ShaderCompatibility() {}

    private static Api findApi() {
        if (!ModList.get().isLoaded("iris")) return null;
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return new Api(
                    type.getMethod("getInstance").invoke(null),
                    type.getMethod("isShaderPackInUse"),
                    type.getMethod("isRenderingShadowPass"));
        } catch (ReflectiveOperationException error) {
            LogUtils.getLogger().warn("Iris rendering API unavailable", error);
            return null;
        }
    }

    private static World findWorld() {
        if (API == null) return null;
        try {
            Class<?> rendering = Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline");
            return new World(
                    Class.forName("net.irisshaders.iris.Iris").getMethod("getPipelineManager"),
                    Class.forName("net.irisshaders.iris.pipeline.PipelineManager")
                            .getMethod("getPipelineNullable"),
                    rendering.getMethod("shouldOverrideShaders"),
                    rendering.getMethod("getWorldTargets"),
                    rendering.getMethod("getWorldTargetPhase"),
                    Class.forName("net.irisshaders.iris.targets.RenderFramebuffer")
                            .getMethod("getColorViews"),
                    Class.forName("net.irisshaders.iris.vertices.ImmediateState")
                            .getField("bypass"));
        } catch (ReflectiveOperationException error) {
            LogUtils.getLogger()
                    .warn("Iris world targets unavailable, the planet sky is not drawn with shaders", error);
            return null;
        }
    }

    private static GpuTextureView worldView() throws ReflectiveOperationException {
        Object pipeline = WORLD.pipeline().invoke(WORLD.manager().invoke(null));
        if (!WORLD.overriding().getDeclaringClass().isInstance(pipeline)
                || !(boolean) WORLD.overriding().invoke(pipeline)) return null;
        Object phase = WORLD.phase().invoke(pipeline);
        Object targets = WORLD.targets().invoke(pipeline);
        Object framebuffer =
                targets.getClass().getMethod("getFramebuffer", phase.getClass()).invoke(targets, phase);
        var views = (List<?>) WORLD.views().invoke(framebuffer);
        return views.isEmpty() ? null : (GpuTextureView) views.getFirst();
    }

    public static RenderPass worldPass(GpuTextureView main, Function<GpuTextureView, RenderPass> open) {
        if (WORLD == null || worldFailed || !shaderPackActive()) return open.apply(main);
        try {
            GpuTextureView view = worldView();
            if (view == null) return open.apply(main);
            boolean previous = WORLD.bypass().getBoolean(null);
            WORLD.bypass().setBoolean(null, true);
            try {
                return open.apply(view);
            } finally {
                WORLD.bypass().setBoolean(null, previous);
            }
        } catch (ReflectiveOperationException error) {
            worldFailed = true;
            LogUtils.getLogger().warn("Cannot draw into the Iris world target", error);
            return open.apply(main);
        }
    }

    public static void copyShaders(RenderPipeline from, RenderPipeline to) {
        if (API == null) return;
        try {
            Class.forName("net.irisshaders.iris.pipeline.IrisPipelines")
                    .getMethod("copyPipeline", RenderPipeline.class, RenderPipeline.class)
                    .invoke(null, from, to);
        } catch (ReflectiveOperationException error) {
            LogUtils.getLogger().warn("Cannot assign Iris shaders to {}", to.getLocation(), error);
        }
    }

    public static boolean shaderPackActive() {
        return API != null && query(API.active());
    }

    public static boolean shadowPass() {
        return API != null && query(API.shadow());
    }

    private static boolean query(Method method) {
        if (failed) return false;
        try {
            return (boolean) method.invoke(API.instance());
        } catch (ReflectiveOperationException error) {
            failed = true;
            LogUtils.getLogger().warn("Cannot query Iris rendering state", error);
            return false;
        }
    }
}
