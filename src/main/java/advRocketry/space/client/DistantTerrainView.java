package advRocketry.space.client;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.AdvancedRocketryConfig.TerrainDetail;
import advRocketry.client.effects.ShaderCompatibility;
import advRocketry.rocket.RocketEntity;
import advRocketry.rocket.SpaceNavigation;
import advRocketry.rocket.client.ArrivalView;
import advRocketry.space.DistantTerrainRing;
import advRocketry.space.GalaxyData;
import advRocketry.space.GalaxySync;
import advRocketry.space.GroundSight;
import advRocketry.space.Planet;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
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
    private static final double LEAVE_SECONDS = 6;
    private static final double GLOBE_FROM = .75;
    private static final double GLOBE_BY = 1.08;
    private static final double GLOBE_SOLID = .12;
    private static final double ARRIVAL_HEIGHT = 200;
    private static final double MESH_REACH = 15500;
    private static final double FOLLOW_RATE = 8;
    private static final double SLIDE_RATE = 2.5;
    private static final int WATER_DEPTH = 0xB4B4B4;
    private static final int LEAF_GAPS = 0xA8A8A8;

    private static final class Area {
        final int x;
        final int z;
        final DistantTerrainRing[] rings = new DistantTerrainRing[DistantTerrainRing.RINGS];
        final VertexBuffer[] meshes = new VertexBuffer[DistantTerrainRing.RINGS];
        final boolean[] changed = new boolean[DistantTerrainRing.RINGS];
        int step;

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
            int wanted = AdvancedRocketryConfig.distantTerrain().step();
            if (step != wanted) Arrays.fill(changed, true);
            step = wanted;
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
            mesh(client, rings[ring], step, buffer);
            meshes[ring].bind();
            meshes[ring].upload(buffer.buildOrThrow());
            VertexBuffer.unbind();
        }

        double ground() {
            short[] heights = rings[0].heights();
            if (heights[DistantTerrainRing.COUNT / 2] != DistantTerrainRing.EMPTY)
                return heights[DistantTerrainRing.COUNT / 2];
            for (short height : heights) if (height != DistantTerrainRing.EMPTY) return height;
            return 0;
        }

        double height(double blockX, double blockZ) {
            for (DistantTerrainRing ring : rings) {
                double height = ring.height(blockX, blockZ);
                if (Double.isFinite(height)) return height;
            }
            return Double.NaN;
        }

        void close() {
            for (VertexBuffer mesh : meshes) if (mesh != null) mesh.close();
        }
    }

    private static final Map<ResourceLocation, Area> SHOWN = new LinkedHashMap<>(4, .75f, true);
    private static final Map<ResourceLocation, Area> INCOMING = new HashMap<>();

    private record Departure(ResourceLocation level, double x, double height, double z, float[] light, float[] haze) {}

    public record Spot(int planet, int x, int z) {}

    public record Mark(float x, float y, float width, float height) {}

    private static @Nullable Departure departure;
    private static @Nullable Spot aimed;
    private static @Nullable Mark mark;
    private static int below = Integer.MIN_VALUE;
    private static double belowX;
    private static double belowZ;
    private static double driftX;
    private static double driftZ;
    private static double leaving;
    private static double nearness;
    private static double aboard;
    private static double strength;
    private static long lastFrame;

    private DistantTerrainView() {}

    public static void receive(DistantTerrainRing ring) {
        Area shown = SHOWN.get(ring.level());
        boolean current = shown != null && shown.x == ring.x() && shown.z == ring.z();
        Area next = INCOMING.get(ring.level());
        if (next != null && (next.x != ring.x() || next.z != ring.z())) {
            INCOMING.remove(ring.level()).close();
            next = null;
        }
        Area area = current ? shown : next;
        if (area == null) {
            area = new Area(ring.x(), ring.z());
            INCOMING.put(ring.level(), area);
        }
        area.rings[ring.ring()] = ring;
        area.changed[ring.ring()] = true;
        if (!current && shown == null && area.received()) show(ring.level(), area);
    }

    private static void show(ResourceLocation level, Area area) {
        INCOMING.remove(level);
        Area shown = SHOWN.put(level, area);
        if (shown != null) shown.close();
        if (SHOWN.size() > KEPT_LEVELS) {
            Iterator<Area> oldest = SHOWN.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
    }

    private static @Nullable Area latest(Minecraft client, @Nullable ResourceLocation level) {
        if (level == null) return null;
        Area next = INCOMING.get(level);
        if (next != null && next.received() && next.build(client)) show(level, next);
        return SHOWN.get(level);
    }

    public static void recolor() {
        for (Area area : SHOWN.values()) Arrays.fill(area.changed, true);
        for (Area area : INCOMING.values())
            for (int ring = 0; ring < area.rings.length; ring++) area.changed[ring] |= area.rings[ring] != null;
    }

    static void clear() {
        for (Area area : SHOWN.values()) area.close();
        for (Area area : INCOMING.values()) area.close();
        SHOWN.clear();
        INCOMING.clear();
        aboard = 0;
        strength = 0;
        departure = null;
        leaving = 0;
        nearness = 0;
    }

    public static @Nullable Spot aimed() {
        return aimed;
    }

    public static @Nullable Mark mark() {
        return mark;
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
        double seconds = Math.min(.1, (now - lastFrame) / 1e9);
        double step = seconds / FADE_SECONDS;
        lastFrame = now;
        strength = 0;
        aimed = null;
        mark = null;
        if (client.level == null
                || client.player == null
                || AdvancedRocketryConfig.distantTerrain() == TerrainDetail.OFF) return;
        ResourceLocation level = client.level.dimension().location();
        Planet planet = GalaxySync.clientPlanet(level);
        if (planet != null && planet.id == GalaxyData.SPACE_ID) {
            aboard = 0;
            orbit(event, client, seconds);
            return;
        }
        nearness = 0;
        Area area = latest(client, level);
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
        float[] light = light(client.level.getSkyDarken(partial));
        departure = new Departure(
                level, camera.x, camera.y - area.ground(), camera.z, light, new float[] {haze[0], haze[1], haze[2]});
        leaving = 1;
        shader.safeGetUniform("Offset")
                .set((float) (area.x - camera.x), (float) -camera.y, (float) (area.z - camera.z));
        shader.safeGetUniform("Radius").set(RADIUS);
        shader.safeGetUniform("Sun").set(0f, 1f, 0f, 0f);
        shader.safeGetUniform("Light").set(light[0], light[1], light[2]);
        shader.safeGetUniform("HazeColor").set(haze[0], haze[1], haze[2]);
        shader.safeGetUniform("Haze").set((float) (density(planet) * HAZE));
        shader.safeGetUniform("HazeStart").set(client.gameRenderer.getRenderDistance());
        draw(event, area, shader, event.getModelViewMatrix(), strength);
    }

    private static void orbit(RenderLevelStageEvent event, Minecraft client, double seconds) {
        if (ArrivalView.cover() < 1) leaving = Math.max(0, leaving - seconds / LEAVE_SECONDS);
        var shader = SkyLayerShader.terrain;
        double ticks =
                client.level.getGameTime() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        OrbitFrame frame =
                client.player.getRootVehicle() instanceof RocketEntity rocket ? OrbitFrame.of(rocket, ticks) : null;
        Area area = frame == null ? null : latest(client, level(frame.body()));
        if (area == null || shader == null || !area.build(client)) {
            nearness = 0;
            return;
        }
        boolean left = departure != null && leaving > 0 && area == SHOWN.get(departure.level());
        double radii = frame.distance() / SpaceNavigation.radius(frame.body(), false);
        double wanted = Math.max(1 - smooth(GLOBE_FROM, GLOBE_BY, radii), left ? smooth(0, 1, leaving) : 0);
        nearness = left && ArrivalView.cover() > 0
                ? wanted
                : nearness + (wanted - nearness) * (1 - Math.exp(-seconds * FOLLOW_RATE));
        if (nearness < .001 || hidden(event)) return;
        var landing =
                ((RocketEntity) client.player.getRootVehicle()).navigation().landing();
        if (landing != null && landing.planet() != frame.body().id) landing = null;
        if (!left)
            slide(
                    frame.body(),
                    landing == null ? area.x : landing.x(),
                    landing == null ? area.z : landing.z(),
                    seconds);
        double height = left ? Math.max(1, departure.height()) : ARRIVAL_HEIGHT;
        double angle = Mth.lerp(
                Math.clamp((nearness - GLOBE_SOLID) / (1 - GLOBE_SOLID), 0, 1),
                PlanetSky.globeAngle(frame.body(), frame.distance()),
                Math.asin(RADIUS / (RADIUS + height)));
        double radius = Math.min(RADIUS, MESH_REACH / (Math.PI / 2 - angle));
        double altitude = radius * (1 / Math.sin(angle) - 1);
        float[] light = left ? departure.light() : light(skyLight(client, frame.body()));
        float[] haze = left ? departure.haze() : haze(frame.body(), light);
        Quaternionf upright = new Quaternionf(frame.upright());
        Vector3f sun =
                new Quaternionf(upright).conjugate().transform(frame.sun().toVector3f());
        double east = (area.x - (left ? departure.x() : belowX)) * nearness;
        double south = (area.z - (left ? departure.z() : belowZ)) * nearness;
        double drop = area.ground() + altitude;
        shader.safeGetUniform("Offset").set((float) east, (float) -drop, (float) south);
        shader.safeGetUniform("Radius").set((float) radius);
        shader.safeGetUniform("Sun").set(sun.x, sun.y, sun.z, (float) (1 - nearness));
        shader.safeGetUniform("Light").set(light[0], light[1], light[2]);
        shader.safeGetUniform("HazeColor").set(haze[0], haze[1], haze[2]);
        shader.safeGetUniform("Haze").set((float) (density(frame.body()) * HAZE * nearness));
        shader.safeGetUniform("HazeStart").set(client.gameRenderer.getRenderDistance());
        Matrix4f view = new Matrix4f(event.getModelViewMatrix()).rotate(upright);
        draw(event, area, shader, view, smooth(0, GLOBE_SOLID, nearness));
        if (left || nearness < GLOBE_SOLID) return;
        double fromX = area.x - east, fromZ = area.z - south;
        Vec3 look = new Vec3(new Quaternionf(upright)
                .conjugate()
                .transform(new Vector3f(event.getCamera().getLookVector())));
        Vec3 hit = GroundSight.ground(look, radius, (x, z) -> area.height(fromX + x, fromZ + z) - drop);
        if (hit != null) aimed = new Spot(frame.body().id, Mth.floor(fromX + hit.x), Mth.floor(fromZ + hit.z));
        if (landing == null) return;
        double ground = area.height(landing.x(), landing.z()) - drop;
        if (!Double.isFinite(ground)) return;
        var hull = ((RocketEntity) client.player.getRootVehicle()).structure();
        Matrix4f screen = new Matrix4f(distant(event.getProjectionMatrix())).mul(view);
        mark = outline(
                screen,
                landing.x() - fromX,
                ground,
                landing.z() - fromZ,
                radius,
                Math.max(hull.width, hull.depth) / 2d);
    }

    private static void slide(Planet body, double x, double z, double seconds) {
        if (below != body.id || nearness < GLOBE_SOLID || AdvancedRocketryConfig.reducedMotion()) {
            below = body.id;
            belowX = x;
            belowZ = z;
            driftX = driftZ = 0;
            return;
        }
        driftX += ((x - belowX) * SLIDE_RATE - 2 * driftX) * SLIDE_RATE * seconds;
        driftZ += ((z - belowZ) * SLIDE_RATE - 2 * driftZ) * SLIDE_RATE * seconds;
        belowX += driftX * seconds;
        belowZ += driftZ * seconds;
    }

    private static @Nullable Mark outline(
            Matrix4f screen, double east, double height, double south, double radius, double half) {
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = Float.MAX_VALUE, top = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            Vec3 point = GroundSight.place(
                    east + ((corner & 1) == 0 ? -half : half),
                    height,
                    south + ((corner & 2) == 0 ? -half : half),
                    radius);
            Vector4f seen = screen.transform(new Vector4f((float) point.x, (float) point.y, (float) point.z, 1));
            if (seen.w <= 0) return null;
            left = Math.min(left, seen.x / seen.w);
            right = Math.max(right, seen.x / seen.w);
            bottom = Math.min(bottom, seen.y / seen.w);
            top = Math.max(top, seen.y / seen.w);
        }
        return new Mark((left + right + 2) / 4, (2 - bottom - top) / 4, (right - left) / 2, (top - bottom) / 2);
    }

    private static @Nullable ResourceLocation level(Planet body) {
        for (ResourceLocation level : SHOWN.keySet()) {
            Planet planet = GalaxySync.clientPlanet(level);
            if (planet != null && planet.id == body.id) return level;
        }
        return null;
    }

    private static float[] light(float day) {
        float light = day * .95f + .05f;
        float sun = ShaderCompatibility.shaderPackActive() ? day : 0;
        return new float[] {light * (1 + sun * PACK_RED), light * (1 + sun * PACK_GREEN), light * (1 + sun * PACK_BLUE)
        };
    }

    private static float skyLight(Minecraft client, Planet body) {
        Planet space = GalaxySync.clientPlanet(client.level.dimension().location());
        double time = (client.level.getDayTime() - space.dayTimeOffset) * (double) space.rotationPeriod / 24000;
        long day = Math.floorMod((long) (time * 24000 / body.rotationPeriod) + body.dayTimeOffset, 24000L);
        double part = Mth.frac(day / 24000d - .25);
        float angle = (float) (part * 2 + .5 - Math.cos(part * Math.PI) / 2) / 3;
        return Mth.clamp(Mth.cos(angle * Mth.TWO_PI) * 2 + .2f, 0, 1) * .8f + .2f;
    }

    private static float[] haze(Planet body, float[] light) {
        if (body.atmosphere == 0) return new float[3];
        Vec3 color = Vec3.fromRGB24(body.fogColor);
        float bright = Math.min(1, light[2]);
        return new float[] {(float) color.x * bright, (float) color.y * bright, (float) color.z * bright};
    }

    private static void draw(
            RenderLevelStageEvent event, Area area, ShaderInstance shader, Matrix4f view, double alpha) {
        RenderSystem.setShaderColor(1, 1, 1, (float) alpha);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f projection = distant(event.getProjectionMatrix());
        for (VertexBuffer mesh : area.meshes) {
            mesh.bind();
            mesh.drawWithShader(view, projection, shader);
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

    private static void mesh(Minecraft client, DistantTerrainRing ring, int step, BufferBuilder buffer) {
        int spacing = DistantTerrainRing.spacing(ring.ring()), half = DistantTerrainRing.CELLS / 2;
        int[] palette = new int[ring.palette().size()];
        for (int entry = 0; entry < palette.length; entry++)
            palette[entry] = color(client, ring.palette().get(entry), ring.x(), ring.z());
        float[] heights = new float[DistantTerrainRing.COUNT];
        int[] colors = new int[DistantTerrainRing.COUNT];
        for (int point = 0; point < heights.length; point++) {
            short height = ring.heights()[point];
            heights[point] = height == DistantTerrainRing.EMPTY ? Float.NaN : height;
        }
        if (ring.ring() < DistantTerrainRing.RINGS - 1) joinEdges(heights, 4 * step);
        for (int row = 0; row < DistantTerrainRing.POINTS; row++)
            for (int column = 0; column < DistantTerrainRing.POINTS; column++) {
                int point = index(column, row);
                int west = Math.max(0, column - step), east = Math.min(DistantTerrainRing.CELLS, column + step);
                int north = Math.max(0, row - step), south = Math.min(DistantTerrainRing.CELLS, row + step);
                float slopeX = (heights[index(east, row)] - heights[index(west, row)]) / ((east - west) * spacing);
                float slopeZ =
                        (heights[index(column, south)] - heights[index(column, north)]) / ((south - north) * spacing);
                float slope = slopeX * slopeX + slopeZ * slopeZ;
                float shade = .55f + .45f / Mth.sqrt(1 + (Float.isNaN(slope) ? 0 : slope));
                colors[point] = shaded(palette[Byte.toUnsignedInt(ring.surfaces()[point])], shade);
            }
        int inner = ring.ring() == 0 ? 0 : half / 4;
        boolean drawn = false;
        for (int row = 0; row < DistantTerrainRing.CELLS; row += step)
            for (int column = 0; column < DistantTerrainRing.CELLS; column += step) {
                if (column >= half - inner && column < half + inner && row >= half - inner && row < half + inner)
                    continue;
                if (Float.isNaN(heights[index(column, row)]
                        + heights[index(column, row + step)]
                        + heights[index(column + step, row + step)]
                        + heights[index(column + step, row)])) continue;
                drawn = true;
                vertex(buffer, heights, colors, column, row, spacing);
                vertex(buffer, heights, colors, column, row + step, spacing);
                vertex(buffer, heights, colors, column + step, row + step, spacing);
                vertex(buffer, heights, colors, column + step, row, spacing);
            }
        if (!drawn)
            for (int corner = 0; corner < 4; corner++) buffer.addVertex(0, 0, 0).setColor(0);
    }

    private static void joinEdges(float[] heights, int group) {
        for (int step = 0; step < DistantTerrainRing.POINTS; step++) {
            if (step % group == 0) continue;
            int before = step - step % group;
            float part = step % group / (float) group;
            for (int edge = 0; edge <= DistantTerrainRing.CELLS; edge += DistantTerrainRing.CELLS) {
                heights[index(step, edge)] =
                        Mth.lerp(part, heights[index(before, edge)], heights[index(before + group, edge)]);
                heights[index(edge, step)] =
                        Mth.lerp(part, heights[index(edge, before)], heights[index(edge, before + group)]);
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
