package advRocketry.rocket;

import advRocketry.Main;
import advRocketry.orbit.Station;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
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
        near(helper, ship.velocity, before, 1e-9, "Leaving the moon changed the ship's speed");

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
            near(helper, ship.position, position, 1e-6, "Leaving the planet moved the ship");
            near(helper, ship.velocity, velocity, 1e-9, "Leaving the planet changed the ship's speed");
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
        near(helper, ship.velocity, up, 1e-9, "Controls worked with RCS off");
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
}
