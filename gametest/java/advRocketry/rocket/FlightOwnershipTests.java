package advRocketry.rocket;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class FlightOwnershipTests {
    private static ModConfigSpec.BooleanValue setting(String name) throws ReflectiveOperationException {
        Field field = AdvancedRocketryConfig.class.getDeclaredField(name);
        field.setAccessible(true);
        return (ModConfigSpec.BooleanValue) field.get(null);
    }

    private static ServerPlayer player(MinecraftServer server, String name) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static final class Flight implements AutoCloseable {
        final MinecraftServer server;
        final ServerLevel earth;
        final ServerLevel space;
        final List<ServerPlayer> crew = new ArrayList<>();
        final UUID ship;
        final boolean oldSeamless = setting("SEAMLESS_CREWED_LAUNCHES").get();
        final boolean oldFree = setting("EXPERIMENTAL_SPACE_FLIGHT").get();

        Flight(GameTestHelper helper, int site) throws ReflectiveOperationException {
            server = helper.getLevel().getServer();
            earth = server.overworld();
            space = PlanetRuntime.create(server, GalaxyData.get(server).planets.get(GalaxyData.SPACE_ID));
            setting("SEAMLESS_CREWED_LAUNCHES").set(true);
            setting("EXPERIMENTAL_SPACE_FLIGHT").set(true);
            RocketStructure structure = new RocketStructure();
            structure.seats = 2;
            structure.width = 2;
            structure.depth = 1;
            structure.height = 2;
            structure.thrust = 1000;
            structure.capacity = 1000;
            structure.cells.add(new RocketStructure.Cell(
                    BlockPos.ZERO,
                    RocketRegistry.PARTS.get("guidance_computer").get().defaultBlockState(),
                    new CompoundTag()));
            for (int seat = 0; seat < 2; seat++)
                structure.cells.add(new RocketStructure.Cell(
                        new BlockPos(seat, 1, 0),
                        RocketRegistry.PARTS.get("seat").get().defaultBlockState(),
                        new CompoundTag()));
            BlockPos start = new BlockPos(30000 + site * 512, 600, 30000);
            earth.getChunkAt(start);
            RocketEntity rocket = RocketRegistry.ROCKET.get().create(earth);
            rocket.initialize(structure, start);
            rocket.propellant = 700;
            rocket.missionCargo.add(new ItemStack(Items.EMERALD, 5));
            rocket.freeLaunch = true;
            rocket.launchX = rocket.getX();
            rocket.launchZ = rocket.getZ();
            rocket.sync(RocketEntity.FLIGHT, 1);
            ship = rocket.getUUID();
            if (!earth.addFreshEntity(rocket)) throw new IllegalStateException("not added");
            for (int rider = 0; rider < 2; rider++) {
                ServerPlayer player = player(server, "owner-" + site + "-" + rider);
                player.teleportTo(earth, rocket.getX(), rocket.getY(), rocket.getZ(), 0, 0);
                if (!player.startRiding(rocket)) throw new IllegalStateException("could not board");
                crew.add(player);
            }
        }

        FlightOwnership index() {
            return FlightOwnership.of(server);
        }

        RocketEntity rocket() {
            return RocketEntity.loaded(server, ship);
        }

        long copies() {
            return RocketEntity.loaded(server)
                    .filter(rocket -> rocket.getUUID().equals(ship))
                    .count();
        }

        void save() {
            TransferSaves.flush(server);
            FlightOwnership.settle(server);
        }

        FlightRecord disk() throws IOException {
            var reading = index().journal.read(ship);
            if (reading.entry() == null) throw new IOException(reading.problem());
            return FlightRecord.load(ship, reading.entry().data());
        }

        String check(ServerLevel level, int flight) {
            RocketEntity rocket = rocket();
            if (copies() != 1 || rocket == null) return "there are " + copies() + " ships";
            if (rocket.level() != level || rocket.flight() != flight)
                return "the ship is in " + rocket.level().dimension() + " with flight " + rocket.flight();
            if (!rocket.getPassengers().equals(crew)) return "seated crew is " + rocket.getPassengers();
            return rocket.propellant == 700
                            && rocket.missionCargo.size() == 1
                            && rocket.missionCargo.getFirst().getCount() == 5
                    ? null
                    : "fuel or cargo changed";
        }

        @Override
        public void close() throws ReflectiveOperationException {
            FlightOwnership.observer = step -> {};
            for (ServerPlayer player : crew) {
                player.stopRiding();
                server.getPlayerList().remove(player);
            }
            RocketEntity rocket = rocket();
            if (rocket != null) rocket.discard();
            setting("SEAMLESS_CREWED_LAUNCHES").set(oldSeamless);
            setting("EXPERIMENTAL_SPACE_FLIGHT").set(oldFree);
        }
    }

    private static void expect(GameTestHelper helper, String problem, String when) {
        helper.assertTrue(problem == null, when + ": " + problem);
    }

    @GameTest(template = "empty")
    public static void journalKeepsTwoVerifiedGenerations(GameTestHelper helper) throws IOException {
        Path folder = Files.createTempDirectory("flight-journal");
        FlightJournal journal = new FlightJournal(folder.resolve("records"));
        UUID ship = UUID.randomUUID();
        helper.assertTrue(journal.readAll().isEmpty(), "An absent folder had records");
        for (int generation = 1; generation <= 4; generation++) {
            CompoundTag data = new CompoundTag();
            data.putInt("value", generation * 11);
            journal.write(ship, new FlightJournal.Entry(generation, data));
            var read = journal.readAll().get(ship);
            helper.assertTrue(
                    read.entry() != null
                            && read.entry().generation() == generation
                            && read.entry().data().getInt("value") == generation * 11,
                    "Generation " + generation + " was not read back");
        }
        Path newest = journal.slot(ship, 4), previous = journal.slot(ship, 3);
        byte[] good = Files.readAllBytes(newest);
        helper.assertTrue(!newest.equals(previous) && Files.exists(previous), "The previous generation was not kept");
        Files.write(newest.resolveSibling(ship + ".tmp"), new byte[] {1, 2});
        helper.assertTrue(
                journal.readAll().get(ship).entry().generation() == 4
                        && !Files.exists(newest.resolveSibling(ship + ".tmp")),
                "An interrupted write changed the result");
        for (int position = 0; position < good.length; position++) {
            byte[] damaged = good.clone();
            damaged[position] ^= 0x10;
            Files.write(newest, damaged);
            helper.assertTrue(journal.read(ship).entry() == null, "Damage at byte " + position + " was accepted");
        }
        Files.write(newest, Arrays.copyOf(good, good.length - 1));
        helper.assertTrue(journal.read(ship).entry() == null, "A shortened record was accepted");
        Files.delete(newest);
        helper.assertTrue(journal.read(ship).entry() == null, "A missing generation was guessed");
        Path blocked = folder.resolve("blocked");
        Files.write(blocked, new byte[1]);
        try {
            new FlightJournal(blocked).write(ship, new FlightJournal.Entry(1, new CompoundTag()));
            helper.fail("A write without a folder succeeded");
        } catch (IOException expected) {
            helper.assertTrue(
                    !(expected instanceof FlightJournal.UnconfirmedException),
                    "Nothing was published, but it was reported");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void protectedTransferSettlesOnOneSavedOwner(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 0)) {
            RocketEntity departing = flight.rocket();
            ChunkPos departure = departing.chunkPosition();
            CompoundTag old = FlightOwnership.snapshot(departing);
            departing.enterSpaceFlight(flight.earth);
            expect(helper, flight.check(flight.space, 3), "After the transfer");
            RocketEntity arrived = flight.rocket();
            helper.assertTrue(
                    flight.disk().state() == FlightRecord.State.COMMITTED && FlightOwnership.holds(arrived),
                    "The ship was released before it was saved");
            Object frozen = arrived.saveWithoutId(new CompoundTag());
            arrived.tick();
            helper.assertTrue(frozen.equals(arrived.saveWithoutId(new CompoundTag())), "A held ship kept moving");
            flight.save();
            FlightRecord settled = flight.disk();
            helper.assertTrue(
                    settled.state() == FlightRecord.State.STABLE
                            && settled.snapshot() == null
                            && settled.berth().equals(arrived.blockPosition())
                            && settled.crew()
                                    .equals(flight.crew.stream()
                                            .map(ServerPlayer::getUUID)
                                            .toList())
                            && settled.epoch() == arrived.seamless.epoch()
                            && !FlightOwnership.holds(arrived),
                    "The transfer did not settle: " + settled.state());
            helper.assertTrue(
                    TransferSaves.savedEpoch(flight.space, arrived.chunkPosition(), flight.ship) == settled.epoch()
                            && TransferSaves.savedEpoch(flight.earth, departure, flight.ship) == -1,
                    "The disk does not hold exactly the arrived ship");
            RocketEntity stale = RocketRegistry.ROCKET.get().create(flight.earth);
            stale.load(old);
            helper.assertTrue(!flight.earth.addFreshEntity(stale), "An old copy was accepted");
            Path ignored = flight.index()
                    .journal
                    .slot(flight.ship, 0)
                    .resolveSibling("ignored")
                    .resolve(flight.ship + "-" + flight.earth.getGameTime() + ".nbt");
            helper.assertTrue(
                    NbtIo.readCompressed(ignored, NbtAccounter.unlimitedHeap()).equals(old),
                    "An old copy from another version was not kept");
            RocketEntity newer = RocketRegistry.ROCKET.get().create(flight.earth);
            newer.load(old);
            newer.seamless = newer.seamless.owned(settled.epoch() + 5);
            flight.earth.addFreshEntity(newer);
            helper.assertTrue(newer.suspended(), "A copy with an unknown owner number was usable");
            newer.supersede();
            expect(helper, flight.check(flight.space, 3), "After loading other copies");
            for (int leaving : new int[] {0, 1, 0}) {
                ServerPlayer rider = flight.crew.get(leaving);
                rider.stopRiding();
                rider.startRiding(arrived, true);
                expect(helper, flight.check(flight.space, 3), "Rider " + leaving + " returned");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void failedStepsLeaveOneCrewedShip(GameTestHelper helper) throws Exception {
        int site = 1;
        for (FlightOwnership.Step failing :
                List.of(FlightOwnership.Step.PREPARED, FlightOwnership.Step.MOVED, FlightOwnership.Step.COMMITTED))
            try (Flight flight = new Flight(helper, site++)) {
                FlightOwnership.observer = step -> {
                    if (step == failing) throw new IllegalStateException("injected at " + step);
                };
                flight.rocket().enterSpaceFlight(flight.earth);
                FlightOwnership.observer = step -> {};
                expect(helper, flight.check(flight.earth, 2), "Failure at " + failing);
                flight.save();
                helper.assertTrue(
                        flight.disk().state() == FlightRecord.State.STABLE
                                && flight.disk().epoch()
                                        == flight.rocket().seamless.epoch()
                                && !FlightOwnership.holds(flight.rocket()),
                        "Failure at " + failing + " did not settle");
                expect(helper, flight.check(flight.earth, 2), "Saved after failure at " + failing);
            }
        try (Flight flight = new Flight(helper, site)) {
            flight.rocket().enterSpaceFlight(flight.earth);
            FlightOwnership.observer = step -> {
                if (step == FlightOwnership.Step.SAVED) throw new IllegalStateException("injected");
            };
            flight.save();
            helper.assertTrue(
                    FlightOwnership.holds(flight.rocket()) && flight.disk().state() == FlightRecord.State.COMMITTED,
                    "An unconfirmed save released the ship");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void interruptedTransferRestoresOneShip(GameTestHelper helper) throws Exception {
        int site = 6;
        for (boolean committed : new boolean[] {false, true})
            try (Flight flight = new Flight(helper, site++)) {
                RocketEntity source = flight.rocket();
                FlightOwnership.Move move = FlightOwnership.begin(source, flight.earth);
                helper.assertTrue(move != null, "The transfer did not start");
                if (committed) {
                    move.commit(null, null);
                    flight.save();
                    source.enterSpaceFlight(flight.earth);
                }
                RocketEntity lost = flight.rocket();
                CompoundTag old = FlightOwnership.snapshot(lost);
                FlightOwnership restarted = new FlightOwnership(flight.server);
                helper.assertTrue(
                        restarted.record(flight.ship).state()
                                == (committed ? FlightRecord.State.COMMITTED : FlightRecord.State.PREPARED),
                        "Unexpected saved step");
                lost.ejectPassengers();
                lost.supersede();
                FlightOwnership.replace(restarted);
                ServerLevel expected = committed ? flight.space : flight.earth;
                RocketEntity stale = RocketRegistry.ROCKET.get().create(expected);
                stale.load(old);
                helper.assertTrue(!expected.addFreshEntity(stale), "An unsettled copy was accepted at startup");
                restarted.recover();
                RocketEntity restored = flight.rocket();
                helper.assertTrue(
                        flight.copies() == 1
                                && restored.level() == expected
                                && restored.propellant == 700
                                && restored.missionCargo.size() == 1
                                && restored.awaitingCrew.size() == 2,
                        "The ship was not restored once with its cargo and crew list");
                flight.save();
                helper.assertTrue(
                        flight.disk().state() == FlightRecord.State.STABLE
                                && flight.disk().epoch() == restored.seamless.epoch(),
                        "The restored ship did not settle");
            }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void arrivalOnLunaIsProtected(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 9)) {
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            Planet luna = GalaxyData.get(flight.server).planets.values().stream()
                    .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                    .findFirst()
                    .orElseThrow();
            ServerLevel moon = PlanetRuntime.create(flight.server, luna);
            for (boolean fails : new boolean[] {true, false}) {
                if (fails)
                    FlightOwnership.observer = step -> {
                        if (step == FlightOwnership.Step.MOVED) throw new IllegalStateException("injected");
                    };
                flight.rocket().structure.destination = luna.id;
                flight.rocket().transfer(flight.space);
                FlightOwnership.observer = step -> {};
                expect(
                        helper,
                        flight.check(fails ? flight.space : moon, fails ? 3 : 2),
                        fails ? "Refused arrival" : "Arrival");
                helper.assertTrue(
                        flight.rocket().structure.destination == (fails ? luna.id : GalaxyData.SPACE_ID)
                                && (flight.rocket().navigation != null) == fails,
                        "Route data is wrong after the arrival");
                flight.save();
                helper.assertTrue(flight.disk().state() == FlightRecord.State.STABLE, "The arrival did not settle");
            }
        }
        helper.succeed();
    }
}
