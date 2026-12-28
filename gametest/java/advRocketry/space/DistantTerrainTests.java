package advRocketry.space;

import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class DistantTerrainTests {
    private static final int CENTER = DistantTerrainRing.COUNT / 2;

    private static DistantTerrain.Area sampled(ServerLevel level, int x, int z) {
        long begin = System.nanoTime();
        var area = DistantTerrain.area(level, new DistantTerrain.Key(level.dimension(), x, z));
        level.getServer().managedBlock(area.work::isDone);
        LogUtils.getLogger()
                .info(
                        "Distant terrain of {} took {} ms",
                        level.dimension().location(),
                        (System.nanoTime() - begin) / 1000000);
        area.update(level.getServer().getTickCount() + 1000);
        return area;
    }

    @GameTest(template = "empty", batch = "distantTerrain", timeoutTicks = 600)
    public static void distantTerrainMatchesGeneratedGround(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var luna = GalaxyData.get(server).planets.values().stream()
                .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                .findFirst()
                .orElseThrow();
        for (ServerLevel level : new ServerLevel[] {PlanetRuntime.create(server, luna), server.overworld()}) {
            int x = 640000, z = -640000;
            var area = sampled(level, x, z);
            int spacing = DistantTerrainRing.spacing(1), worst = 0, total = 0, count = 0;
            var ring = area.rings[1];
            helper.assertTrue(level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null, "Sampling loaded the ground");
            for (int step = -2; step <= 2; step++) {
                int blockX = x + step * 4 * spacing;
                var chunk = level.getChunk(blockX >> 4, z >> 4);
                int real = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX, z) + 1;
                int difference = Math.abs(ring.heights()[CENTER + step * 4] - Math.max(real, level.getSeaLevel()));
                if (real < level.getSeaLevel()) difference = 0;
                worst = Math.max(worst, difference);
                total += difference;
                count++;
            }
            LogUtils.getLogger()
                    .info(
                            "Distant terrain of {} differs by up to {}, mean {}, palette {}",
                            level.dimension().location(),
                            worst,
                            total / (double) count,
                            Arrays.toString(ring.palette().stream()
                                    .map(surface -> Block.stateById(surface.block()))
                                    .toArray()));
            helper.assertTrue(worst <= 8, "Distant terrain is " + worst + " blocks off the generated ground");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "distantTerrain", timeoutTicks = 600)
    public static void overworldHeightsComeFromTheDepthOfTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        var settings = registries
                .registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var biomes = MultiNoiseBiomeSource.createFromPreset(registries
                .registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var generator = new NoiseBasedChunkGenerator(biomes, settings);
        var random = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 78123);
        var sampler = new DistantTerrain.Sampler(level, generator, random);
        helper.assertTrue(sampler.compare(1500, 500), "The depth of the ground did not match the Overworld");
        int[] errors = new int[100];
        for (int point = 0; point < errors.length; point++) {
            int x = 1500 + (point % 10 - 5) * 300, z = 500 + (point / 10 - 5) * 300;
            errors[point] = Math.abs(sampler.height(x, z)
                    - generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random));
        }
        Arrays.sort(errors);
        long begin = System.nanoTime();
        for (int point = 0; point < 1000; point++) sampler.height(point * 32, 0);
        LogUtils.getLogger()
                .info(
                        "Overworld heights differ by a median of {}, 90% within {}, worst {}, 1000 took {} ms",
                        errors[50], errors[90], errors[99], (System.nanoTime() - begin) / 1000000);
        helper.assertTrue(errors[50] <= 10, "Overworld heights are a median of " + errors[50] + " blocks off");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "distantTerrain", timeoutTicks = 600)
    public static void loadedPlanetGroundShowsItsVisibleSurface(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var luna = GalaxyData.get(server).planets.values().stream()
                .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                .findFirst()
                .orElseThrow();
        ServerLevel level = PlanetRuntime.create(server, luna);
        int x = 560000, z = -560000;
        var chunk = level.getChunk(x >> 4, z >> 4);
        var players = server.getPlayerList();
        int reach = players.getViewDistance();
        DistantTerrainRing ring;
        try {
            players.setViewDistance(8);
            ring = sampled(level, x, z).rings[0];
        } finally {
            players.setViewDistance(reach);
        }
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        Block shown = Block.stateById(ring.palette()
                        .get(Byte.toUnsignedInt(ring.surfaces()[CENTER]))
                        .block())
                .getBlock();
        helper.assertTrue(
                ring.heights()[CENTER] == top + 1
                        && chunk.getBlockState(new BlockPos(x, top, z)).is(shown),
                "Loaded ground shows " + shown + " at " + ring.heights()[CENTER] + " instead of its surface at "
                        + (top + 1));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "distantTerrain", timeoutTicks = 600)
    public static void distantTerrainShowsLoadedBuildsOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int x = 720000, z = 720000;
        var area = sampled(level, x, z);
        DistantTerrainRing before = area.rings[0];
        int far = CENTER + 10;
        for (int build : new int[] {0, 80}) {
            level.getChunk((x + build) >> 4, z >> 4);
            level.setBlock(new BlockPos(x + build, 200, z), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        }
        var players = level.getServer().getPlayerList();
        int reach = players.getViewDistance();
        try {
            players.setViewDistance(2);
            area.update(level.getServer().getTickCount() + 2000);
            helper.assertTrue(
                    area.rings[0].heights()[CENTER] == 201 && area.rings[0].heights()[far] == before.heights()[far],
                    "The build in view was not shown or the one outside the view distance was");
            players.setViewDistance(8);
            area.update(level.getServer().getTickCount() + 3000);
        } finally {
            players.setViewDistance(reach);
        }
        DistantTerrainRing after = area.rings[0];
        helper.assertTrue(
                after.heights()[far] == 201
                        && Block.stateById(after.palette()
                                        .get(Byte.toUnsignedInt(after.surfaces()[far]))
                                        .block())
                                .is(Blocks.GOLD_BLOCK),
                "A build in view was not sampled");
        helper.assertTrue(
                level.getChunkSource().getChunkNow((x >> 4) + 2, (z >> 4) + 4) == null, "Sampling loaded more ground");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        DistantTerrainRing.CODEC.encode(buffer, after);
        LogUtils.getLogger().info("Distant terrain ring takes {} bytes", buffer.readableBytes());
        DistantTerrainRing read = DistantTerrainRing.CODEC.decode(buffer);
        helper.assertTrue(
                Arrays.equals(read.heights(), after.heights())
                        && Arrays.equals(read.surfaces(), after.surfaces())
                        && read.palette().equals(after.palette())
                        && buffer.readableBytes() == 0,
                "A terrain ring changed on its way to the client");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void distantTerrainFitsItsNetworkBudget(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<DistantTerrainRing.Surface> palette = new ArrayList<>();
        for (int entry = 0; entry < DistantTerrainRing.PALETTE_LIMIT; entry++)
            palette.add(new DistantTerrainRing.Surface(1 << 20, 1 << 14));
        var ring = new DistantTerrainRing(
                level.dimension().location(),
                0,
                0,
                0,
                new short[DistantTerrainRing.COUNT],
                new byte[DistantTerrainRing.COUNT],
                palette);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        DistantTerrainRing.CODEC.encode(buffer, ring);
        int largest = buffer.readableBytes();
        buffer.release();
        LogUtils.getLogger().info("The largest terrain ring takes {} bytes", largest);
        helper.assertTrue(
                largest * DistantTerrainRing.RINGS * 2 <= 256 * 1024,
                "Leaving one world for another sends " + largest * DistantTerrainRing.RINGS * 2 + " bytes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aimingFindsTheGroundThatIsDrawn(GameTestHelper helper) {
        for (double radius : new double[] {9000, 64000})
            for (double height : new double[] {-200, -3000})
                for (double[] spot : new double[][] {{0, 0}, {5, -7}, {900, 400}, {-1500, 20}, {60, 2500}}) {
                    if (Math.hypot(spot[0], spot[1]) > Math.sqrt(-2 * radius * height) * .8) continue;
                    Vec3 seen = GroundSight.place(spot[0], height, spot[1], radius);
                    Vec3 found = GroundSight.ground(seen, radius, (x, z) -> height);
                    helper.assertTrue(
                            found != null && Math.hypot(found.x - spot[0], found.z - spot[1]) < .01,
                            "Aimed at " + spot[0] + ", " + spot[1] + " but found " + found);
                    DoubleBinaryOperator hills = (x, z) -> height + 40 * Math.sin(x / 200) * Math.cos(z / 300);
                    seen = GroundSight.place(spot[0], hills.applyAsDouble(spot[0], spot[1]), spot[1], radius);
                    found = GroundSight.ground(seen, radius, hills);
                    helper.assertTrue(found != null, "No ground was found on hills");
                    Vec3 shown = GroundSight.place(found.x, found.y, found.z, radius);
                    helper.assertTrue(
                            shown.normalize().distanceTo(seen.normalize()) < 1e-5
                                    && Math.abs(found.y - hills.applyAsDouble(found.x, found.z)) < 1e-6
                                    && shown.length() < seen.length() + .5,
                            "On hills aimed at " + spot[0] + ", " + spot[1] + " but found " + found);
                    for (double part = .01; part < .99; part += .01) {
                        double length = shown.length() * part;
                        Vec3 point = seen.normalize().scale(length);
                        double scale = Math.asin(point.horizontalDistance() / radius)
                                * radius
                                / Math.max(1e-9, point.horizontalDistance());
                        double x = point.x * scale, z = point.z * scale;
                        helper.assertTrue(
                                point.y > GroundSight.place(x, hills.applyAsDouble(x, z), z, radius).y - 1,
                                "A nearer hill hides the spot that was found");
                    }
                }
        helper.assertTrue(
                GroundSight.ground(new Vec3(0, 1, 0), 64000, (x, z) -> -200) == null
                        && GroundSight.ground(new Vec3(1, 0, 0), 64000, (x, z) -> -200) == null
                        && GroundSight.ground(new Vec3(0, -1, 0), 64000, (x, z) -> 5) == null
                        && GroundSight.ground(new Vec3(1, -.5, 0), 64000, (x, z) -> x > 100 ? Double.NaN : -200)
                                == null,
                "The sky or missing ground was taken for a landing spot");
        short[] heights = new short[DistantTerrainRing.COUNT];
        for (int point = 0; point < heights.length; point++)
            heights[point] = (short) (point % DistantTerrainRing.POINTS * 8);
        var ring = new DistantTerrainRing(
                helper.getLevel().dimension().location(),
                1600,
                -320,
                0,
                heights,
                new byte[DistantTerrainRing.COUNT],
                List.of());
        helper.assertTrue(
                ring.height(1600, -320) == 256
                        && Math.abs(ring.height(1603, -300) - 259) < 1e-9
                        && ring.height(1600 + 256, -320 + 256) == 512
                        && Double.isNaN(ring.height(1600 + 257, -320))
                        && Double.isNaN(ring.height(Double.NaN, 0)),
                "The height of a spot is wrong");
        helper.succeed();
    }
}
