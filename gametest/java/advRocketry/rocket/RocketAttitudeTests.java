package advRocketry.rocket;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class RocketAttitudeTests {
    private static final BlockPos SITE = new BlockPos(20480, 0, 20480);

    private static RocketEntity descending(ServerLevel level, BlockPos site, float tilt) {
        var structure = new RocketStructure();
        structure.seats = 1;
        structure.width = 1;
        structure.depth = 1;
        structure.height = 12;
        structure.cells.add(new RocketStructure.Cell(
                BlockPos.ZERO, RocketRegistry.PARTS.get("rocket_motor").get().defaultBlockState(), new CompoundTag()));
        for (int y = 1; y < 11; y++)
            structure.cells.add(new RocketStructure.Cell(
                    new BlockPos(0, y, 0), Blocks.IRON_BLOCK.defaultBlockState(), new CompoundTag()));
        structure.cells.add(new RocketStructure.Cell(
                new BlockPos(0, 11, 0), RocketRegistry.PARTS.get("seat").get().defaultBlockState(), new CompoundTag()));
        level.getChunkAt(site);
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(level);
        rocket.initialize(structure, site);
        rocket.landingY = rocket.findLandingHeight(level);
        rocket.setPos(rocket.getX(), rocket.landingY + 200, rocket.getZ());
        rocket.setYRot(70);
        rocket.sync(RocketEntity.FLIGHT, 2);
        rocket.sync(RocketEntity.TILT, tilt);
        return rocket;
    }

    private static double[] fly(GameTestHelper helper, RocketEntity rocket) {
        double flipStart = -1, flipEnd = -1, previousTilt = rocket.tilt(), touchdown = 0;
        int ticks = 0;
        while (rocket.flight() == 2 && ticks++ < 600) {
            double before = rocket.getY();
            rocket.tick();
            float tilt = rocket.tilt();
            helper.assertTrue(
                    tilt <= previousTilt && previousTilt - tilt <= RocketAttitude.MAX_STEP + .01
                            || rocket.flight() == 0,
                    "The landing flip jumped from " + previousTilt + " to " + tilt);
            if (tilt < 90 && flipStart < 0) flipStart = before - rocket.landingY;
            if (tilt <= 0 && flipEnd < 0) flipEnd = before - rocket.landingY;
            if (rocket.flight() == 2)
                helper.assertTrue(
                        rocket.getBoundingBox().minY > rocket.landingY - 1.01, "The ship swung into the ground");
            else touchdown = before - rocket.getY();
            previousTilt = tilt;
        }
        helper.assertTrue(rocket.flight() == 0, "The ship did not land");
        return new double[] {flipStart, flipEnd, touchdown};
    }

    @GameTest(template = "empty")
    public static void bellyDescentFlipsUprightAndLandsSlowly(GameTestHelper helper) {
        RocketEntity rocket = descending(helper.getLevel(), SITE, RocketAttitude.FLAT);
        helper.assertTrue(
                !rocket.enginesActive() && rocket.getBoundingBox().getYsize() < 1.1,
                "A falling ship was not lying flat with its engines off");
        double[] flight = fly(helper, rocket);
        helper.assertTrue(
                flight[0] < 70 && flight[1] >= RocketAttitude.MIN_UPRIGHT_HEIGHT - 2 && flight[2] < .3,
                "Unexpected landing profile: flip from " + flight[0] + " to " + flight[1] + ", touchdown " + flight[2]);
        helper.assertTrue(
                rocket.tilt() == 0
                        && rocket.getYRot() == 0
                        && rocket.getY() == rocket.landingY
                        && rocket.getBoundingBox().getYsize() > 11.9,
                "The landed ship is not upright on its pad");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nearbyTowerRaisesTheFlip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos site = SITE.offset(512, 0, 0);
        RocketEntity rocket = descending(level, site, RocketAttitude.FLAT);
        BlockPos tower = new BlockPos(site.getX() + 8, rocket.landingY + 60, site.getZ());
        level.setBlockAndUpdate(tower, Blocks.STONE.defaultBlockState());
        try {
            double[] flight = fly(helper, rocket);
            helper.assertTrue(flight[1] > 60, "The flip finished below a nearby tower, at " + flight[1]);
        } finally {
            level.setBlockAndUpdate(tower, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uprightDescentIsUnchanged(GameTestHelper helper) {
        RocketEntity rocket = descending(helper.getLevel(), SITE.offset(1024, 0, 0), 0);
        rocket.verticalSpeed = -.1;
        double y = rocket.getY(), speed = -.1;
        while (rocket.flight() == 2) {
            speed = Math.max(-1, speed - .02);
            y = Math.max(rocket.landingY, y + speed);
            rocket.tick();
            helper.assertTrue(
                    rocket.getY() == y
                            && rocket.tilt() == 0
                            && rocket.getBoundingBox().getYsize() > 11.9,
                    "An ordinary landing changed");
        }
        CompoundTag saved = new CompoundTag();
        rocket.addAdditionalSaveData(saved);
        helper.assertTrue(!saved.contains("tilt"), "An ordinary rocket saved a tilt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ascentAndSeatsMatchTheSpacePose(GameTestHelper helper) {
        helper.assertTrue(
                RocketAttitude.ascent(80, 80, 600) == 0
                        && RocketAttitude.ascent(600, 80, 600) == RocketAttitude.FLAT
                        && RocketAttitude.ascent(520, 80, 600) > 0,
                "The ship does not reach space lying flat");
        AABB hull = new AABB(-.5, 0, -.5, .5, 12, .5);
        helper.assertTrue(
                RocketAttitude.bounds(hull, 90, 0).getZsize() > 11.9
                        && RocketAttitude.bounds(hull, 45, 0).getYsize() < 11,
                "Tilted bounds are wrong");
        RocketEntity rocket = descending(helper.getLevel(), SITE.offset(1536, 0, 0), RocketAttitude.FLAT);
        var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        pilot.startRiding(rocket, true);
        rocket.positionRider(pilot);
        Vec3 arriving = pilot.position().subtract(rocket.position());
        rocket.sync(RocketEntity.FLIGHT, 3);
        rocket.positionRider(pilot);
        Vec3 cruising = pilot.position().subtract(rocket.position());
        helper.assertTrue(
                arriving.distanceTo(cruising) < .001,
                "The seat moved between space and arrival: " + arriving + cruising);
        rocket.sync(RocketEntity.FLIGHT, 2);
        CompoundTag saved = new CompoundTag();
        rocket.addAdditionalSaveData(saved);
        RocketEntity loaded = RocketRegistry.ROCKET.get().create(helper.getLevel());
        loaded.readAdditionalSaveData(saved);
        helper.assertTrue(loaded.tilt() == RocketAttitude.FLAT, "A restart lost the ship's tilt");
        pilot.stopRiding();
        helper.succeed();
    }

    private static RocketStructure hull(int width, int height, int depth, BlockPos... cells) {
        var structure = new RocketStructure();
        structure.seats = 1;
        structure.width = width;
        structure.height = height;
        structure.depth = depth;
        for (BlockPos cell : cells)
            structure.cells.add(
                    new RocketStructure.Cell(cell, Blocks.IRON_BLOCK.defaultBlockState(), new CompoundTag()));
        return structure;
    }

    private static BlockPos[] box(int width, int height, int depth) {
        return BlockPos.betweenClosedStream(0, 0, 0, width - 1, height - 1, depth - 1)
                .map(BlockPos::immutable)
                .toArray(BlockPos[]::new);
    }

    private static void withBlocks(ServerLevel level, Runnable check, BlockPos... blocks) {
        for (BlockPos block : blocks) {
            level.getChunkAt(block);
            level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        }
        try {
            check.run();
        } finally {
            for (BlockPos block : blocks) level.setBlockAndUpdate(block, Blocks.AIR.defaultBlockState());
        }
    }

    @GameTest(template = "empty")
    public static void turningHullHitsOnlyRealBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos site = SITE.offset(2048, 200, 0);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.getChunkAt(site.offset(x * 16, 0, z * 16));
        Vec3 base = Vec3.atBottomCenterOf(site);
        int nose = RocketAttitude.rotate(new Vec3(0, 1, 0), 90, 0).z > 0 ? 1 : -1;
        var tall = new HullClearance(hull(1, 20, 1, box(1, 20, 1)));
        var upright = new HullClearance.Pose(base, 0, 0);
        var flat = new HullClearance.Pose(base, 90, 0);
        helper.assertTrue(!tall.strikes(level, upright, flat), "Open air stopped a turning ship");
        BlockPos[] tower = new BlockPos[20];
        for (int y = 0; y < 20; y++) tower[y] = site.offset(0, y, nose);
        withBlocks(
                level,
                () -> {
                    helper.assertTrue(!tall.overlaps(level, upright), "A tower beside the ship counts as a hit");
                    helper.assertTrue(
                            tall.strikes(level, upright, new HullClearance.Pose(base, 4, 0)),
                            "The ship turned through its launch tower");
                    helper.assertTrue(
                            !tall.strikes(level, upright, new HullClearance.Pose(base.add(0, 1, 0), 0, 0)),
                            "The tower stopped a ship going straight up");
                    helper.assertTrue(
                            !tall.strikes(
                                    level,
                                    new HullClearance.Pose(base.add(0, 21, 0), 0, 0),
                                    new HullClearance.Pose(base.add(0, 21, 0), 90, 0)),
                            "The ship could not turn above the tower");
                },
                tower);
        withBlocks(
                level,
                () -> {
                    helper.assertTrue(
                            !tall.overlaps(level, upright) && !tall.overlaps(level, flat),
                            "The beam blocks the start or the end");
                    helper.assertTrue(tall.strikes(level, upright, flat), "The ship turned through a beam");
                },
                site.offset(0, 11, 11 * nose));
        withBlocks(
                level,
                () -> {
                    helper.assertTrue(!tall.overlaps(level, flat), "The ship does not fit a narrow opening");
                    helper.assertTrue(
                            tall.overlaps(level, new HullClearance.Pose(base, 90, 4)),
                            "The ship fits a narrow opening at an angle");
                },
                site.offset(-1, 0, 15 * nose),
                site.offset(1, 0, 15 * nose),
                site.offset(-1, -1, 15 * nose),
                site.offset(1, -1, 15 * nose));
        BlockPos[] winged = new BlockPos[13];
        for (int y = 0; y < 10; y++) winged[y] = new BlockPos(2, y, 0);
        winged[10] = new BlockPos(3, 2, 0);
        winged[11] = new BlockPos(4, 2, 0);
        winged[12] = new BlockPos(1, 2, 0);
        var wings = new HullClearance(hull(5, 10, 1, winged));
        withBlocks(
                level,
                () -> helper.assertTrue(
                        !wings.overlaps(level, upright), "Empty space beside a narrow nose counts as a hit"),
                site.offset(2, 8, 0));
        withBlocks(
                level,
                () -> helper.assertTrue(wings.overlaps(level, upright), "A wingtip passed through a block"),
                site.offset(2, 2, 0));
        helper.succeed();
    }

    private static void land(GameTestHelper helper, RocketEntity rocket, Runnable eachTick) {
        var hull = new HullClearance(rocket.structure);
        int ticks = 0;
        while (rocket.flight() == 2 && ticks++ < 900) {
            rocket.tick();
            eachTick.run();
            helper.assertTrue(
                    rocket.tilt() <= 0
                            || !hull.overlaps(
                                    helper.getLevel(),
                                    new HullClearance.Pose(rocket.position(), rocket.tilt(), rocket.getYRot())),
                    "The ship went through blocks at height " + (rocket.getY() - rocket.landingY) + ", tilt "
                            + rocket.tilt());
        }
        helper.assertTrue(rocket.flight() == 0 && rocket.tilt() == 0, "The ship did not land upright");
    }

    @GameTest(template = "empty")
    public static void tallAndWideShipsFlipClearOfBuildings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos site = SITE.offset(2560, 0, 0);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) level.getChunkAt(site.offset(x * 16, 0, z * 16));
        RocketEntity tall = descending(level, site, RocketAttitude.FLAT);
        tall.structure = hull(1, 60, 1, box(1, 60, 1));
        Vec3 nose = RocketAttitude.rotate(new Vec3(0, 55, 0), 90, 70);
        BlockPos[] tower = new BlockPos[70];
        for (int y = 0; y < tower.length; y++)
            tower[y] = BlockPos.containing(tall.getX() + nose.x, tall.landingY + y, tall.getZ() + nose.z);
        double base = tall.landingY;
        withBlocks(
                level,
                () -> {
                    double[] upright = {0};
                    land(helper, tall, () -> {
                        if (tall.tilt() > 0) upright[0] = tall.getY() - base;
                    });
                    helper.assertTrue(upright[0] > 70, "The flip finished below a tower 55 blocks away");
                },
                tower);
        RocketEntity wide = descending(level, site, RocketAttitude.FLAT);
        wide.structure = hull(15, 12, 15, box(15, 12, 15));
        int top = wide.landingY + 60;
        withBlocks(level, () -> land(helper, wide, () -> {}), new BlockPos(site.getX(), top, site.getZ() + 9));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buildingPlacedDuringTheFlipIsAvoided(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos site = SITE.offset(3072, 0, 0);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunkAt(site.offset(x * 16, 0, z * 16));
        RocketEntity rocket = descending(level, site, RocketAttitude.FLAT);
        rocket.structure = hull(1, 30, 1, box(1, 30, 1));
        while (rocket.tilt() >= 90) rocket.tick();
        Vec3 nose = RocketAttitude.rotate(new Vec3(0, 20, 0), 90, 70);
        BlockPos[] tower = new BlockPos[(int) (rocket.getY() - rocket.landingY) - 1];
        for (int y = 0; y < tower.length; y++)
            tower[y] = BlockPos.containing(rocket.getX() + nose.x, rocket.landingY + y, rocket.getZ() + nose.z);
        withBlocks(level, () -> land(helper, rocket, () -> {}), tower);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ascentWaitsToTurnUntilClearOfTheTower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos site = SITE.offset(3584, 0, 0);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunkAt(site.offset(x * 16, 0, z * 16));
        RocketEntity rocket = descending(level, site, 0);
        rocket.structure = hull(1, 20, 1, box(1, 20, 1));
        rocket.setYRot(0);
        rocket.launchY = rocket.landingY;
        rocket.transferHeight = rocket.landingY + 192;
        int nose = RocketAttitude.rotate(new Vec3(0, 1, 0), 90, 0).z > 0 ? 1 : -1;
        BlockPos[] tower = new BlockPos[130];
        for (int y = 0; y < tower.length; y++)
            tower[y] = new BlockPos(site.getX(), rocket.landingY + y, site.getZ() + nose);
        var hull = new HullClearance(rocket.structure);
        withBlocks(
                level,
                () -> {
                    float last = 0;
                    for (double y = rocket.landingY; y <= rocket.transferHeight; y += 1.5) {
                        double previous = rocket.getY();
                        if (y == rocket.landingY) previous = y;
                        rocket.setPos(rocket.getX(), y, rocket.getZ());
                        rocket.tiltForAscent(level, previous);
                        last = rocket.synced(RocketEntity.TILT);
                        helper.assertTrue(
                                y - rocket.landingY >= 130 || last < .5, "The ship turned beside its tower at " + y);
                        helper.assertTrue(
                                last <= 0 || !hull.overlaps(level, new HullClearance.Pose(rocket.position(), last, 0)),
                                "The ship turned into its tower");
                    }
                    helper.assertTrue(last > 85, "The ship did not finish turning above the tower: " + last);
                },
                tower);
        helper.succeed();
    }
}
