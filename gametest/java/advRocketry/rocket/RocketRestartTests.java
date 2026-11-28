package advRocketry.rocket;

import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class RocketRestartTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void crewedLunarAscentSurvivesReconnect(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var galaxy = GalaxyData.get(server);
        Planet luna = galaxy.planets.values().stream()
                .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                .findFirst()
                .orElseThrow();
        var moon = PlanetRuntime.create(server, luna);
        BlockPos pad = new BlockPos(9000, 120, 9000);
        moon.getChunkAt(pad);
        moon.setBlock(pad.below(), Blocks.STONE.defaultBlockState(), 2);
        RocketStructure structure = new RocketStructure();
        structure.seats = 1;
        structure.height = 2;
        structure.thrust = 1000;
        structure.destination = GalaxyData.EARTH_ID;
        structure.cells.add(new RocketStructure.Cell(
                BlockPos.ZERO,
                RocketRegistry.PARTS.get("guidance_computer").get().defaultBlockState(),
                new CompoundTag()));
        structure.cells.add(new RocketStructure.Cell(
                new BlockPos(0, 1, 0), RocketRegistry.PARTS.get("seat").get().defaultBlockState(), new CompoundTag()));
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(moon);
        rocket.initialize(structure, pad);
        moon.addFreshEntity(rocket);
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "restart-test"), false);
        var pilot = new ServerPlayer(server, moon, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, pilot, cookie);
        pilot.setGameMode(GameType.CREATIVE);
        if (pilot.level() != moon) pilot.teleportTo(moon, rocket.getX(), rocket.getY(), rocket.getZ(), 0, 0);
        helper.assertTrue(pilot.startRiding(rocket), "Pilot could not board");
        helper.assertTrue(rocket.launch(pilot), "Lunar launch rejected");
        for (int i = 0; i < 20; i++) rocket.tick();
        UUID rocketId = rocket.getUUID();
        System.out.println("RESTART_TEST before flight=" + rocket.flight() + " y=" + rocket.getY()
                + " level=" + rocket.level().dimension().location()
                + " playerLevel=" + pilot.level().dimension().location());
        server.getPlayerList().saveAll();
        server.getPlayerList().remove(pilot);
        channel.finishAndReleaseAll();
        System.out.println("RESTART_TEST removed=" + rocket.isRemoved() + " reason=" + rocket.getRemovalReason());
        var returning = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, returning, cookie);
        var vehicle = returning.getVehicle();
        System.out.println("RESTART_TEST after vehicle=" + vehicle + " playerLevel="
                + returning.level().dimension().location() + " rocketInLevel="
                + (moon.getEntity(rocketId) != null));
        helper.assertTrue(
                vehicle instanceof RocketEntity restored && restored.getUUID().equals(rocketId),
                "Reconnect lost the rocket");
        server.getPlayerList().remove(returning);
        channel.finishAndReleaseAll();
        helper.succeed();
    }

    private static RocketEntity lunarRocket(GameTestHelper helper, BlockPos pad) {
        var server = helper.getLevel().getServer();
        var galaxy = GalaxyData.get(server);
        Planet luna = galaxy.planets.values().stream()
                .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                .findFirst()
                .orElseThrow();
        var moon = PlanetRuntime.create(server, luna);
        moon.getChunkAt(pad);
        moon.setBlock(pad.below(), Blocks.STONE.defaultBlockState(), 2);
        RocketStructure structure = new RocketStructure();
        structure.seats = 1;
        structure.height = 2;
        structure.thrust = 1000;
        structure.destination = GalaxyData.EARTH_ID;
        structure.cells.add(new RocketStructure.Cell(
                BlockPos.ZERO,
                RocketRegistry.PARTS.get("guidance_computer").get().defaultBlockState(),
                new CompoundTag()));
        structure.cells.add(new RocketStructure.Cell(
                new BlockPos(0, 1, 0), RocketRegistry.PARTS.get("seat").get().defaultBlockState(), new CompoundTag()));
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(moon);
        rocket.initialize(structure, pad);
        moon.addFreshEntity(rocket);
        return rocket;
    }

    private static ServerPlayer join(GameTestHelper helper, CommonListenerCookie cookie) {
        var server = helper.getLevel().getServer();
        var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.CREATIVE);
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void crashedCrewedRocketWaitsForAndReboardsItsPilot(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        RocketEntity rocket = lunarRocket(helper, new BlockPos(9100, 120, 9100));
        var moon = (net.minecraft.server.level.ServerLevel) rocket.level();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "crash-test"), false);
        ServerPlayer pilot = join(helper, cookie);
        pilot.teleportTo(moon, rocket.getX(), rocket.getY(), rocket.getZ(), 0, 0);
        helper.assertTrue(pilot.startRiding(rocket), "Pilot could not board");
        helper.assertTrue(rocket.launch(pilot), "Lunar launch rejected");
        for (int i = 0; i < 10; i++) rocket.tick();
        helper.assertTrue(rocket.shouldBeSaved(), "Piloted rocket is still excluded from chunk saves");
        CompoundTag chunkCopy = new CompoundTag();
        helper.assertTrue(rocket.save(chunkCopy), "Piloted rocket refused to serialize");
        server.getPlayerList().saveAll();
        server.getPlayerList().remove(pilot);
        helper.assertTrue(rocket.isRemoved(), "Logout left the rocket loaded");
        RocketEntity restored =
                (RocketEntity) net.minecraft.world.entity.EntityType.loadEntityRecursive(chunkCopy, moon, e -> e);
        helper.assertTrue(restored != null && moon.addFreshEntity(restored), "Chunk copy failed to load");
        double heldY = restored.getY();
        for (int i = 0; i < 20; i++) restored.tick();
        helper.assertTrue(
                restored.getY() == heldY && restored.flight() == 1 && !restored.isRemoved(),
                "Crewless reloaded rocket kept flying; y " + heldY + " -> " + restored.getY());
        ServerPlayer returning = join(helper, cookie);
        helper.assertTrue(
                !(returning.getVehicle() instanceof RocketEntity other) || other == restored,
                "Login created a second rocket");
        restored.tick();
        helper.assertTrue(
                returning.getVehicle() == restored && returning.level() == moon,
                "Returning pilot was not put back in the held rocket");
        restored.tick();
        helper.assertTrue(restored.getY() > heldY, "Rocket did not resume its ascent with the pilot");
        server.getPlayerList().remove(returning);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void rolledBackCrewElsewhereLandsTheRocket(GameTestHelper helper) {
        RocketEntity rocket = lunarRocket(helper, new BlockPos(9200, 120, 9200));
        var moon = (net.minecraft.server.level.ServerLevel) rocket.level();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rollback-test"), false);
        CompoundTag tag = rocket.saveWithoutId(new CompoundTag());
        tag.putInt("flight", 1);
        net.minecraft.nbt.ListTag crew = new net.minecraft.nbt.ListTag();
        crew.add(net.minecraft.nbt.NbtUtils.createUUID(cookie.gameProfile().getId()));
        tag.put("crew", crew);
        rocket.load(tag);
        rocket.tick();
        helper.assertTrue(rocket.flight() == 1, "Rocket did not hold while its crew was offline");
        ServerPlayer member = join(helper, cookie);
        helper.assertTrue(member.level() != moon, "Test player unexpectedly joined on the Moon");
        rocket.tick();
        helper.assertTrue(
                rocket.flight() == 2 && rocket.getPassengers().isEmpty(),
                "Rocket with crew in another level did not land");
        helper.getLevel().getServer().getPlayerList().remove(member);
        rocket.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void duplicateRocketUuidIsDiscarded(GameTestHelper helper) {
        RocketEntity rocket = lunarRocket(helper, new BlockPos(9300, 120, 9300));
        CompoundTag tag = new CompoundTag();
        rocket.save(tag);
        RocketEntity copy = (RocketEntity)
                net.minecraft.world.entity.EntityType.loadEntityRecursive(tag, helper.getLevel(), e -> e);
        helper.getLevel().addFreshEntity(copy);
        copy.tick();
        helper.assertTrue(copy.isRemoved(), "Duplicate rocket UUID in another level survived");
        helper.assertTrue(
                !rocket.isRemoved() && RocketEntity.loaded(helper.getLevel().getServer(), rocket.getUUID()) == rocket,
                "Original rocket was displaced by its duplicate");
        rocket.discard();
        helper.succeed();
    }
}
