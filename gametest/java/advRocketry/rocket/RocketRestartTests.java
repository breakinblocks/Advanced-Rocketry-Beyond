package advRocketry.rocket;

import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.storage.LevelResource;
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

    private static void addSecondSeat(RocketEntity rocket) {
        rocket.structure.seats = 2;
        rocket.structure.height = 3;
        rocket.structure.cells.add(new RocketStructure.Cell(
                new BlockPos(0, 2, 0), RocketRegistry.PARTS.get("seat").get().defaultBlockState(), new CompoundTag()));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void everyRiderIsSeatedAfterReconnectInAnyOrder(GameTestHelper helper) {
        var players = helper.getLevel().getServer().getPlayerList();
        for (boolean pilotFirst : new boolean[] {true, false}) {
            RocketEntity rocket = lunarRocket(helper, new BlockPos(pilotFirst ? 9400 : 9500, 120, 9100));
            addSecondSeat(rocket);
            var moon = (ServerLevel) rocket.level();
            List<CommonListenerCookie> crew = List.of(
                    CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "crew-pilot"), false),
                    CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "crew-second"), false));
            List<ServerPlayer> riders = new ArrayList<>();
            for (var cookie : crew) {
                ServerPlayer rider = join(helper, cookie);
                rider.teleportTo(moon, rocket.getX(), rocket.getY(), rocket.getZ(), 0, 0);
                helper.assertTrue(rider.startRiding(rocket), "Rider could not board");
                riders.add(rider);
            }
            helper.assertTrue(rocket.launch(riders.getFirst()), "Lunar launch rejected");
            for (int i = 0; i < 10; i++) rocket.tick();
            for (ServerPlayer rider : riders) players.remove(rider);
            helper.assertTrue(rocket.isRemoved(), "Logout left the rocket loaded");
            ServerPlayer last = join(helper, crew.get(1));
            RocketEntity restored = last.getVehicle() instanceof RocketEntity vehicle ? vehicle : null;
            helper.assertTrue(
                    restored != null && restored.getUUID().equals(rocket.getUUID()), "Last rider lost the rocket");
            if (!pilotFirst) for (int i = 0; i < 5; i++) restored.tick();
            ServerPlayer first = join(helper, crew.get(0));
            restored.tick();
            helper.assertTrue(
                    restored.getPassengers().size() == 2
                            && first.getVehicle() == restored
                            && last.getVehicle() == restored,
                    "Rider was not seated again: " + restored.getPassengers());
            players.remove(first);
            double height = restored.getY();
            restored.tick();
            helper.assertTrue(restored.getY() > height, "Rocket stopped while one rider was offline");
            first = join(helper, crew.get(0));
            restored.tick();
            helper.assertTrue(first.getVehicle() == restored, "Rider was not seated after a single reconnect");
            players.remove(first);
            players.remove(last);
            restored.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void uncrewedArrivalIsOnDiskBeforeItsDeparture(GameTestHelper helper) throws IOException {
        var server = helper.getLevel().getServer();
        RocketEntity rocket = lunarRocket(helper, new BlockPos(9600, 120, 9100));
        rocket.structure.seats = 0;
        helper.assertTrue(rocket.launchFromMonitor(), "Uncrewed launch rejected");
        rocket.setPos(rocket.getX(), rocket.transferHeight, rocket.getZ());
        rocket.tick();
        RocketEntity arrived = RocketEntity.loaded(server, rocket.getUUID());
        helper.assertTrue(arrived != null && arrived.level() == server.overworld(), "Rocket did not reach Earth");
        TransferSaves.flush(server);
        helper.assertTrue(
                !arrived.isRemoved() && RocketEntity.loaded(server, rocket.getUUID()) == arrived,
                "Saving the arrival unloaded the rocket");
        ChunkPos chunk = arrived.chunkPosition();
        Path folder = server.getWorldPath(LevelResource.ROOT).resolve("entities");
        Path region = folder.resolve("r." + chunk.getRegionX() + "." + chunk.getRegionZ() + ".mca");
        try (RegionFile file = new RegionFile(
                        new RegionStorageInfo("transfer-test", Level.OVERWORLD, "entities"), region, folder, false);
                var input = file.getChunkDataInputStream(chunk)) {
            helper.assertTrue(input != null, "Arrival chunk was not written");
            helper.assertTrue(
                    NbtIo.read(input).getList("Entities", Tag.TAG_COMPOUND).stream()
                            .anyMatch(entity ->
                                    ((CompoundTag) entity).getUUID("UUID").equals(arrived.getUUID())),
                    "Arrived rocket is not on disk");
        }
        arrived.discard();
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
