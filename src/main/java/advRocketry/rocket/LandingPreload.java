package advRocketry.rocket;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.orbit.Station;
import advRocketry.orbit.StationLogic;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

final class LandingPreload {
    private static final int RENEW_TICKS = 20;
    private static final double NEAR = 2000;
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("advanced_rocketry_approach", Comparator.comparingLong(ChunkPos::toLong), 60);

    private LandingPreload() {}

    static void tick(RocketEntity rocket, ServerLevel from) {
        if (from.getServer().getTickCount() % RENEW_TICKS == 0 && AdvancedRocketryConfig.chunkLoading("rockets"))
            preload(rocket, from);
    }

    static void preload(RocketEntity rocket, ServerLevel from) {
        GalaxyData galaxy = GalaxyData.get(from.getServer());
        Planet target;
        Station station = null;
        double x = rocket.getX(), z = rocket.getZ();
        if (rocket.navigation != null) {
            SpaceNavigation.Arrival near = rocket.navigation.nearest(
                    galaxy, from.getServer().overworld().getGameTime(), NEAR);
            if (near == null) return;
            target = galaxy.planets.get(near.station() == 0 ? near.planet() : GalaxyData.SPACE_ID);
            station = near.station() == 0 ? null : galaxy.stations.get(near.station());
            x = rocket.launchX;
            z = rocket.launchZ;
        } else if (rocket.freeLaunch) target = galaxy.planets.get(GalaxyData.SPACE_ID);
        else {
            target = galaxy.planets.get(rocket.structure.destination);
            if (target != null && target.id == GalaxyData.SPACE_ID) {
                station = StationLogic.target(
                        galaxy,
                        galaxy.planet(from).id,
                        rocket.structure.stationId,
                        AdvancedRocketryConfig.travelWithinStarSystem());
                if (station == null) return;
            }
        }
        if (target == null || !target.landable()) return;
        Set<ChunkPos> area = new HashSet<>();
        if (rocket.overridePlanet == target.id) cover(area, rocket, rocket.overrideX, rocket.overrideZ);
        else if (station == null) cover(area, rocket, x, z);
        else {
            cover(area, rocket, station.x + rocket.structure.width / 2d, station.z + rocket.structure.depth / 2d);
            for (long saved : station.landingPads.keySet()) {
                BlockPos pad = BlockPos.of(saved);
                cover(area, rocket, pad.getX() + .5, pad.getZ() + .5);
            }
        }
        ServerLevel destination = PlanetRuntime.create(from.getServer(), target);
        for (ChunkPos chunk : area) destination.getChunkSource().addRegionTicket(TICKET, chunk, 0, chunk);
    }

    private static void cover(Set<ChunkPos> area, RocketEntity rocket, double x, double z) {
        double reach = Math.max(rocket.structure.width, rocket.structure.depth) / 2d + LaunchPad.ROCKET_SIZE;
        for (int chunkX = SectionPos.blockToSectionCoord(x - reach);
                chunkX <= SectionPos.blockToSectionCoord(x + reach);
                chunkX++)
            for (int chunkZ = SectionPos.blockToSectionCoord(z - reach);
                    chunkZ <= SectionPos.blockToSectionCoord(z + reach);
                    chunkZ++) area.add(new ChunkPos(chunkX, chunkZ));
    }
}
