package advRocketry.space.client;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.client.effects.ShaderCompatibility;
import advRocketry.rocket.RocketEntity;
import advRocketry.space.DistantTerrainRing;
import advRocketry.space.GalaxySync;
import advRocketry.space.Planet;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class DistantTerrainView {
    private static final float RADIUS = 64000;
    private static final float NEAR = 2;
    private static final float FAR = 48000;
    private static final double SHOWN_FROM = 24;
    private static final double SHOWN_BY = 120;
    private static final double LEFT_FROM = 4000;
    private static final double LEFT_BY = 8000;
    private static final double FADE_SECONDS = 1;
    private static final double HAZE = 1 / 9000d;
    private static final double FOG_PUSH = 20;
    private static final int KEPT_LEVELS = 3;
    private static final float PACK_RED = .4f;
    private static final float PACK_GREEN = .3f;
    private static final float PACK_BLUE = .1f;
    private static final double PACK_FOG_PUSH = .6;
    private static final int WATER_DEPTH = 0xB4B4B4;
    private static final int LEAF_GAPS = 0xA8A8A8;

    private static final class Area {
        final int x;
        final int z;
        final DistantTerrainRing[] rings = new DistantTerrainRing[DistantTerrainRing.RINGS];
        final VertexBuffer[] meshes = new VertexBuffer[DistantTerrainRing.RINGS];
        final boolean[] changed = new boolean[DistantTerrainRing.RINGS];

        Area(int x, int z) {
            this.x = x;
            this.z = z;
        }

        boolean received() {
            for (DistantTerrainRing ring : rings) if (ring == null) return false;
            return true;
        }

        boolean build(Minecraft client) {
            boolean complete = true;
            boolean built = false;
            for (int ring = 0; ring < rings.length; ring++) {
                if (changed[ring] && !built) {
                    changed[ring] = false;
                    built = true;
                    upload(client, ring);
                }
                complete &= meshes[ring] != null;
            }
            return complete;
        }

        private void upload(Minecraft client, int ring) {
            if (meshes[ring] == null) meshes[ring] = new VertexBuffer(VertexBuffer.Usage.STATIC);
            BufferBuilder buffer =
                    Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            mesh(client, rings[ring], buffer);
            meshes[ring].bind();
            meshes[ring].upload(buffer.buildOrThrow());
            VertexBuffer.unbind();
        }

        double ground() {
            return rings[0].heights()[DistantTerrainRing.COUNT / 2];
        }

        void close() {
            for (VertexBuffer mesh : meshes) if (mesh != null) mesh.close();
        }
    }

    private static final Map<ResourceLocation, Area> SHOWN = new LinkedHashMap<>(4, .75f, true);
    private static final Map<ResourceLocation, Area> INCOMING = new HashMap<>();
    private static double aboard;
    private static double strength;
    private static long lastFrame;

    private DistantTerrainView() {}

    public static void receive(DistantTerrainRing ring) {
        if (!AdvancedRocketryConfig.distantTerrain()) return;
        Area shown = SHOWN.get(ring.level());
        boolean current = shown != null && shown.x == ring.x() && shown.z == ring.z();
        Area area = current ? shown : INCOMING.get(ring.level());
        if (area == null || area.x != ring.x() || area.z != ring.z()) {
            area = new Area(ring.x(), ring.z());
            INCOMING.put(ring.level(), area);
        }
        area.rings[ring.ring()] = ring;
        area.changed[ring.ring()] = true;
        if (current || !area.received()) return;
        INCOMING.remove(ring.level());
        SHOWN.put(ring.level(), area);
        if (shown != null) shown.close();
        if (SHOWN.size() > KEPT_LEVELS) {
            Iterator<Area> oldest = SHOWN.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
    }

    static void clear() {
        for (Area area : SHOWN.values()) area.close();
        SHOWN.clear();
        INCOMING.clear();
        aboard = 0;
        strength = 0;
    }

    static float fog(Planet planet, float distance) {
        if (strength <= 0) return distance;
        double push = Math.min(FOG_PUSH, 3 / Math.max(1e-6, density(planet) * HAZE) / 256);
        return (float) (distance * (1 + strength * Math.max(0, push - 1)));
    }

    public static int packDistance(int distance) {
        return (int) Math.round(distance * (1 + strength * PACK_FOG_PUSH));
    }

    private static double density(Planet planet) {
        return Math.clamp(planet.atmosphere / 100d, 0, 8);
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || ShaderCompatibility.shadowPass()) return;
        Minecraft client = Minecraft.getInstance();
        long now = System.nanoTime();
        double step = Math.min(.1, (now - lastFrame) / 1e9) / FADE_SECONDS;
        lastFrame = now;
        strength = 0;
        if (client.level == null || client.player == null || !AdvancedRocketryConfig.distantTerrain()) return;
        ResourceLocation level = client.level.dimension().location();
        Area area = SHOWN.get(level);
        Planet planet = GalaxySync.clientPlanet(level);
        var shader = SkyLayerShader.terrain;
        boolean ready = area != null && planet != null && shader != null && area.build(client);
        boolean flying = client.player.getRootVehicle() instanceof RocketEntity rocket && rocket.flight() != 0;
        aboard = ready ? Math.clamp(aboard + (flying ? step : -step), 0, 1) : 0;
        if (aboard <= 0 || hidden(event)) return;
        var camera = event.getCamera().getPosition();
        double away = Math.max(Math.abs(camera.x - area.x), Math.abs(camera.z - area.z));
        strength = aboard
                * (density(planet) == 0 ? 1 : smooth(SHOWN_FROM, SHOWN_BY, camera.y - area.ground()))
                * (1 - smooth(LEFT_FROM, LEFT_BY, away));
        if (strength <= 0) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float[] haze = RenderSystem.getShaderFogColor();
        shader.safeGetUniform("Offset")
                .set((float) (area.x - camera.x), (float) -camera.y, (float) (area.z - camera.z));
        shader.safeGetUniform("Radius").set(RADIUS);
        float day = client.level.getSkyDarken(partial);
        float light = day * .95f + .05f;
        float sun = ShaderCompatibility.shaderPackActive() ? day : 0;
        shader.safeGetUniform("Light")
                .set(light * (1 + sun * PACK_RED), light * (1 + sun * PACK_GREEN), light * (1 + sun * PACK_BLUE));
        shader.safeGetUniform("HazeColor").set(haze[0], haze[1], haze[2]);
        shader.safeGetUniform("Haze").set((float) (density(planet) * HAZE));
        shader.safeGetUniform("HazeStart").set(client.gameRenderer.getRenderDistance());
        RenderSystem.setShaderColor(1, 1, 1, (float) strength);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f projection = distant(event.getProjectionMatrix());
        for (VertexBuffer mesh : area.meshes) {
            mesh.bind();
            mesh.drawWithShader(event.getModelViewMatrix(), projection, shader);
        }
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static boolean hidden(RenderLevelStageEvent event) {
        return event.getCamera().getFluidInCamera() != FogType.NONE
                || event.getCamera().getEntity() instanceof LivingEntity living
                        && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
    }

    private static Matrix4f distant(Matrix4f projection) {
        float scale = (FAR + NEAR) / (FAR - NEAR);
        return new Matrix4f(projection)
                .m02(projection.m03() * scale)
                .m12(projection.m13() * scale)
                .m22(projection.m23() * scale)
                .m32(projection.m33() * scale - 2 * FAR * NEAR / (FAR - NEAR));
    }

    private static double smooth(double from, double to, double value) {
        double part = Math.clamp((value - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    private static void mesh(Minecraft client, DistantTerrainRing ring, BufferBuilder buffer) {
        int spacing = DistantTerrainRing.spacing(ring.ring()), half = DistantTerrainRing.CELLS / 2;
        int[] palette = new int[ring.palette().size()];
        for (int entry = 0; entry < palette.length; entry++)
            palette[entry] = color(client, ring.palette().get(entry), ring.x(), ring.z());
        float[] heights = new float[DistantTerrainRing.COUNT];
        int[] colors = new int[DistantTerrainRing.COUNT];
        for (int point = 0; point < heights.length; point++) heights[point] = ring.heights()[point];
        if (ring.ring() < DistantTerrainRing.RINGS - 1) joinEdges(heights);
        for (int row = 0; row < DistantTerrainRing.POINTS; row++)
            for (int column = 0; column < DistantTerrainRing.POINTS; column++) {
                int point = index(column, row);
                int west = Math.max(0, column - 1), east = Math.min(DistantTerrainRing.CELLS, column + 1);
                int north = Math.max(0, row - 1), south = Math.min(DistantTerrainRing.CELLS, row + 1);
                float slopeX = (heights[index(east, row)] - heights[index(west, row)]) / ((east - west) * spacing);
                float slopeZ =
                        (heights[index(column, south)] - heights[index(column, north)]) / ((south - north) * spacing);
                float shade = .55f + .45f / Mth.sqrt(1 + slopeX * slopeX + slopeZ * slopeZ);
                colors[point] = shaded(palette[Byte.toUnsignedInt(ring.surfaces()[point])], shade);
            }
        int inner = ring.ring() == 0 ? 0 : half / 4;
        for (int row = 0; row < DistantTerrainRing.CELLS; row++)
            for (int column = 0; column < DistantTerrainRing.CELLS; column++) {
                if (column >= half - inner && column < half + inner && row >= half - inner && row < half + inner)
                    continue;
                vertex(buffer, heights, colors, column, row, spacing);
                vertex(buffer, heights, colors, column, row + 1, spacing);
                vertex(buffer, heights, colors, column + 1, row + 1, spacing);
                vertex(buffer, heights, colors, column + 1, row, spacing);
            }
    }

    private static void joinEdges(float[] heights) {
        for (int step = 0; step < DistantTerrainRing.POINTS; step++) {
            if (step % 4 == 0) continue;
            int before = step - step % 4;
            float part = step % 4 / 4f;
            for (int edge = 0; edge <= DistantTerrainRing.CELLS; edge += DistantTerrainRing.CELLS) {
                heights[index(step, edge)] =
                        Mth.lerp(part, heights[index(before, edge)], heights[index(before + 4, edge)]);
                heights[index(edge, step)] =
                        Mth.lerp(part, heights[index(edge, before)], heights[index(edge, before + 4)]);
            }
        }
    }

    private static int index(int column, int row) {
        return row * DistantTerrainRing.POINTS + column;
    }

    private static void vertex(BufferBuilder buffer, float[] heights, int[] colors, int column, int row, int spacing) {
        int point = index(column, row), half = DistantTerrainRing.CELLS / 2;
        buffer.addVertex((column - half) * spacing, heights[point], (row - half) * spacing)
                .setColor(colors[point]);
    }

    private static int shaded(int color, float shade) {
        return 0xFF000000
                | (int) ((color >> 16 & 255) * shade) << 16
                | (int) ((color >> 8 & 255) * shade) << 8
                | (int) ((color & 255) * shade);
    }

    private static int color(Minecraft client, DistantTerrainRing.Surface surface, int x, int z) {
        BlockState state = Block.stateById(surface.block());
        Biome biome =
                client.level.registryAccess().registryOrThrow(Registries.BIOME).byId(surface.biome());
        var shaper = client.getBlockRenderer().getBlockModelShaper();
        TextureAtlasSprite sprite = shaper.getParticleIcon(state);
        int tint = 0xFFFFFF;
        if (!state.getFluidState().isEmpty()) {
            if (biome != null && state.getFluidState().is(FluidTags.WATER))
                tint = multiply(biome.getWaterColor(), WATER_DEPTH);
        } else {
            var quads = shaper.getBlockModel(state)
                    .getQuads(state, Direction.UP, RandomSource.create(42), ModelData.EMPTY, null);
            if (!quads.isEmpty()) {
                BakedQuad quad = quads.getFirst();
                sprite = quad.getSprite();
                if (quad.isTinted()) tint = tint(client, state, biome, quad.getTintIndex(), x, z);
            }
        }
        if (state.is(BlockTags.LEAVES)) tint = multiply(tint, LEAF_GAPS);
        return multiply(average(sprite), tint);
    }

    private static int tint(Minecraft client, BlockState state, @Nullable Biome biome, int index, int x, int z) {
        boolean leaves = state.is(BlockTags.LEAVES);
        if (biome == null || state.is(Blocks.SPRUCE_LEAVES) || state.is(Blocks.BIRCH_LEAVES))
            return client.getBlockColors().getColor(state, null, null, index);
        return leaves ? biome.getFoliageColor() : biome.getGrassColor(x, z);
    }

    private static int average(TextureAtlasSprite sprite) {
        long red = 0, green = 0, blue = 0, count = 0;
        for (int y = 0; y < sprite.contents().height(); y++)
            for (int x = 0; x < sprite.contents().width(); x++) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                if ((pixel >>> 24) < 128) continue;
                red += pixel & 255;
                green += pixel >> 8 & 255;
                blue += pixel >> 16 & 255;
                count++;
            }
        if (count == 0) return 0x808080;
        return (int) (red / count) << 16 | (int) (green / count) << 8 | (int) (blue / count);
    }

    private static int multiply(int first, int second) {
        return (first >> 16 & 255) * (second >> 16 & 255) / 255 << 16
                | (first >> 8 & 255) * (second >> 8 & 255) / 255 << 8
                | (first & 255) * (second & 255) / 255;
    }
}
