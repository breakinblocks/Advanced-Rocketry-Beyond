package advRocketry.rocket;

import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class FlightDiagnostics {
    private FlightDiagnostics() {}

    public static List<UUID> loaded(MinecraftServer server) {
        return RocketEntity.loaded(server).map(Entity::getUUID).sorted().toList();
    }

    public static List<String> report(MinecraftServer server) {
        return RocketEntity.loaded(server)
                .sorted(Comparator.comparing(Entity::getUUID))
                .map(FlightDiagnostics::describe)
                .toList();
    }

    @Nullable
    public static String report(MinecraftServer server, UUID id) {
        RocketEntity rocket = RocketEntity.loaded(server, id);
        if (rocket != null) return describe(rocket);
        FlightOwnership index = FlightOwnership.of(server);
        FlightRecord record = index.record(id);
        if (record != null) return id + " is not loaded. " + FlightRepair.describe(record);
        return index.problem(id) == null
                ? null
                : id + " is not loaded. stuck=" + index.problem(id) + index.evidence(id);
    }

    static String describe(RocketEntity rocket) {
        List<String> crew = rocket.getPassengers().stream()
                .filter(Player.class::isInstance)
                .map(Entity::getScoreboardName)
                .toList();
        String text = String.format(
                Locale.ROOT,
                "%s phase=%s mode=%s dimension=%s position=%.1f,%.1f,%.1f crew=%s awaiting=%s target=%s pending=%s",
                rocket.getUUID(),
                phase(rocket),
                rocket.seamless.present() ? "seamless" : "legacy",
                rocket.level().dimension().location(),
                rocket.getX(),
                rocket.getY(),
                rocket.getZ(),
                crew,
                rocket.awaitingCrew,
                target(rocket),
                pending(rocket));
        List<String> problems = problems(rocket);
        return problems.isEmpty() ? text : text + " stuck=" + String.join("; ", problems);
    }

    private static String phase(RocketEntity rocket) {
        return switch (rocket.flight()) {
            case 0 -> rocket.asteroidRcs() ? "asteroid_rcs" : "landed";
            case 1 -> "ascending";
            case 2 -> "descending";
            case 3 -> "navigating";
            default -> "unknown(" + rocket.flight() + ")";
        };
    }

    private static String target(RocketEntity rocket) {
        int id = rocket.structure.destination;
        if (id == GalaxyData.SPACE_ID) return "station#" + rocket.structure.stationId;
        Planet planet = galaxy(rocket).planets.get(id);
        return planet == null ? "unknown#" + id : planet.name + "#" + id;
    }

    private static String pending(RocketEntity rocket) {
        if (rocket.flight() == 1) return (rocket.freeLaunch ? "free_flight@" : "transfer@") + rocket.transferHeight;
        return rocket.flight() == 2 ? "landing@" + rocket.landingY : "none";
    }

    private static List<String> problems(RocketEntity rocket) {
        List<String> problems = new ArrayList<>();
        String envelope = rocket.seamless.reason();
        if (envelope != null) problems.add(envelope);
        if (rocket.ownershipProblem != null) problems.add(rocket.ownershipProblem);
        if (FlightOwnership.holds(rocket)) problems.add("waiting for the last transfer to be saved");
        MinecraftServer server = rocket.level().getServer();
        if (FlightOwnership.of(server).landings.holds(rocket, server.getTickCount()))
            problems.add("waiting for a free landing site");
        if (rocket.flight() < 0 || rocket.flight() > 3) problems.add("flight state is not recognized");
        if (rocket.flight() != 0 && !rocket.awaitingCrew.isEmpty()) problems.add("waiting for offline crew");
        if (rocket.flight() == 3) {
            SpaceNavigation navigation = rocket.navigation;
            if (navigation == null) problems.add("navigation data is missing");
            else {
                GalaxyData galaxy = galaxy(rocket);
                if (!galaxy.stars.containsKey(navigation.star))
                    problems.add("navigation star " + navigation.star + " is missing");
                if (navigation.focus != -1 && !galaxy.planets.containsKey(navigation.focus))
                    problems.add("navigation body " + navigation.focus + " is missing");
            }
        }
        return problems;
    }

    private static GalaxyData galaxy(RocketEntity rocket) {
        return GalaxyData.get(rocket.level().getServer());
    }
}
