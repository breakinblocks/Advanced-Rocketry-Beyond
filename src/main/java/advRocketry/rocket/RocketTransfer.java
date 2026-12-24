package advRocketry.rocket;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.orbit.LandingPadLogic;
import advRocketry.orbit.SatelliteLogic;
import advRocketry.orbit.Station;
import advRocketry.orbit.StationLogic;
import advRocketry.space.AdvancementLogic;
import advRocketry.space.GalaxyData;
import advRocketry.space.Milestone;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

final class RocketTransfer {
    private RocketTransfer() {}

    static void enterSpaceFlight(RocketEntity rocket, ServerLevel level) {
        GalaxyData galaxy = GalaxyData.get(level.getServer());
        Planet origin = galaxy.planet(level);
        if (origin.id == GalaxyData.SPACE_ID) {
            Station station = StationLogic.at(galaxy, rocket.level(), rocket.blockPosition());
            origin = station == null ? null : galaxy.planets.get(station.orbitPlanet);
        }
        if (origin == null || !(rocket.getFirstPassenger() instanceof Player)) {
            rocket.freeLaunch = false;
            abortTransfer(rocket, level);
            return;
        }
        FlightOwnership.Move move = null;
        if (FlightOwnership.protects(rocket)) {
            move = FlightOwnership.begin(rocket, level);
            if (move == null) {
                rocket.freeLaunch = false;
                abortTransfer(rocket, level);
                return;
            }
        }
        CompoundTag deployment = move == null ? null : FlightOwnership.deployment(rocket, level);
        int deployed = SatelliteLogic.deployCargo(level, rocket.structure, rocket.blockPosition())
                + StationLogic.deployCargo(level, rocket.structure, rocket.blockPosition());
        rocket.navigation = SpaceNavigation.launch(origin, galaxy);
        rocket.freeLaunch = false;
        rocket.sync(RocketEntity.NAVIGATION, rocket.navigation.save());
        rocket.sync(RocketEntity.FLIGHT, 3);
        ServerLevel destination = PlanetRuntime.create(level.getServer(), galaxy.planets.get(GalaxyData.SPACE_ID));
        // Physical ships stay above the station construction space; navigation has its own coordinates.
        Vec3 location = new Vec3(rocket.getX(), Math.max(1024, AdvancedRocketryConfig.orbitHeight()), rocket.getZ());
        destination.getChunkAt(BlockPos.containing(location));
        ChunkPos departure = rocket.chunkPosition();
        rocket.transit.release();
        Entity transferred = rocket.changeDimension(new DimensionTransition(
                destination, location, Vec3.ZERO, 0, 0, DimensionTransition.PLACE_PORTAL_TICKET));
        RocketEntity owner = rocket;
        if (move != null) {
            transferred = move.commit(transferred, deployed > 0 ? deployment : null);
            owner = move.owner();
        }
        if (transferred instanceof RocketEntity moved) {
            moved.transit.update();
            TransferSaves.request(level, departure, moved);
        } else {
            owner.freeLaunch = false;
            owner.navigation = null;
            owner.sync(RocketEntity.NAVIGATION, new CompoundTag());
            abortTransfer(owner, level);
        }
    }

    static void transfer(RocketEntity rocket, ServerLevel level) {
        transfer(rocket, level, AdvancedRocketryConfig.travelWithinStarSystem());
    }

    static void transfer(RocketEntity rocket, ServerLevel level, boolean withinStarSystem) {
        GalaxyData galaxy = GalaxyData.get(level.getServer());
        Planet target = galaxy.planets.get(rocket.structure.destination);
        if (target == null) {
            abortTransfer(rocket, level);
            return;
        }
        int source = galaxy.planet(level).id;
        double x = rocket.getX(), z = rocket.getZ();
        Station station = null;
        if (target.id == GalaxyData.SPACE_ID) {
            station = rocket.navigation != null
                    ? galaxy.stations.get(rocket.structure.stationId)
                    : StationLogic.target(galaxy, source, rocket.structure.stationId, withinStarSystem);
            if (station == null) {
                abortTransfer(rocket, level);
                return;
            }
            x = station.x + rocket.structure.width / 2d;
            z = station.z + rocket.structure.depth / 2d;
        }
        if (rocket.navigation != null && target.id != GalaxyData.SPACE_ID) {
            x = rocket.launchX;
            z = rocket.launchZ;
        }
        ServerLevel destination = PlanetRuntime.create(level.getServer(), target);
        BlockPos arrivalPad = station == null
                ? null
                : LandingPadLogic.arrivalPad(
                        destination, station, rocket.selectedLandingPad(rocket.structure.stationId), rocket);
        if (rocket.overridePlanet == target.id) {
            x = rocket.overrideX;
            z = rocket.overrideZ;
            arrivalPad = null;
        } else if (arrivalPad != null) {
            x = arrivalPad.getX() + .5;
            z = arrivalPad.getZ() + .5;
        }
        int top = station == null
                ? rocket.findLandingHeight(destination, x, z)
                : rocket.findLandingHeight(destination, x, z, station.y + 1);
        if (arrivalPad != null) top = Math.max(top, arrivalPad.getY() + 1);
        destination.getChunkAt(BlockPos.containing(x, top, z));
        FlightOwnership.Move move = null;
        if (rocket.navigation != null && FlightOwnership.protects(rocket)) {
            move = FlightOwnership.begin(rocket, level);
            if (move == null) {
                rocket.navigation.velocity = Vec3.ZERO;
                rocket.sync(RocketEntity.NAVIGATION, rocket.navigation.save());
                return;
            }
        }
        rocket.structure.destination = source;
        rocket.overridePlanet = Integer.MIN_VALUE;
        rocket.landingY = top;
        rocket.verticalSpeed = -.1;
        rocket.sync(RocketEntity.FLIGHT, 2);
        SpaceNavigation previousNavigation = rocket.navigation;
        rocket.navigation = null;
        rocket.sync(RocketEntity.NAVIGATION, new CompoundTag());
        boolean flat = previousNavigation != null
                && station == null
                && AdvancedRocketryConfig.seamlessCrewedLaunches()
                && rocket.getFirstPassenger() instanceof Player;
        rocket.sync(RocketEntity.TILT, flat ? RocketAttitude.FLAT : 0f);
        ChunkPos departure = rocket.chunkPosition();
        rocket.transit.release();
        Entity transferred = rocket.changeDimension(new DimensionTransition(
                destination,
                new Vec3(x, top + (target.id == GalaxyData.SPACE_ID ? 100 : 200), z),
                Vec3.ZERO,
                flat ? rocket.getYRot() : 0,
                0,
                DimensionTransition.PLACE_PORTAL_TICKET));
        RocketEntity owner = rocket;
        if (move != null) {
            transferred = move.commit(transferred, null);
            owner = move.owner();
        }
        if (transferred == null) {
            owner.structure.destination = target.id;
            if (previousNavigation == null) abortTransfer(owner, level);
            else {
                owner.navigation = previousNavigation;
                owner.navigation.velocity = Vec3.ZERO;
                owner.sync(RocketEntity.NAVIGATION, owner.navigation.save());
                owner.sync(RocketEntity.FLIGHT, 3);
                owner.transit.update();
            }
        } else if (transferred instanceof RocketEntity arriving) {
            arriving.transit.update();
            if (GalaxyData.LUNA.equals(target.location)) {
                boolean first = !galaxy.reachedMoon;
                boolean playerArrived = false;
                for (Entity passenger : arriving.getPassengers())
                    if (passenger instanceof ServerPlayer player) {
                        playerArrived = true;
                        AdvancementLogic.grant(player, Milestone.MOON_LANDING);
                        if (first) AdvancementLogic.grant(player, Milestone.FIRST_MOON_LANDING);
                    }
                if (playerArrived) {
                    galaxy.reachedMoon = true;
                    galaxy.setDirty();
                }
            }
            TransferSaves.request(level, departure, arriving);
        }
    }

    static void abortTransfer(RocketEntity rocket, ServerLevel level) {
        rocket.overridePlanet = Integer.MIN_VALUE;
        rocket.landingY = rocket.findLandingHeight(level);
        rocket.verticalSpeed = 0;
        rocket.sync(RocketEntity.FLIGHT, 2);
        rocket.transit.update();
    }
}
