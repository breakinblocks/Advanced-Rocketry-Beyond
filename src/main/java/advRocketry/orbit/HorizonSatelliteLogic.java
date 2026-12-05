package advRocketry.orbit;

import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.Star;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

/** A deployed Horizon satellite can amplify one generator at a time. */
public final class HorizonSatelliteLogic {
    private HorizonSatelliteLogic() {}

    public static boolean blackHoleSystem(GalaxyData galaxy, int planetId) {
        Planet planet = galaxy.planets.get(planetId);
        Star star = planet == null ? null : galaxy.stars.get(planet.star);
        return star != null && star.blackHole();
    }

    public static void unlink(OrbitalBlockEntity controller) {
        if (!(controller.getLevel() instanceof ServerLevel level)) return;
        GalaxyData galaxy = GalaxyData.get(level.getServer());
        Satellite satellite = galaxy.satellites.get(controller.horizonSatelliteId);
        GlobalPos target = GlobalPos.of(level.dimension(), controller.getBlockPos());
        if (satellite != null && target.equals(satellite.horizonTarget)) {
            satellite.horizonTarget = null;
            galaxy.setDirty();
        }
        controller.horizonSatelliteId = 0;
        controller.horizonModules = HorizonModules.NONE;
        controller.setChanged();
    }

    public static HorizonModules linkedModules(OrbitalBlockEntity controller) {
        if (!(controller.getLevel() instanceof ServerLevel level)) return HorizonModules.NONE;
        long id = SatelliteLink.read(controller.inventory.getStackInSlot(0));
        if (id != controller.horizonSatelliteId) {
            unlink(controller);
            controller.horizonSatelliteId = id;
            controller.setChanged();
        }
        controller.horizonModules = HorizonModules.NONE;
        GalaxyData galaxy = GalaxyData.get(level.getServer());
        Satellite satellite = galaxy.satellites.get(id);
        int orbit = StationLogic.orbitPlanet(galaxy, level, controller.getBlockPos());
        if (satellite == null
                || !satellite.orbits(SatelliteType.HORIZON, orbit)
                || !blackHoleSystem(galaxy, orbit)
                || !satellite.horizonModules.active()) return HorizonModules.NONE;
        Station station = StationLogic.at(galaxy, level, controller.getBlockPos());
        if (station != null && station.warpEta != null) return HorizonModules.NONE;
        GlobalPos target = GlobalPos.of(level.dimension(), controller.getBlockPos());
        if (satellite.horizonTarget != null && !target.equals(satellite.horizonTarget)) return HorizonModules.NONE;
        if (satellite.horizonTarget == null) {
            satellite.horizonTarget = target;
            galaxy.setDirty();
        }
        controller.horizonModules = satellite.horizonModules;
        return controller.horizonModules;
    }
}
