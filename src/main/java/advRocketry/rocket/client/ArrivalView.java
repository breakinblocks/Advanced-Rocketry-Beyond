package advRocketry.rocket.client;

import advRocketry.rocket.ArrivalSeen;
import advRocketry.rocket.OrbitalMotion;
import advRocketry.rocket.RocketEntity;
import advRocketry.space.GalaxyData;
import advRocketry.space.GalaxySync;
import advRocketry.space.Planet;
import advRocketry.space.client.OrbitFrame;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class ArrivalView {
    private static final long HOLD_LIMIT = 500_000_000L;
    private static final long SEAT_LIMIT = 1_500_000_000L;
    private static final long FADE = 250_000_000L;
    private static final long LONGEST_STEP = 100_000_000L;
    private static final double JUMP = 128;
    private static final int STEADY_FRAMES = 2;
    private static final int GROUND_REACH = 24;
    private static final float LOOKING_DOWN = 35;

    private static @Nullable RenderTarget picture;
    private static @Nullable ClientLevel left;
    private static final long REPORT_LIMIT = 10_000_000_000L;
    private static @Nullable ClientLevel unreported;
    private static long unreportedSince;
    private static long lastFrame;
    private static long shownFor;
    private static long seatedAt;
    private static long fadingSince;
    private static int steady;
    private static float yaw;
    private static float pitch;
    private static @Nullable Quaterniond turned;
    private static @Nullable Quaterniond upright;
    private static double cover;
    private static @Nullable ClientLevel seenLevel;
    private static @Nullable Vec3 seenAt;

    private ArrivalView() {}

    public static double cover() {
        return cover;
    }

    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        drop();
        unreported = null;
    }

    public static void unload(LevelEvent.Unload event) {
        Minecraft client = Minecraft.getInstance();
        if (!SectionGridReuse.aboard() || event.getLevel() != client.level) return;
        unreported = client.level;
        unreportedSince = System.nanoTime();
        if (client.noRender) return;
        begin(client, client.level);
    }

    public static void jump(RenderFrameEvent.Pre event) {
        Minecraft client = Minecraft.getInstance();
        Vec3 at = client.player != null && SectionGridReuse.aboard() ? client.player.position() : null;
        if (at != null
                && seenAt != null
                && seenLevel == client.level
                && at.distanceToSqr(seenAt) > JUMP * JUMP
                && picture == null
                && client.screen == null
                && !client.noRender) begin(client, null);
        seenLevel = client.level;
        seenAt = at;
    }

    private static void begin(Minecraft client, @Nullable ClientLevel from) {
        copy(client);
        left = from;
        lastFrame = System.nanoTime();
        shownFor = 0;
        seatedAt = 0;
        fadingSince = 0;
        steady = 0;
    }

    public static void frame(RenderFrameEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        RocketEntity rocket =
                client.player != null && client.player.getRootVehicle() instanceof RocketEntity ship ? ship : null;
        if (picture == null || seatedAt != 0) remember(client, rocket);
        if (unreported != null && System.nanoTime() - unreportedSince > REPORT_LIMIT) unreported = null;
        if (unreported != null
                && client.level != unreported
                && rocket != null
                && (picture == null || fadingSince != 0)) {
            unreported = null;
            PacketDistributor.sendToServer(new ArrivalSeen(rocket.getId()));
        }
        if (picture == null) return;
        RenderTarget main = client.getMainRenderTarget();
        boolean otherScreen = client.screen != null && !(client.screen instanceof ReceivingLevelScreen);
        if (client.level == null || otherScreen || picture.width != main.width || picture.height != main.height) {
            drop();
            return;
        }
        long now = System.nanoTime();
        shownFor += Math.min(now - lastFrame, LONGEST_STEP);
        lastFrame = now;
        if (seatedAt == 0 && rocket != null && client.level != left) {
            seatedAt = now;
            look(client, rocket);
        }
        if (fadingSince == 0) {
            boolean shown = seatedAt != 0 && client.screen == null;
            steady = shown && drawn(client) ? steady + 1 : 0;
            if (steady >= STEADY_FRAMES || shown && shownFor > HOLD_LIMIT || shownFor > SEAT_LIMIT)
                fadingSince = shownFor;
        }
        cover = fadingSince == 0 ? 1 : 1 - (shownFor - fadingSince) / (double) FADE;
        if (cover <= 0) drop();
        else draw(client, (float) cover);
    }

    private static void remember(Minecraft client, @Nullable RocketEntity rocket) {
        if (rocket == null) return;
        yaw = client.player.getYRot();
        pitch = client.player.getXRot();
        var attitude = rocket.attitude(1);
        turned = attitude == null ? null : new Quaterniond(attitude);
        var frame = attitude == null || client.level == null ? null : OrbitFrame.of(rocket, client.level.getGameTime());
        upright = frame == null ? null : frame.upright();
    }

    private static void look(Minecraft client, RocketEntity rocket) {
        if (turned != null) {
            Planet planet = GalaxySync.clientPlanet(client.level.dimension().location());
            boolean ground = planet != null && planet.id != GalaxyData.SPACE_ID && upright != null;
            var view = OrbitalMotion.view(
                    ground ? new Quaterniond(upright).conjugate().mul(turned) : turned, yaw, pitch);
            yaw = (float) view.x;
            pitch = (float) view.y;
        } else if (rocket.navigation() != null && rocket.navigation().orbital()) yaw -= rocket.navigation().yaw;
        client.player.setYRot(yaw);
        client.player.yRotO = yaw;
        client.player.setYHeadRot(yaw);
        client.player.setXRot(pitch);
        client.player.xRotO = pitch;
    }

    private static boolean drawn(Minecraft client) {
        var center = client.player.chunkPosition();
        var under = client.level.getChunkSource().getChunkNow(center.x, center.z);
        if (under == null) return false;
        if (under.getHighestFilledSectionIndex() < 0 || client.player.getXRot() < LOOKING_DOWN) return true;
        if (!SectionGridReuse.gridInUse(client)) return surfaceDrawn(client);
        boolean visible = false;
        for (var section : client.levelRenderer.visibleSections) {
            double x = section.getOrigin().getX() + 8 - client.player.getX();
            double z = section.getOrigin().getZ() + 8 - client.player.getZ();
            if (x * x + z * z > GROUND_REACH * GROUND_REACH) continue;
            if (section.getCompiled() == CompiledSection.UNCOMPILED) return false;
            visible |= !section.getCompiled().hasNoRenderableLayers();
        }
        return visible;
    }

    private static boolean surfaceDrawn(Minecraft client) {
        var center = client.player.chunkPosition();
        int reach = SectionPos.blockToSectionCoord(GROUND_REACH);
        boolean visible = false;
        for (int x = center.x - reach; x <= center.x + reach; x++) {
            for (int z = center.z - reach; z <= center.z + reach; z++) {
                var chunk = client.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) return false;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8);
                if (top < client.level.getMinBuildHeight()) continue;
                var surface = SectionPos.of(x, SectionPos.blockToSectionCoord(top), z);
                if (!client.levelRenderer.getFrustum().isVisible(new AABB(surface.origin()).expandTowards(15, 15, 15)))
                    continue;
                if (!client.levelRenderer.isSectionCompiled(surface.origin())) return false;
                visible = true;
            }
        }
        return visible;
    }

    private static void copy(Minecraft client) {
        RenderTarget main = client.getMainRenderTarget();
        if (picture == null || picture.width != main.width || picture.height != main.height) {
            drop();
            picture = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, picture.frameBufferId);
        GlStateManager._glBlitFrameBuffer(
                0,
                0,
                main.width,
                main.height,
                0,
                0,
                main.width,
                main.height,
                GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_NEAREST);
        picture.bindWrite(false);
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0, 0, 0, 1);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.colorMask(true, true, true, true);
        main.bindWrite(true);
    }

    private static void drop() {
        if (picture != null) picture.destroyBuffers();
        picture = null;
        left = null;
        cover = 0;
    }

    private static void draw(Minecraft client, float alpha) {
        client.getMainRenderTarget().bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.getModelViewStack().pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, picture.getColorTextureId());
        var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        quad.addVertex(-1, -1, 0).setUv(0, 0);
        quad.addVertex(1, -1, 0).setUv(1, 0);
        quad.addVertex(1, 1, 0).setUv(1, 1);
        quad.addVertex(-1, 1, 0).setUv(0, 1);
        BufferUploader.drawWithShader(quad.buildOrThrow());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
}
