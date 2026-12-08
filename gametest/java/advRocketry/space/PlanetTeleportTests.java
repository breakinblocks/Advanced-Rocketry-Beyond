package advRocketry.space;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class PlanetTeleportTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void tpCreatesAnUnvisitedPlanetAndMovesThePlayer(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var galaxy = GalaxyData.get(server);
        Planet target = galaxy.planets.values().stream()
                .filter(planet ->
                        planet.landable() && planet.id != GalaxyData.SPACE_ID && server.getLevel(planet.key()) == null)
                .findFirst()
                .orElse(null);
        if (target == null) {
            helper.fail("No unvisited landable planet to test with");
            return;
        }
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "planet-tp-test"), false);
        var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        try {
            var source = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
            server.getCommands().performPrefixedCommand(source, "advancedrocketry tp adv_rocketry:no_such_planet");
            helper.assertTrue(player.level() == helper.getLevel(), "An unknown planet id moved the player");
            server.getCommands().performPrefixedCommand(source, "advancedrocketry tp " + target.dimension);
            helper.assertTrue(server.getLevel(target.key()) != null, "The planet's dimension was not created");
            helper.assertTrue(
                    player.level().dimension().equals(target.key()), "The player was not moved to " + target.name);
            helper.assertTrue(
                    !player.level().getBlockState(player.blockPosition()).isSolid(),
                    "The player was placed inside the ground");
        } finally {
            server.getPlayerList().remove(player);
            channel.finishAndReleaseAll();
        }
        helper.succeed();
    }
}
