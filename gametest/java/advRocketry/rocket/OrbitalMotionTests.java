package advRocketry.rocket;

import advRocketry.Main;
import advRocketry.orbit.Station;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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
                    OrbitalMotion.tick(ship, galaxy, tick, 0, 0, 0) == null, "A parked ship arrived somewhere");
        helper.assertTrue(
                moon(galaxy, 9000).distanceTo(moon(galaxy, 5000)) > radius, "The moon did not move during the test");
        near(helper, ship.position.subtract(moon(galaxy, 9000)), offset, 1e-3, "The moon left the ship behind");
        SpaceNavigation loaded = SpaceNavigation.load(ship.save());
        helper.assertTrue(loaded.save().equals(ship.save()), "A restart lost the orbital state");
        for (long tick : new long[] {90000, 90001, 200, 201}) {
            OrbitalMotion.tick(loaded, galaxy, tick, 0, 0, 0);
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
        Vec3 before = ship.velocity.scale(.98).add(OrbitalMotion.velocity(MOON, planet, galaxy, 1));
        OrbitalMotion.tick(ship, galaxy, 1, 0, 0, 0);
        helper.assertTrue(ship.reference == PLANET, "The ship still follows a moon it left");
        near(helper, ship.velocity, before, 1e-9, "Leaving the moon changed the ship's speed");

        double edge = OrbitalMotion.edge(planet, galaxy);
        for (Vec3 direction :
                new Vec3[] {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(-.6, 0, .8)}) {
            ship.focus = ship.reference = PLANET;
            ship.position = direction.scale(edge - 1);
            ship.velocity = direction.scale(40);
            Vec3 position = OrbitalMotion.solar(planet, galaxy, 2)
                    .add(direction.scale((edge - 1 + 40 * .98) / OrbitalMotion.SOLAR_SCALE));
            Vec3 velocity = direction
                    .scale(40 * .98 / OrbitalMotion.SOLAR_SCALE)
                    .add(OrbitalMotion.solarVelocity(planet, galaxy, 2));
            OrbitalMotion.tick(ship, galaxy, 2, 0, 0, 0);
            helper.assertTrue(ship.focus == -1, "The ship did not leave the planet");
            near(helper, ship.position, position, 1e-6, "Leaving the planet moved the ship");
            near(helper, ship.velocity, velocity, 1e-9, "Leaving the planet changed the ship's speed");
            ship.velocity = Vec3.ZERO;
            OrbitalMotion.tick(ship, galaxy, 3, 0, 0, 0);
            helper.assertTrue(ship.focus == -1, "The ship bounced back at the edge");

            Vec3 offset = direction.scale(edge * .75 / OrbitalMotion.SOLAR_SCALE - 1);
            ship.position = OrbitalMotion.solar(planet, galaxy, 4).add(offset);
            OrbitalMotion.tick(ship, galaxy, 4, 0, 0, 0);
            helper.assertTrue(ship.focus == PLANET, "The ship did not enter the planet's space");
            near(helper, ship.position, offset.scale(OrbitalMotion.SOLAR_SCALE), 1e-5, "Entering moved the ship");
            OrbitalMotion.tick(ship, galaxy, 5, 0, 0, 0);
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
            arrival = OrbitalMotion.tick(ship, galaxy, tick, 0, 0, 0);
        helper.assertTrue(arrival != null && arrival.planet() == MOON, "A descent to the moon did not arrive");

        Station station = new Station();
        station.deployed = true;
        station.orbitPlanet = MOON;
        galaxy.stations.put(91L, station);
        ship = OrbitalMotion.launch(galaxy.planets.get(MOON), galaxy, 100);
        ship.position = SpaceNavigation.stationPosition(galaxy.planets.get(MOON), moon(galaxy, 100), 0, 1)
                .add(0, 0, 150);
        ship.velocity = Vec3.ZERO;
        helper.assertTrue(OrbitalMotion.tick(ship, galaxy, 101, 0, 0, 0) == null, "The station docked from too far");
        ship.velocity = new Vec3(0, 0, -60);
        arrival = OrbitalMotion.tick(ship, galaxy, 102, 0, 0, 0);
        helper.assertTrue(arrival != null && arrival.station() == 91, "The station approach did not arrive");

        ship.velocity = new Vec3(3, 0, 0);
        Vec3 position = ship.position;
        Planet moon = galaxy.planets.remove(MOON);
        helper.assertTrue(
                OrbitalMotion.tick(ship, galaxy, 103, 0, 0, 0) == null
                        && ship.reference == PLANET
                        && ship.position.equals(position),
                "Removing the moon moved the ship");
        Planet planet = galaxy.planets.remove(PLANET);
        ship.velocity = new Vec3(3, 0, 0);
        OrbitalMotion.tick(ship, galaxy, 104, 1, 1, 1);
        helper.assertTrue(
                ship.focus == PLANET && ship.position.equals(position) && ship.velocity.equals(Vec3.ZERO),
                "The ship kept flying without a planet to refer to");
        galaxy.planets.put(planet.id, planet);
        galaxy.planets.put(moon.id, moon);
        OrbitalMotion.tick(ship, galaxy, 105, 1, 0, 0);
        helper.assertTrue(ship.velocity.length() > 1, "The ship stayed frozen after its planet came back");
        helper.assertTrue(
                !SpaceNavigation.launch(moon, galaxy).save().contains("orbital"),
                "An unprotected flight was given orbital motion");
        helper.succeed();
    }
}
