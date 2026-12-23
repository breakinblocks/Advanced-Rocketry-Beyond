package advRocketry.command;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.rocket.FlightDiagnostics;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;

final class FlightCommands {
    private FlightCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("flight")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("status")
                        .executes(context -> status(context.getSource()))
                        .then(Commands.argument("rocket", UuidArgument.uuid())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        FlightDiagnostics.loaded(
                                                        context.getSource().getServer())
                                                .stream()
                                                .map(UUID::toString),
                                        builder))
                                .executes(context ->
                                        status(context.getSource(), UuidArgument.getUuid(context, "rocket")))));
    }

    private static int status(CommandSourceStack source) {
        List<String> rockets = FlightDiagnostics.report(source.getServer());
        source.sendSuccess(
                () -> Component.literal("seamlessCrewedLaunches=" + AdvancedRocketryConfig.seamlessCrewedLaunches()
                        + " (new launches use legacy flight in this version), experimentalSpaceFlight="
                        + AdvancedRocketryConfig.experimentalSpaceFlight() + ", loaded rockets=" + rockets.size()),
                false);
        for (String rocket : rockets) source.sendSuccess(() -> Component.literal(rocket), false);
        return rockets.size();
    }

    private static int status(CommandSourceStack source, UUID id) {
        String rocket = FlightDiagnostics.report(source.getServer(), id);
        if (rocket == null) {
            source.sendFailure(Component.literal("Rocket " + id + " is not loaded"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(rocket), false);
        return 1;
    }
}
