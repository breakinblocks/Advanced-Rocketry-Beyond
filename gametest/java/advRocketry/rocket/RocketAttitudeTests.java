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
}
