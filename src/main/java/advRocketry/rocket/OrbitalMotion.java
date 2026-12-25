package advRocketry.rocket;

import advRocketry.orbit.Station;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

public final class OrbitalMotion {
    static final double SOLAR_SCALE = 10;
    private static final double LAUNCH_RADII = 1.1;
    private static final double EDGE_RADII = 16;
    private static final double ENTRY_SHARE = .75;
    private static final double FOLLOW_RADII = 6;
    private static final double RELEASE_RADII = 8;
    private static final double SURFACE_SHARE = Math.sqrt(.5);
    private static final double STATION_RANGE = 100;
    private static final double MAX_SPEED = 100;
    private static final double MAIN_THRUST = 2;
    private static final double SIDE_THRUST = .5;
    private static final double DAMPING = .98;
    static final double MAX_SPIN = 3;
    static final double SPIN_STEP = .5;

    public record Input(int thrust, int strafe, int vertical, int pitch, int yaw, int roll) {
        public static final Input NONE = new Input(0, 0, 0, 0, 0, 0);

        boolean valid() {
            return valid(thrust) && valid(strafe) && valid(vertical) && valid(pitch) && valid(yaw) && valid(roll);
        }

        private static boolean valid(int value) {
            return value >= -1 && value <= 1;
        }
    }

    private OrbitalMotion() {}

    static SpaceNavigation launch(Planet origin, GalaxyData galaxy, long ticks) {
        SpaceNavigation ship = SpaceNavigation.launch(origin, galaxy);
        ship.orbital = true;
        ship.tick = ticks;
        ship.reference = ship.focus;
        Planet center = galaxy.planets.get(ship.focus);
        if (origin.id == ship.focus || origin.parent != ship.focus) return ship;
        Vec3 body = local(origin, center, galaxy, ticks);
        ship.reference = origin.id;
        ship.position = body.add(body.normalize().scale(SpaceNavigation.radius(origin, false) * LAUNCH_RADII));
        return ship;
    }

    @Nullable
    static SpaceNavigation.Arrival tick(
            SpaceNavigation ship, GalaxyData galaxy, long ticks, Input input, boolean piloted) {
        if (ship.focus != -1 && !galaxy.planets.containsKey(ship.focus)) {
            ship.velocity = ship.spin = Vec3.ZERO;
            ship.tick = ticks;
            return null;
        }
        long previous = ship.tick;
        follow(ship, galaxy, ticks);
        Vec3 start = ship.position;
        steer(ship, input, piloted);
        if (ship.focus == -1) {
            enterPlanet(ship, galaxy, ticks);
            return null;
        }
        Planet center = galaxy.planets.get(ship.focus);
        SpaceNavigation.Arrival arrival = arrival(ship, start, center, galaxy, previous, ticks);
        if (arrival != null) return arrival;
        if (ship.position.length() > edge(center, galaxy)) leavePlanet(ship, center, galaxy, ticks);
        else chooseReference(ship, center, galaxy, ticks);
        return null;
    }

    private static void steer(SpaceNavigation ship, Input input, boolean piloted) {
        if (ship.rcs || !piloted) {
            ship.spin = new Vec3(
                    spin(ship.spin.x, input.pitch), spin(ship.spin.y, input.yaw), spin(ship.spin.z, input.roll));
            Vec3 thrust =
                    new Vec3(-input.strafe * SIDE_THRUST, input.vertical * SIDE_THRUST, input.thrust * MAIN_THRUST);
            ship.velocity = thrust.equals(Vec3.ZERO)
                    ? ship.velocity.scale(DAMPING)
                    : ship.velocity.add(rotate(ship.attitude, thrust));
        }
        if (!ship.spin.equals(Vec3.ZERO)) {
            ship.attitude
                    .rotateY(-Math.toRadians(ship.spin.y))
                    .rotateX(-Math.toRadians(ship.spin.x))
                    .rotateZ(Math.toRadians(ship.spin.z))
                    .normalize();
            Vec3 nose = rotate(ship.attitude, new Vec3(0, 0, 1));
            if (nose.horizontalDistanceSqr() > 1e-4) ship.yaw = (float) Math.toDegrees(Math.atan2(-nose.x, nose.z));
        }
        if (ship.velocity.length() > MAX_SPEED)
            ship.velocity = ship.velocity.normalize().scale(MAX_SPEED);
        ship.position = ship.position.add(ship.velocity);
    }

    private static double spin(double current, int input) {
        return current + Math.clamp(input * MAX_SPIN - current, -SPIN_STEP, SPIN_STEP);
    }

    static void face(SpaceNavigation ship, float yaw) {
        ship.yaw = yaw;
        ship.attitude = attitude(0, 0, 0, 0, yaw);
    }

    public static Vector3d view(Quaterniondc attitude, float yaw, float pitch) {
        Vector3d angles = new Quaterniond(attitude)
                .rotateYXZ(Math.PI - Math.toRadians(yaw), -Math.toRadians(pitch), 0)
                .getEulerAnglesYXZ(new Vector3d());
        return new Vector3d(180 - Math.toDegrees(angles.y), -Math.toDegrees(angles.x), -Math.toDegrees(angles.z));
    }

    static Vec3 rotate(Quaterniondc attitude, Vec3 local) {
        Vector3d rotated = attitude.transform(new Vector3d(local.x, local.y, local.z));
        return new Vec3(rotated.x, rotated.y, rotated.z);
    }

    static Quaterniond attitude(double x, double y, double z, double w, float yaw) {
        Quaterniond attitude = new Quaterniond(x, y, z, w);
        double length = attitude.lengthSquared();
        if (!Double.isFinite(length) || length < 1e-6) return new Quaterniond().rotateY(-Math.toRadians(yaw));
        return attitude.normalize();
    }

    private static void follow(SpaceNavigation ship, GalaxyData galaxy, long ticks) {
        long last = ship.tick;
        ship.tick = ticks;
        if (ship.focus == -1 || ship.reference == ship.focus) return;
        Planet center = galaxy.planets.get(ship.focus);
        Planet body = galaxy.planets.get(ship.reference);
        if (body == null || body.parent != ship.focus) {
            ship.reference = ship.focus;
            ship.velocity = Vec3.ZERO;
            return;
        }
        ship.position =
                ship.position.add(local(body, center, galaxy, ticks)).subtract(local(body, center, galaxy, last));
    }

    @Nullable
    private static SpaceNavigation.Arrival arrival(
            SpaceNavigation ship, Vec3 start, Planet center, GalaxyData galaxy, long previous, long ticks) {
        SpaceNavigation.Arrival station = null;
        double nearest = STATION_RANGE;
        Vec3 carried = drift(ship.reference, center, galaxy, previous, ticks);
        for (Planet planet : galaxy.planets.values()) {
            if (planet.id != center.id && planet.parent != center.id) continue;
            Vec3 body = local(planet, center, galaxy, ticks);
            Vec3 from = start.subtract(carried).add(drift(planet.id, center, galaxy, previous, ticks));
            if (planet.landable()
                    && distance(from, ship.position, body) < SpaceNavigation.radius(planet, false) * SURFACE_SHARE)
                return new SpaceNavigation.Arrival(planet.id, 0);
            List<Map.Entry<Long, Station>> stations = SpaceNavigation.stations(galaxy, planet.id);
            for (int index = 0; index < stations.size(); index++) {
                double distance = distance(
                        from, ship.position, SpaceNavigation.stationPosition(planet, body, index, stations.size()));
                if (distance >= nearest) continue;
                nearest = distance;
                station = new SpaceNavigation.Arrival(
                        planet.id, stations.get(index).getKey());
            }
        }
        return station;
    }

    private static Vec3 drift(int planet, Planet center, GalaxyData galaxy, long previous, long ticks) {
        Planet body = galaxy.planets.get(planet);
        if (body == null || body.id == center.id || ticks - previous != 1) return Vec3.ZERO;
        return local(body, center, galaxy, ticks).subtract(local(body, center, galaxy, previous));
    }

    private static double distance(Vec3 from, Vec3 to, Vec3 point) {
        Vec3 path = to.subtract(from);
        double length = path.lengthSqr();
        double share = length < 1e-9 ? 0 : Math.clamp(point.subtract(from).dot(path) / length, 0, 1);
        return from.add(path.scale(share)).distanceTo(point);
    }

    private static void chooseReference(SpaceNavigation ship, Planet center, GalaxyData galaxy, long ticks) {
        int chosen = center.id;
        double nearest = Double.MAX_VALUE;
        for (Planet planet : galaxy.planets.values()) {
            if (planet.parent != center.id) continue;
            double radii = ship.position.distanceTo(local(planet, center, galaxy, ticks))
                    / SpaceNavigation.radius(planet, false);
            if (radii >= nearest || radii > (planet.id == ship.reference ? RELEASE_RADII : FOLLOW_RADII)) continue;
            nearest = radii;
            chosen = planet.id;
        }
        if (chosen == ship.reference) return;
        ship.velocity = ship.velocity
                .add(velocity(ship.reference, center, galaxy, ticks))
                .subtract(velocity(chosen, center, galaxy, ticks));
        ship.reference = chosen;
    }

    private static void leavePlanet(SpaceNavigation ship, Planet center, GalaxyData galaxy, long ticks) {
        ship.position = solar(center, galaxy, ticks).add(ship.position.scale(1 / SOLAR_SCALE));
        ship.velocity = ship.velocity
                .add(velocity(ship.reference, center, galaxy, ticks))
                .scale(1 / SOLAR_SCALE)
                .add(solarVelocity(center, galaxy, ticks));
        ship.focus = ship.reference = -1;
    }

    private static void enterPlanet(SpaceNavigation ship, GalaxyData galaxy, long ticks) {
        Planet chosen = null;
        double nearest = ENTRY_SHARE;
        for (Planet planet : galaxy.planets.values()) {
            if (planet.id < 0 || planet.parent >= 0 || planet.star != ship.star) continue;
            double share = ship.position.distanceTo(solar(planet, galaxy, ticks)) * SOLAR_SCALE / edge(planet, galaxy);
            if (share >= nearest) continue;
            nearest = share;
            chosen = planet;
        }
        if (chosen == null) return;
        ship.position = ship.position.subtract(solar(chosen, galaxy, ticks)).scale(SOLAR_SCALE);
        ship.velocity =
                ship.velocity.subtract(solarVelocity(chosen, galaxy, ticks)).scale(SOLAR_SCALE);
        if (ship.velocity.length() > MAX_SPEED)
            ship.velocity = ship.velocity.normalize().scale(MAX_SPEED);
        ship.focus = ship.reference = chosen.id;
    }

    static double edge(Planet center, GalaxyData galaxy) {
        double edge = SpaceNavigation.radius(center, false) * EDGE_RADII;
        for (Planet moon : galaxy.planets.values())
            if (moon.parent == center.id)
                edge = Math.max(
                        edge,
                        SpaceNavigation.bodyPosition(moon, galaxy.stars.get(center.star), center, 0)
                                        .length()
                                + SpaceNavigation.radius(moon, false) * RELEASE_RADII);
        return edge;
    }

    static Vec3 local(Planet planet, Planet center, GalaxyData galaxy, long ticks) {
        return planet.id == center.id ? Vec3.ZERO : bodyPosition(planet, center, galaxy, ticks);
    }

    static Vec3 velocity(int planet, Planet center, GalaxyData galaxy, long ticks) {
        Planet body = galaxy.planets.get(planet);
        if (body == null || body.id == center.id) return Vec3.ZERO;
        return local(body, center, galaxy, ticks + 1).subtract(local(body, center, galaxy, ticks));
    }

    static Vec3 solar(Planet planet, GalaxyData galaxy, long ticks) {
        return bodyPosition(planet, null, galaxy, ticks);
    }

    static Vec3 solarVelocity(Planet planet, GalaxyData galaxy, long ticks) {
        return solar(planet, galaxy, ticks + 1).subtract(solar(planet, galaxy, ticks));
    }

    private static Vec3 bodyPosition(Planet planet, @Nullable Planet center, GalaxyData galaxy, long ticks) {
        Star star = galaxy.stars.get(planet.star);
        return SpaceNavigation.bodyPosition(planet, star, center, ticks);
    }
}
