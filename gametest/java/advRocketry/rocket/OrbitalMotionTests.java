package advRocketry.rocket;

import advRocketry.Main;
import advRocketry.orbit.Station;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;

@GameTestHolder(Main.MODID)
@PrefixGameTestTemplate(false)
public final class OrbitalMotionTests {
    private static final int PLANET = 1220;
    private static final int MOON = 1221;

    private OrbitalMotionTests() {}

    private static GalaxyData galaxy() {
        GalaxyData galaxy = new GalaxyData();
        galaxy.planets.clear();
        galaxy.stars.put(29, new Star(29, "Flight star", 100, 1, 0, 0, false));
        Planet planet = new Planet(PLANET, "Flight planet");
        planet.star = 29;
        galaxy.planets.put(planet.id, planet);
        Planet moon = new Planet(MOON, "Flight moon");
        moon.star = 29;
        moon.parent = planet.id;
        moon.gravity = .2f;
        galaxy.planets.put(moon.id, moon);
        return galaxy;
    }

    private static Vec3 moon(GalaxyData galaxy, long ticks) {
        return OrbitalMotion.local(galaxy.planets.get(MOON), galaxy.planets.get(PLANET), galaxy, ticks);
    }

    private static void near(GameTestHelper helper, Vec3 actual, Vec3 expected, double error, String message) {
        helper.assertTrue(actual.distanceTo(expected) <= error, message + ": " + actual + " instead of " + expected);
    }

    @GameTest(template = "empty")
    public static void moonLaunchStaysWithTheMoon(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 5000);
        Vec3 offset = ship.position.subtract(moon(galaxy, 5000));
        double radius = SpaceNavigation.radius(galaxy.planets.get(MOON), false);
        helper.assertTrue(
                ship.focus == PLANET && ship.reference == MOON && Math.abs(offset.length() - radius * 1.1) < 1e-6,
                "A moon launch did not start above the moon");
        for (long tick = 5001; tick <= 9000; tick++)
            helper.assertTrue(
                    OrbitalMotion.tick(ship, galaxy, tick, OrbitalMotion.Input.NONE, true) == null,
                    "A parked ship arrived somewhere");
        helper.assertTrue(
                moon(galaxy, 9000).distanceTo(moon(galaxy, 5000)) > radius, "The moon did not move during the test");
        near(helper, ship.position.subtract(moon(galaxy, 9000)), offset, 1e-3, "The moon left the ship behind");
        SpaceNavigation loaded = SpaceNavigation.load(ship.save());
        helper.assertTrue(loaded.save().equals(ship.save()), "A restart lost the orbital state");
        for (long tick : new long[] {90000, 90001, 200, 201}) {
            OrbitalMotion.tick(loaded, galaxy, tick, OrbitalMotion.Input.NONE, true);
            near(
                    helper,
                    loaded.position.subtract(moon(galaxy, tick)),
                    offset,
                    1e-3,
                    "A clock change moved the ship away from the moon");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void frameChangesKeepPositionAndSpeed(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Planet planet = galaxy.planets.get(PLANET);
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 0);
        ship.rcs = false;
        ship.position = moon(galaxy, 0).add(0, 8 * 400 - 1, 0);
        ship.velocity = new Vec3(0, 50, 0);
        Vec3 before = ship.velocity.add(OrbitalMotion.velocity(MOON, planet, galaxy, 1));
        OrbitalMotion.tick(ship, galaxy, 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(ship.reference == PLANET, "The ship still follows a moon it left");
        near(helper, ship.velocity, before, 2e-3, "Leaving the moon changed the ship's speed");

        double edge = OrbitalMotion.edge(planet, galaxy);
        for (Vec3 direction :
                new Vec3[] {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(-.6, 0, .8)}) {
            ship.focus = ship.reference = PLANET;
            ship.position = direction.scale(edge - 1);
            ship.velocity = direction.scale(40);
            Vec3 position = OrbitalMotion.solar(planet, galaxy, 2)
                    .add(direction.scale((edge - 1 + 40) / OrbitalMotion.SOLAR_SCALE));
            Vec3 velocity =
                    direction.scale(40 / OrbitalMotion.SOLAR_SCALE).add(OrbitalMotion.solarVelocity(planet, galaxy, 2));
            OrbitalMotion.tick(ship, galaxy, 2, OrbitalMotion.Input.NONE, true);
            helper.assertTrue(ship.focus == -1, "The ship did not leave the planet");
            near(helper, ship.position, position, 1e-3, "Leaving the planet moved the ship");
            near(helper, ship.velocity, velocity, 1e-3, "Leaving the planet changed the ship's speed");
            ship.velocity = Vec3.ZERO;
            OrbitalMotion.tick(ship, galaxy, 3, OrbitalMotion.Input.NONE, true);
            helper.assertTrue(ship.focus == -1, "The ship bounced back at the edge");

            Vec3 offset = direction.scale(edge * .75 / OrbitalMotion.SOLAR_SCALE - 1);
            ship.position = OrbitalMotion.solar(planet, galaxy, 4).add(offset);
            OrbitalMotion.tick(ship, galaxy, 4, OrbitalMotion.Input.NONE, true);
            helper.assertTrue(ship.focus == PLANET, "The ship did not enter the planet's space");
            near(helper, ship.position, offset.scale(OrbitalMotion.SOLAR_SCALE), 1e-5, "Entering moved the ship");
            OrbitalMotion.tick(ship, galaxy, 5, OrbitalMotion.Input.NONE, true);
            helper.assertTrue(ship.focus == PLANET, "The ship bounced out again at the edge");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orbitalArrivalsAndMissingBodies(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 0);
        ship.rcs = false;
        Vec3 up = ship.position.subtract(moon(galaxy, 0)).normalize();
        ship.velocity = up.scale(-90);
        SpaceNavigation.Arrival arrival = null;
        for (long tick = 1; tick <= 10 && arrival == null; tick++)
            arrival = OrbitalMotion.tick(ship, galaxy, tick, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(arrival != null && arrival.planet() == MOON, "A descent to the moon did not arrive");

        Station station = new Station();
        station.deployed = true;
        station.orbitPlanet = MOON;
        galaxy.stations.put(91L, station);
        ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 100);
        ship.position = SpaceNavigation.stationPosition(galaxy.planets.get(MOON), moon(galaxy, 100), 0, 1)
                .add(0, 0, 150);
        ship.velocity = Vec3.ZERO;
        helper.assertTrue(
                OrbitalMotion.tick(ship, galaxy, 101, OrbitalMotion.Input.NONE, true) == null,
                "The station docked from too far");
        ship.velocity = new Vec3(0, 0, -60);
        arrival = OrbitalMotion.tick(ship, galaxy, 102, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(arrival != null && arrival.station() == 91, "The station approach did not arrive");

        ship.velocity = new Vec3(3, 0, 0);
        Vec3 position = ship.position;
        Planet moon = galaxy.planets.remove(MOON);
        helper.assertTrue(
                OrbitalMotion.tick(ship, galaxy, 103, OrbitalMotion.Input.NONE, true) == null
                        && ship.reference == PLANET
                        && ship.position.equals(position),
                "Removing the moon moved the ship");
        Planet planet = galaxy.planets.remove(PLANET);
        ship.velocity = new Vec3(3, 0, 0);
        OrbitalMotion.tick(ship, galaxy, 104, new OrbitalMotion.Input(1, 0, 1, 0, 1, 0), true);
        helper.assertTrue(
                ship.focus == PLANET && ship.position.equals(position) && ship.velocity.equals(Vec3.ZERO),
                "The ship kept flying without a planet to refer to");
        galaxy.planets.put(planet.id, planet);
        galaxy.planets.put(moon.id, moon);
        OrbitalMotion.tick(ship, galaxy, 105, new OrbitalMotion.Input(1, 0, 0, 0, 0, 0), true);
        helper.assertTrue(ship.velocity.length() > 1, "The ship stayed frozen after its planet came back");
        helper.assertTrue(
                !SpaceNavigation.launch(moon, galaxy).save().contains("orbital"),
                "An unprotected flight was given orbital motion");
        helper.succeed();
    }

    private static Vec3 turned(SpaceNavigation ship, double x, double y, double z) {
        return OrbitalMotion.rotate(ship.attitude, new Vec3(x, y, z));
    }

    private static SpaceNavigation still(GalaxyData galaxy) {
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 0);
        ship.position = moon(galaxy, 0).add(0, 1200, 0);
        return ship;
    }

    @GameTest(template = "empty")
    public static void sixAxesTurnAndPushTheShip(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Vec3 forward = new Vec3(0, 0, 1), right = new Vec3(-1, 0, 0), up = new Vec3(0, 1, 0);
        Vec3[] pushes = {forward, right, up};
        for (int axis = 0; axis < 6; axis++)
            for (int sign : new int[] {1, -1}) {
                int[] keys = new int[6];
                keys[axis] = sign;
                var input = new OrbitalMotion.Input(keys[0], keys[1], keys[2], keys[3], keys[4], keys[5]);
                SpaceNavigation ship = still(galaxy);
                for (long tick = 1; tick <= 10; tick++) OrbitalMotion.tick(ship, galaxy, tick, input, true);
                if (axis < 3) {
                    helper.assertTrue(
                            ship.velocity.normalize().dot(pushes[axis].scale(sign)) > .999999,
                            "Thrust axis " + axis + " pushed towards " + ship.velocity);
                    continue;
                }
                Vec3 moved = axis == 5 ? turned(ship, -1, 0, 0) : turned(ship, 0, 0, 1);
                Vec3 towards = axis == 3 ? up : axis == 4 ? right : up.scale(-1);
                helper.assertTrue(
                        moved.dot(towards) * sign > .3 && ship.velocity.length() < 1e-9,
                        "Turn axis " + axis + " gave " + moved);
                helper.assertTrue(ship.spin.length() <= OrbitalMotion.MAX_SPIN + 1e-9, "The ship spins too fast");
                for (long tick = 11; tick <= 20; tick++)
                    OrbitalMotion.tick(ship, galaxy, tick, OrbitalMotion.Input.NONE, true);
                helper.assertTrue(ship.spin.equals(Vec3.ZERO), "Letting go did not stop the turn");
            }
        SpaceNavigation ship = still(galaxy);
        var climb = new OrbitalMotion.Input(0, 0, 0, 1, 0, 0);
        for (int tick = 0; tick < 60 && turned(ship, 0, 0, 1).y < .99; tick++)
            OrbitalMotion.tick(ship, galaxy, ++ship.tick, climb, true);
        ship.velocity = ship.spin = Vec3.ZERO;
        OrbitalMotion.tick(ship, galaxy, ++ship.tick, new OrbitalMotion.Input(1, 0, 0, 0, 0, 0), true);
        helper.assertTrue(ship.velocity.y > 1.9, "Thrust did not follow the nose: " + ship.velocity);
        var tumble = new OrbitalMotion.Input(0, 0, 0, 1, 1, 1);
        for (int tick = 0; tick < 20000; tick++) OrbitalMotion.tick(ship, galaxy, ++ship.tick, tumble, true);
        helper.assertTrue(Math.abs(ship.attitude.lengthSquared() - 1) < 1e-9, "The attitude drifted");
        helper.assertTrue(
                SpaceNavigation.load(ship.save()).save().equals(ship.save()), "A restart changed the attitude");
        ship.rcs = false;
        ship.spin = Vec3.ZERO;
        ship.velocity = up;
        OrbitalMotion.tick(ship, galaxy, ++ship.tick, new OrbitalMotion.Input(1, 1, 1, 1, 1, 1), true);
        near(helper, ship.velocity, up, .3, "Controls worked with RCS off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void launchStartsOverTheSideThatWasLeft(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        for (int planet : new int[] {PLANET, MOON})
            for (float angle : new float[] {0, .2f, .5f, .8f}) {
                SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(planet), galaxy, 0);
                Planet center = galaxy.planets.get(ship.focus);
                Vec3 place = OrbitalMotion.local(galaxy.planets.get(ship.reference), center, galaxy, 0);
                double height = ship.position.distanceTo(place);
                OrbitalMotion.startOver(ship, galaxy, 0, angle);
                Vec3 up = ship.position.subtract(place);
                Vec3 sun = SpaceNavigation.bodyPosition(center, galaxy.stars.get(ship.star), null, 0)
                        .add(place)
                        .scale(-1)
                        .normalize();
                helper.assertTrue(Math.abs(up.length() - height) < 1e-6, "The start height changed");
                helper.assertTrue(
                        Math.abs(up.normalize().dot(sun) - Math.cos(angle * Math.PI * 2)) < 1e-3,
                        "Planet " + planet + " at " + angle + " starts over the wrong side");
            }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void headingIsMeasuredOverTheGroundBelow(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Vec3[] sides = {
            new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(.3, -.5, .8)
        };
        for (Vec3 side : sides)
            for (float yaw : new float[] {-135, 0, 60}) {
                SpaceNavigation ship = still(galaxy);
                ship.position = moon(galaxy, 0).add(side.normalize().scale(1200));
                OrbitalMotion.faceAbove(ship, yaw, galaxy, 0);
                near(helper, turned(ship, 0, 1, 0), side.normalize(), 1e-6, "The planet is not below the ship");
                ship.yaw = 0;
                OrbitalMotion.tick(ship, galaxy, 1, OrbitalMotion.Input.NONE, true);
                helper.assertTrue(
                        Math.abs(Mth.wrapDegrees(ship.yaw - yaw)) < 2,
                        "Heading " + yaw + " above " + side + " became " + ship.yaw);
            }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void viewAndDamagedAttitude(GameTestHelper helper) {
        SpaceNavigation ship = new SpaceNavigation();
        ship.orbital = true;
        OrbitalMotion.face(ship, 90);
        near(helper, turned(ship, 0, 0, 1), new Vec3(-1, 0, 0), 1e-9, "The launch heading is wrong");
        for (float yaw : new float[] {-170, -30, 0, 75, 200})
            for (float pitch : new float[] {-89, -20, 0, 45, 89})
                for (double roll : new double[] {-120, 0, 60}) {
                    ship.attitude = new Quaterniond().rotateYXZ(.7, -.4, Math.toRadians(roll));
                    Vector3d view = OrbitalMotion.view(ship.attitude, yaw, pitch);
                    Quaterniond camera = new Quaterniond()
                            .rotationYXZ(
                                    Math.PI - Math.toRadians(view.x), -Math.toRadians(view.y), -Math.toRadians(view.z));
                    Vec3 look = Vec3.directionFromRotation(pitch, yaw);
                    near(
                            helper,
                            OrbitalMotion.rotate(camera, new Vec3(0, 0, -1)),
                            turned(ship, look.x, look.y, look.z),
                            1e-3,
                            "The view does not follow the ship");
                    Vec3 top = Vec3.directionFromRotation(pitch - 90, yaw);
                    near(
                            helper,
                            OrbitalMotion.rotate(camera, new Vec3(0, 1, 0)),
                            turned(ship, top.x, top.y, top.z),
                            1e-3,
                            "The view does not roll with the ship");
                }
        for (double bad : new double[] {0, Double.NaN, Double.POSITIVE_INFINITY}) {
            CompoundTag tag = ship.save();
            for (String part : new String[] {"qx", "qy", "qz", "qw"}) tag.putDouble(part, bad);
            tag.putFloat("yaw", 90);
            near(
                    helper,
                    turned(SpaceNavigation.load(tag), 0, 0, 1),
                    new Vec3(-1, 0, 0),
                    1e-9,
                    "A damaged attitude was not replaced by the heading");
        }
        helper.succeed();
    }

    private static final OrbitalMotion.Input THRUST = new OrbitalMotion.Input(1, 0, 0, 0, 0, 0);
    private static final OrbitalMotion.Input STOP = new OrbitalMotion.Input(0, 0, 0, 0, 0, 0, true);

    @GameTest(template = "empty")
    public static void brakeStopsTheShipBesideItsBody(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        for (boolean piloted : new boolean[] {true, false}) {
            SpaceNavigation ship = still(galaxy);
            ship.velocity = new Vec3(30, 80, -20);
            double speed = ship.velocity.length();
            int ticks = 0;
            while (!ship.velocity.equals(Vec3.ZERO) && ticks < 100) {
                OrbitalMotion.tick(ship, galaxy, ship.tick + 1, piloted ? STOP : OrbitalMotion.Input.NONE, piloted);
                ticks++;
                helper.assertTrue(
                        ship.velocity.length() >= speed - 2.000001 || ship.velocity.equals(Vec3.ZERO),
                        "The brake is stronger than the engine");
                speed = ship.velocity.length();
            }
            helper.assertTrue(ticks == 44, "Stopping took " + ticks + " ticks");
            Vec3 offset = ship.position.subtract(moon(galaxy, ship.tick));
            for (int tick = 0; tick < 200; tick++) OrbitalMotion.tick(ship, galaxy, ship.tick + 1, STOP, piloted);
            near(helper, ship.position.subtract(moon(galaxy, ship.tick)), offset, 1e-3, "The ship drifted away");
        }
        SpaceNavigation coasting = still(galaxy);
        coasting.rcs = false;
        coasting.velocity = new Vec3(0, 20, 0);
        OrbitalMotion.tick(coasting, galaxy, 1, STOP, true);
        near(helper, coasting.velocity, new Vec3(0, 20, 0), .05, "The brake worked with RCS off");
        Planet planet = galaxy.planets.get(PLANET);
        SpaceNavigation solar = still(galaxy);
        solar.focus = solar.reference = -1;
        double edge = OrbitalMotion.edge(planet, galaxy) / OrbitalMotion.SOLAR_SCALE;
        solar.position = OrbitalMotion.solar(planet, galaxy, 0).add(0, edge * 1.5, 0);
        solar.velocity = new Vec3(5, 0, 5);
        for (int tick = 0; tick < 20; tick++) OrbitalMotion.tick(solar, galaxy, solar.tick + 1, STOP, true);
        near(
                helper,
                solar.velocity,
                OrbitalMotion.solarVelocity(planet, galaxy, solar.tick),
                1e-9,
                "The brake did not match the planet's speed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void approachAssistSlowsBeforeArrival(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        galaxy.planets.get(MOON).atmosphere = 0;
        double radius = SpaceNavigation.radius(galaxy.planets.get(MOON), false);
        double[] times = new double[2], speeds = new double[2];
        for (int run = 0; run < 2; run++) {
            SpaceNavigation ship = still(galaxy);
            ship.assist = run == 0;
            ship.position = moon(galaxy, 0).add(0, 0, -radius * 5);
            ship.velocity = new Vec3(0, 0, 100);
            SpaceNavigation.Arrival arrival = null;
            int ticks = 0;
            while (arrival == null && ticks++ < 1000) {
                double before = ship.velocity.length();
                arrival = OrbitalMotion.tick(ship, galaxy, ship.tick + 1, THRUST, true);
                helper.assertTrue(
                        ship.target != null
                                && ship.target.planet() == MOON
                                && ship.target.station() == 0
                                && ship.target.closing() > 0,
                        "The moon ahead is not the target");
                helper.assertTrue(before - ship.velocity.length() < 4.01, "The assist stopped the ship too hard");
            }
            helper.assertTrue(arrival != null && arrival.planet() == MOON, "The approach did not arrive");
            times[run] = ticks;
            speeds[run] = ship.velocity.length();
        }
        helper.assertTrue(
                speeds[0] < 15 && speeds[1] > 99 && times[0] > times[1] * 2,
                "Unexpected approach: " + times[0] + " ticks at " + speeds[0] + ", without assist " + times[1] + " at "
                        + speeds[1]);
        SpaceNavigation leaving = still(galaxy);
        leaving.velocity = new Vec3(0, 90, 0);
        OrbitalMotion.tick(leaving, galaxy, 1, OrbitalMotion.Input.NONE, true);
        near(helper, leaving.velocity, new Vec3(0, 90 * .98, 0), 1e-9, "The assist slowed a ship flying away");
        SpaceNavigation passing = still(galaxy);
        passing.velocity = new Vec3(90, 0, 0);
        OrbitalMotion.tick(passing, galaxy, 1, OrbitalMotion.Input.NONE, true);
        near(helper, passing.velocity, new Vec3(90 * .98, 0, 0), 1e-9, "The assist slowed a ship flying past");
        leaving.assist = false;
        SpaceNavigation loaded = SpaceNavigation.load(leaving.save());
        helper.assertTrue(!loaded.assist && loaded.save().equals(leaving.save()), "A restart lost the assist setting");
        CompoundTag older = leaving.save();
        older.remove("assist");
        helper.assertTrue(SpaceNavigation.load(older).assist, "A flight from before the assist has it turned off");
        helper.succeed();
    }

    private static double[] descend(GameTestHelper helper, int pressure, double speed, boolean rcs, boolean gas) {
        GalaxyData galaxy = galaxy();
        Planet moon = galaxy.planets.get(MOON);
        moon.atmosphere = pressure;
        moon.gasGiant = gas;
        double radius = SpaceNavigation.radius(moon, false);
        SpaceNavigation ship = still(galaxy);
        ship.rcs = rcs;
        ship.assist = false;
        ship.position = moon(galaxy, 0).add(0, radius * 1.1, 0);
        ship.velocity = new Vec3(0, -speed, 0);
        double hardest = 0;
        for (int ticks = 1; ticks <= 400; ticks++) {
            double before = ship.velocity.length();
            boolean high = height(ship, galaxy) - before > radius * .89;
            SpaceNavigation.Arrival arrival =
                    OrbitalMotion.tick(ship, galaxy, ship.tick + 1, rcs ? THRUST_DOWN : OrbitalMotion.Input.NONE, true);
            double now = ship.velocity.length();
            helper.assertTrue(!high || now >= before, "Something slowed the ship above the air");
            helper.assertTrue(
                    ship.velocity.y < 0 && Math.hypot(ship.velocity.x, ship.velocity.z) < 1e-6,
                    "The air turned the ship");
            hardest = Math.max(hardest, before - now);
            if (arrival != null || gas && height(ship, galaxy) < radius * .5) return new double[] {now, ticks, hardest};
        }
        helper.fail("The ship never came down at pressure " + pressure + " from speed " + speed);
        return null;
    }

    private static final OrbitalMotion.Input THRUST_DOWN = new OrbitalMotion.Input(0, 0, -1, 0, 0, 0);

    @GameTest(template = "empty")
    public static void airSlowsShipsThatComeInFast(GameTestHelper helper) {
        for (boolean rcs : new boolean[] {false, true}) {
            double airless = descend(helper, 0, 90, rcs, false)[0];
            double thin = descend(helper, 20, 90, rcs, false)[0];
            double normal = descend(helper, 100, 90, rcs, false)[0];
            double dense = descend(helper, 400, 90, rcs, false)[0];
            helper.assertTrue(airless >= 90, "A world without air slowed the ship to " + airless);
            helper.assertTrue(
                    airless > thin + 5 && thin > normal + 5 && normal > dense && normal < 40 && dense >= 8,
                    "Speeds after the descent: " + airless + ", " + thin + ", " + normal + ", " + dense);
            helper.assertTrue(
                    descend(helper, 400, 90, rcs, true)[0] >= 90, "A gas giant without a surface slowed the ship");
        }
        double[] gentle = descend(helper, 1600, 5, false, false), free = descend(helper, 0, 5, false, false);
        helper.assertTrue(
                Math.abs(gentle[0] - free[0]) < .1 && Math.abs(gentle[1] - free[1]) <= 1,
                "Dense air held up a slow ship: " + gentle[1] + " ticks instead of " + free[1]);
        helper.assertTrue(descend(helper, 1600, 100, false, false)[1] < 40, "Dense air stopped the ship");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airLetsShipsClimbOut(GameTestHelper helper) {
        for (int pressure : new int[] {100, 1600}) {
            GalaxyData galaxy = galaxy();
            galaxy.planets.get(MOON).atmosphere = pressure;
            double radius = SpaceNavigation.radius(galaxy.planets.get(MOON), false);
            SpaceNavigation ship = still(galaxy);
            ship.position = moon(galaxy, 0).add(0, radius * .72, 0);
            ship.attitude = new Quaterniond().rotateX(-Math.PI / 2);
            int ticks = 0;
            while (height(ship, galaxy) < radius * 1.1 && ticks++ < 100)
                helper.assertTrue(
                        OrbitalMotion.tick(ship, galaxy, ship.tick + 1, THRUST, true) == null, "The ship fell back");
            helper.assertTrue(ticks < 40, "Climbing out of pressure " + pressure + " took " + ticks + " ticks");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void burningFollowsTheEngines(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        SpaceNavigation ship = still(galaxy);
        OrbitalMotion.tick(ship, galaxy, 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(!ship.burning(), "A drifting ship burns its engines");
        OrbitalMotion.tick(ship, galaxy, 2, THRUST, true);
        SpaceNavigation seen = SpaceNavigation.load(ship.save());
        helper.assertTrue(ship.burning() && seen.burning(), "Thrust does not count as burning");
        ship.velocity = new Vec3(0, 3, 0);
        OrbitalMotion.tick(ship, galaxy, 3, STOP, true);
        helper.assertTrue(ship.burning(), "Braking does not count as burning");
        for (long tick = 4; tick < 8; tick++) OrbitalMotion.tick(ship, galaxy, tick, STOP, true);
        helper.assertTrue(!ship.burning(), "A stopped ship still burns its engines");
        ship.rcs = false;
        OrbitalMotion.tick(ship, galaxy, 8, THRUST, true);
        helper.assertTrue(!ship.burning(), "A coasting ship burns its engines");
        CompoundTag older = ship.save();
        older.remove("burning");
        helper.assertTrue(!SpaceNavigation.load(older).burning(), "An older flight starts with its engines on");
        helper.succeed();
    }

    private static OrbitalMotion.Input pilot(SpaceNavigation seen, Vec3 station) {
        Vec3 offset = station.subtract(seen.position);
        Vec3 aim = OrbitalMotion.rotate(new Quaterniond(seen.attitude).conjugate(), offset.normalize());
        int yaw = aim.x > .05 ? -1 : aim.x < -.05 ? 1 : 0;
        int pitch = aim.y > .05 ? 1 : aim.y < -.05 ? -1 : 0;
        Vec3 sideways = seen.velocity.subtract(offset.normalize().scale(seen.velocity.dot(offset.normalize())));
        if (sideways.length() > 6) return new OrbitalMotion.Input(0, 0, 0, pitch, yaw, 0, true);
        return new OrbitalMotion.Input(aim.z > .95 ? 1 : 0, 0, 0, pitch, yaw, 0);
    }

    @GameTest(template = "empty")
    public static void stationApproachWorksWithDelay(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Station station = new Station();
        station.deployed = true;
        station.orbitPlanet = MOON;
        galaxy.stations.put(91L, station);
        for (int delay : new int[] {0, 1, 3, 5})
            for (double heading : new double[] {0, 1.2, 3.1}) {
                SpaceNavigation ship = still(galaxy);
                ship.attitude = new Quaterniond().rotateYXZ(heading, .4, 0);
                Deque<CompoundTag> views = new ArrayDeque<>();
                Deque<OrbitalMotion.Input> keys = new ArrayDeque<>();
                SpaceNavigation.Arrival arrival = null;
                int ticks = 0;
                while (arrival == null && ticks++ < 1200) {
                    views.add(ship.save());
                    CompoundTag view = views.size() > delay ? views.remove() : views.peek();
                    SpaceNavigation seen = SpaceNavigation.load(view);
                    keys.add(pilot(
                            seen,
                            SpaceNavigation.stationPosition(galaxy.planets.get(MOON), moon(galaxy, seen.tick), 0, 1)));
                    OrbitalMotion.Input input = keys.size() > delay ? keys.remove() : OrbitalMotion.Input.NONE;
                    arrival = OrbitalMotion.tick(ship, galaxy, ship.tick + 1, input, true);
                }
                String run = " with a delay of " + delay * 50 + " ms each way, heading " + heading;
                helper.assertTrue(
                        arrival != null && arrival.station() == 91,
                        "The ship did not reach the station" + run + ": " + arrival + " after " + ticks);
                helper.assertTrue(
                        ship.velocity.length() < 20, "The ship docked at speed " + ship.velocity.length() + run);
            }
        helper.succeed();
    }

    private static double height(SpaceNavigation ship, GalaxyData galaxy) {
        return ship.position.distanceTo(moon(galaxy, ship.tick));
    }

    private static double ground(GalaxyData galaxy) {
        return SpaceNavigation.radius(galaxy.planets.get(MOON), false) * Math.sqrt(.5);
    }

    @GameTest(template = "empty")
    public static void gravityPullsCoastingShips(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        SpaceNavigation resting = still(galaxy);
        for (int tick = 0; tick < 400; tick++)
            OrbitalMotion.tick(resting, galaxy, resting.tick + 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(
                Math.abs(height(resting, galaxy) - 1200) < 1e-3 && resting.orbit == null,
                "A ship with RCS on did not hold its height");
        SpaceNavigation falling = still(galaxy);
        falling.rcs = false;
        SpaceNavigation.Arrival arrival = null;
        double speed = 0;
        for (int tick = 0; tick < 4000 && arrival == null; tick++) {
            arrival = OrbitalMotion.tick(falling, galaxy, falling.tick + 1, OrbitalMotion.Input.NONE, true);
            if (arrival != null) break;
            helper.assertTrue(falling.velocity.length() > speed, "A falling ship did not speed up");
            helper.assertTrue(falling.orbit.low() == 0, "The fall is not shown");
            speed = falling.velocity.length();
        }
        helper.assertTrue(arrival != null && arrival.planet() == MOON, "The ship did not fall to the moon");
        for (double sideways : new double[] {1.6, 2.6}) {
            SpaceNavigation ship = still(galaxy);
            ship.rcs = false;
            ship.velocity = new Vec3(0, 0, sideways);
            OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true);
            OrbitalMotion.Orbit expected = ship.orbit;
            double low = Double.MAX_VALUE, high = 0;
            for (int tick = 0; tick < 12000; tick++) {
                helper.assertTrue(
                        OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true) == null
                                && ship.reference == MOON,
                        "The orbit was lost after " + tick + " ticks");
                low = Math.min(low, height(ship, galaxy) - ground(galaxy));
                high = Math.max(high, height(ship, galaxy) - ground(galaxy));
            }
            helper.assertTrue(
                    Math.abs(low - expected.low()) < 5 && Math.abs(high - expected.high()) < 5,
                    "The orbit ran from " + low + " to " + high + " instead of " + expected);
            helper.assertTrue(
                    SpaceNavigation.load(ship.save()).save().equals(ship.save()), "A restart changed the orbit");
        }
        SpaceNavigation leaving = still(galaxy);
        leaving.rcs = false;
        leaving.velocity = new Vec3(0, 6, 0);
        OrbitalMotion.tick(leaving, galaxy, 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(leaving.orbit.high() < 0, "A ship at escape speed is shown in orbit");
        for (int tick = 0; tick < 1000; tick++)
            OrbitalMotion.tick(leaving, galaxy, leaving.tick + 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(leaving.reference == PLANET, "A ship at escape speed stayed at the moon");
        galaxy.planets.get(PLANET).gravity = 4;
        SpaceNavigation heavy = still(galaxy);
        heavy.reference = PLANET;
        heavy.position = new Vec3(0, SpaceNavigation.radius(galaxy.planets.get(PLANET), false) * 1.1, 0);
        heavy.circling = true;
        for (int tick = 0; tick < 100; tick++)
            OrbitalMotion.tick(heavy, galaxy, heavy.tick + 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(
                !heavy.rcs && heavy.velocity.length() > 40 && heavy.velocity.length() <= 60,
                "The orbit of a heavy planet has speed " + heavy.velocity.length());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void orbitKeyEntersARoundOrbit(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        for (Vec3 speed : new Vec3[] {Vec3.ZERO, new Vec3(0, -20, 0), new Vec3(60, 0, 50), new Vec3(0, 0, -3)}) {
            SpaceNavigation ship = still(galaxy);
            ship.velocity = speed;
            ship.circling = true;
            int ticks = 0;
            while (ship.circling && ticks++ < 100)
                OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true);
            helper.assertTrue(
                    ticks < 45 && !ship.rcs && !ship.circling,
                    "Entering orbit took " + ticks + " ticks from speed " + speed);
            double height = height(ship, galaxy);
            for (int tick = 0; tick < 6000; tick++) {
                helper.assertTrue(
                        OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true) == null,
                        "The orbit ended");
                helper.assertTrue(
                        Math.abs(height(ship, galaxy) - height) < height * .01,
                        "The orbit changed from " + height + " to " + height(ship, galaxy));
            }
            Vec3 offset = ship.position.subtract(moon(galaxy, ship.tick));
            helper.assertTrue(offset.length() > 0 && ship.orbit.high() - ship.orbit.low() < height * .02, "Not round");
            OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, false);
            for (int tick = 0; tick < 200; tick++)
                OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, tick > 100);
            helper.assertTrue(
                    ship.rcs && ship.velocity.equals(Vec3.ZERO),
                    "A pilot returning to the ship found it at speed " + ship.velocity);
        }
        SpaceNavigation steering = still(galaxy);
        steering.circling = true;
        OrbitalMotion.tick(steering, galaxy, 1, THRUST, true);
        helper.assertTrue(!steering.circling && steering.rcs, "Thrust did not cancel entering orbit");
        SpaceNavigation solar = still(galaxy);
        solar.focus = solar.reference = -1;
        solar.position = new Vec3(0, 90000, 0);
        solar.velocity = new Vec3(0, 7, 0);
        solar.circling = true;
        solar.rcs = false;
        OrbitalMotion.tick(solar, galaxy, 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(
                !solar.circling && solar.velocity.equals(new Vec3(0, 7, 0)) && solar.orbit == null,
                "Something pulled on a ship between the planets");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void instrumentsMatchTheFlight(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Planet body = galaxy.planets.get(PLANET);
        double ground = SpaceNavigation.radius(body, false) * Math.sqrt(.5);
        for (double speed : new double[] {1, 2, 7.5, 30, 60}) {
            SpaceNavigation ship = still(galaxy);
            ship.velocity = new Vec3(0, speed, 0);
            Vec3 start = OrbitalMotion.outward(ship, galaxy, ship.tick);
            for (int tick = 1; tick < 100 && ship.velocity.length() > 0; tick++)
                OrbitalMotion.tick(ship, galaxy, ship.tick + 1, STOP, true);
            double moved = OrbitalMotion.outward(ship, galaxy, ship.tick).distanceTo(start);
            helper.assertTrue(
                    Math.abs(FlightInstruments.stopping(speed) - moved) < 1e-6,
                    "Braking from " + speed + " took " + moved + " but the HUD says "
                            + FlightInstruments.stopping(speed));
        }
        SpaceNavigation ship = still(galaxy);
        ship.velocity = new Vec3(3, -4, 0);
        ship.yaw = -90;
        FlightInstruments reading = FlightInstruments.read(ship, body, new Vec3(0, ground + 250, 0));
        helper.assertTrue(
                Math.abs(reading.height() - 250) < 1e-6 && reading.climb() == -4 && reading.heading() == 90,
                "Wrong instruments: " + reading);
        ship.yaw = 179.9f;
        helper.assertTrue(
                FlightInstruments.read(ship, body, new Vec3(0, 1, 0)).heading() == 359
                        && FlightInstruments.read(ship, body, Vec3.ZERO).climb() == 0,
                "The instruments leave their range");
        helper.assertTrue(
                FlightInstruments.tooFast(new OrbitalMotion.Target(MOON, 0, 100, 30, false))
                        && !FlightInstruments.tooFast(new OrbitalMotion.Target(MOON, 0, 300, 30, false))
                        && !FlightInstruments.tooFast(
                                new OrbitalMotion.Target(MOON, 0, 1, OrbitalMotion.MIN_APPROACH, false))
                        && !FlightInstruments.tooFast(new OrbitalMotion.Target(MOON, 0, 0, -50, false))
                        && !FlightInstruments.tooFast(null),
                "The speed warning is wrong");
        SpaceNavigation assisted = still(galaxy);
        assisted.velocity = new Vec3(0, -90, 0);
        assisted.position = assisted.position.add(0, 3000, 0);
        while (OrbitalMotion.tick(assisted, galaxy, assisted.tick + 1, OrbitalMotion.Input.NONE, true) == null
                && assisted.tick < 1000)
            helper.assertTrue(
                    !assisted.aimed || !FlightInstruments.tooFast(assisted.target),
                    "The warning shows on an assisted approach: " + assisted.target);
        ship.fuel = 42;
        ship.site = FlightInstruments.Site.WAITING;
        SpaceNavigation loaded = SpaceNavigation.load(ship.save());
        CompoundTag odd = ship.save();
        odd.putInt("site", 99);
        helper.assertTrue(
                loaded.fuel() == 42
                        && loaded.site() == FlightInstruments.Site.WAITING
                        && SpaceNavigation.load(odd).site() == FlightInstruments.Site.NONE
                        && SpaceNavigation.load(still(galaxy).save()).fuel() == -1,
                "The client does not see the fuel or the landing site");
        helper.succeed();
    }

    private static int fly(GameTestHelper helper, SpaceNavigation ship, GalaxyData galaxy, int origin, int goal) {
        Planet target = galaxy.planets.get(goal);
        for (int tick = 1; tick <= 4000; tick++) {
            Quaterniond attitude = new Quaterniond(ship.attitude);
            int focus = ship.focus;
            Vec3 velocity = ship.velocity;
            int reference = ship.reference;
            SpaceNavigation.Arrival arrival =
                    OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true);
            double turned = 2 * Math.acos(Math.min(1, Math.abs(attitude.dot(ship.attitude))));
            helper.assertTrue(turned < Math.toRadians(3) + 1e-6, "The autopilot turned " + turned + " in one tick");
            if (focus == ship.focus && reference == ship.reference) {
                helper.assertTrue(
                        ship.velocity.distanceTo(velocity) < 4 + 1e-6, "The autopilot changed speed too suddenly");
                helper.assertTrue(
                        ship.velocity.length() <= Math.max(100, velocity.length()) + 1e-6,
                        "The autopilot sped up from " + velocity.length() + " to " + ship.velocity.length());
            }
            helper.assertTrue(ship.velocity.length() < 125, "The ship reached a speed of " + ship.velocity.length());
            if (arrival != null) {
                helper.assertTrue(
                        arrival.planet() == goal && arrival.station() == 0, "The autopilot arrived at " + arrival);
                helper.assertTrue(
                        ship.velocity.length() < 25, "The autopilot arrived at speed " + ship.velocity.length());
                Vec3 up = OrbitalMotion.outward(ship, galaxy, ship.tick).normalize();
                helper.assertTrue(
                        OrbitalMotion.rotate(ship.attitude, new Vec3(0, 1, 0)).dot(up) > .98,
                        "The ship was not level when it arrived");
                helper.assertTrue(
                        ship.target != null && ship.target.planet() == goal && ship.aimed,
                        "The landing was not announced");
                return tick;
            }
            if (ship.focus == -1) continue;
            Planet center = galaxy.planets.get(ship.focus);
            for (Planet body : galaxy.planets.values()) {
                if (body.id == goal || body.id != center.id && body.parent != center.id) continue;
                double radii = ship.position.distanceTo(OrbitalMotion.local(body, center, galaxy, ship.tick))
                        / SpaceNavigation.radius(body, false);
                helper.assertTrue(radii > .88, "The autopilot flew through " + body.name + " at " + radii + " radii");
            }
        }
        helper.fail("The autopilot did not get from " + origin + " to " + target.name + ", focus " + ship.focus + " at "
                + ship.position);
        return 0;
    }

    @GameTest(template = "empty")
    public static void autopilotReachesItsPlanet(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Planet second = new Planet(1222, "Second moon");
        second.star = 29;
        second.parent = PLANET;
        second.gravity = .5f;
        second.orbitalDistance = 150;
        galaxy.planets.put(second.id, second);
        Planet far = new Planet(1223, "Far planet");
        far.star = 29;
        far.orbitalDistance = 180;
        far.gravity = 1.4f;
        galaxy.planets.put(far.id, far);
        Planet farMoon = new Planet(1224, "Far moon");
        farMoon.star = 29;
        farMoon.parent = far.id;
        farMoon.gravity = .3f;
        galaxy.planets.put(farMoon.id, farMoon);
        int[] bodies = {PLANET, MOON, second.id, far.id, farMoon.id};
        for (int planet : bodies)
            for (int copy = 0; copy < 3; copy++) {
                Station station = new Station();
                station.deployed = true;
                station.orbitPlanet = planet;
                galaxy.newStation(station);
            }
        int longest = 0;
        Vec3[] sides = {
            new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1), new Vec3(-.6, -.2, -.7)
        };
        for (int origin : bodies)
            for (int goal : bodies)
                for (Vec3 side : sides) {
                    SpaceNavigation ship =
                            OrbitalMotion.launch(galaxy.planets.get(origin), galaxy, 1000 + longest * 7L);
                    Planet center = galaxy.planets.get(ship.focus), body = galaxy.planets.get(origin);
                    ship.position = OrbitalMotion.local(body, center, galaxy, ship.tick)
                            .add(side.normalize().scale(1.1 * SpaceNavigation.radius(body, false)));
                    OrbitalMotion.faceAbove(ship, 70, galaxy, ship.tick);
                    ship.route = new SpaceNavigation.Route(origin, goal);
                    longest = Math.max(longest, fly(helper, ship, galaxy, origin, goal));
                }
        helper.assertTrue(longest < 1200, "The longest flight took " + longest + " ticks");
        System.out.println("AUTOPILOT longest flight " + longest + " ticks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autopilotKeepsItsRoute(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(PLANET), galaxy, 0);
        ship.route = new SpaceNavigation.Route(PLANET, MOON);
        for (int tick = 0; tick < 20; tick++) {
            OrbitalMotion.tick(ship, galaxy, ship.tick + 1, THRUST, true);
            helper.assertTrue(ship.rcs && ship.orbit == null, "The autopilot switched RCS off");
        }
        SpaceNavigation loaded = SpaceNavigation.load(ship.save());
        helper.assertTrue(ship.route.equals(loaded.route()), "A restart lost the route");
        near(helper, loaded.velocity, ship.velocity, 0, "A restart changed the speed");
        for (int tick = 0; tick < 60; tick++) OrbitalMotion.tick(ship, galaxy, ship.tick + 1, THRUST, false);
        helper.assertTrue(
                ship.velocity.length() < 1e-9 && ship.target == null && ship.route != null,
                "The ship did not wait for its pilot");
        fly(helper, ship, galaxy, PLANET, MOON);
        fly(helper, loaded, galaxy, PLANET, MOON);
        SpaceNavigation lost = OrbitalMotion.launch(galaxy.planets.get(PLANET), galaxy, 0);
        lost.route = new SpaceNavigation.Route(PLANET, MOON);
        for (int tick = 0; tick < 40; tick++)
            OrbitalMotion.tick(lost, galaxy, lost.tick + 1, OrbitalMotion.Input.NONE, true);
        galaxy.planets.get(MOON).gasGiant = true;
        helper.assertTrue(!galaxy.planets.get(MOON).landable(), "The moon can still be landed on");
        fly(helper, lost, galaxy, PLANET, PLANET);
        helper.assertTrue(
                lost.route.returning() && lost.route.goal() == PLANET,
                "The ship kept a route to a planet it cannot land on");
        galaxy.planets.remove(PLANET);
        for (int tick = 0; tick < 5; tick++)
            helper.assertTrue(
                    OrbitalMotion.tick(lost, galaxy, lost.tick + 1, OrbitalMotion.Input.NONE, true) == null,
                    "A ship without any planet arrived");
        helper.succeed();
    }

    private static int dock(GameTestHelper helper, SpaceNavigation ship, GalaxyData galaxy, int planet, long station) {
        for (int tick = 1; tick <= 4000; tick++) {
            SpaceNavigation.Arrival arrival =
                    OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true);
            if (arrival != null) {
                helper.assertTrue(
                        arrival.planet() == planet && arrival.station() == station, "The ship docked at " + arrival);
                helper.assertTrue(ship.velocity.length() < 25, "The ship docked at " + ship.velocity.length());
                helper.assertTrue(
                        ship.aimed && ship.target.station() == station && ship.target.gap() < 25,
                        "The docking was not announced");
                return tick;
            }
            if (ship.focus == -1) continue;
            Planet center = galaxy.planets.get(ship.focus);
            for (Planet body : galaxy.planets.values()) {
                if (body.id != center.id && body.parent != center.id) continue;
                double radii = ship.position.distanceTo(OrbitalMotion.local(body, center, galaxy, ship.tick))
                        / SpaceNavigation.radius(body, false);
                helper.assertTrue(radii > .88, "The ship flew through " + body.name + " at " + radii + " radii");
            }
        }
        helper.fail("The ship did not reach station " + station + " from " + ship.position);
        return 0;
    }

    @GameTest(template = "empty")
    public static void autopilotDocksAtItsStation(GameTestHelper helper) {
        GalaxyData galaxy = galaxy();
        Planet giant = new Planet(1225, "Gas giant");
        giant.star = 29;
        giant.orbitalDistance = 170;
        giant.gasGiant = true;
        giant.gravity = 1.5f;
        galaxy.planets.put(giant.id, giant);
        int[] bodies = {PLANET, MOON, giant.id};
        List<Station> stations = new ArrayList<>();
        for (int planet : bodies)
            for (int copy = 0; copy < (planet == MOON ? 60 : 4); copy++) {
                Station station = new Station();
                station.deployed = true;
                station.orbitPlanet = planet;
                galaxy.newStation(station);
                if (copy % 15 < 2) stations.add(station);
            }
        int longest = 0;
        for (int origin : new int[] {PLANET, MOON})
            for (Station goal : stations) {
                SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(origin), galaxy, longest * 13L);
                ship.route = new SpaceNavigation.Route(origin, 0, goal.orbitPlanet, goal.id, false);
                helper.assertTrue(
                        ship.route.equals(SpaceNavigation.load(ship.save()).route()), "A restart lost the station");
                longest = Math.max(longest, dock(helper, ship, galaxy, goal.orbitPlanet, goal.id));
                Vec3 held = null;
                for (int tick = 0; tick < 200; tick++) {
                    helper.assertTrue(
                            OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true) != null,
                            "A waiting ship drifted away from the station");
                    if (tick == 10) held = OrbitalMotion.outward(ship, galaxy, ship.tick);
                }
                near(helper, OrbitalMotion.outward(ship, galaxy, ship.tick), held, 1, "A waiting ship moved");
            }
        for (Station home : stations)
            for (Station goal : stations) {
                if (home == goal) continue;
                Planet origin = galaxy.planets.get(home.orbitPlanet);
                SpaceNavigation ship = OrbitalMotion.launch(origin, galaxy, longest * 13L);
                OrbitalMotion.startBeside(ship, galaxy, ship.tick, home.id);
                ship.route = new SpaceNavigation.Route(origin.id, home.id, goal.orbitPlanet, goal.id, false);
                longest = Math.max(longest, dock(helper, ship, galaxy, goal.orbitPlanet, goal.id));
            }
        helper.assertTrue(longest < 1200, "The longest trip to a station took " + longest + " ticks");
        Station home = stations.getFirst(), goal = stations.getLast();
        for (int kind = 0; kind < 4; kind++) {
            SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(PLANET), galaxy, 0);
            OrbitalMotion.startBeside(ship, galaxy, 0, home.id);
            ship.route = new SpaceNavigation.Route(PLANET, home.id, goal.orbitPlanet, goal.id, false);
            for (int tick = 0; tick < 50; tick++)
                OrbitalMotion.tick(ship, galaxy, ship.tick + 1, OrbitalMotion.Input.NONE, true);
            if (kind == 0) goal.warpEta = 5000L;
            if (kind == 1) goal.attachedTo = home.id;
            if (kind == 2) goal.orbitPlanet = MOON;
            if (kind == 3) galaxy.stations.remove(goal.id);
            dock(helper, ship, galaxy, PLANET, home.id);
            helper.assertTrue(
                    ship.route.returning() && ship.route.station() == goal.id, "The ship forgot its destination");
            goal.warpEta = null;
            goal.attachedTo = null;
            goal.orbitPlanet = giant.id;
        }
        SpaceNavigation ship = OrbitalMotion.launch(galaxy.planets.get(PLANET), galaxy, 0);
        OrbitalMotion.startBeside(ship, galaxy, 0, home.id);
        ship.route = new SpaceNavigation.Route(PLANET, home.id, goal.orbitPlanet, goal.id, false);
        galaxy.stations.remove(home.id);
        fly(helper, ship, galaxy, home.orbitPlanet, PLANET);
        SpaceNavigation lost = OrbitalMotion.launch(giant, galaxy, 0);
        lost.route = new SpaceNavigation.Route(giant.id, home.id, giant.id, goal.id, false);
        OrbitalMotion.tick(lost, galaxy, 1, OrbitalMotion.Input.NONE, true);
        helper.assertTrue(lost.route == null, "A ship with nowhere to go kept the controls from its pilot");
        helper.succeed();
    }
}
