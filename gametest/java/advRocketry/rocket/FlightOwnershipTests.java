package advRocketry.rocket;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.ModComponents;
import advRocketry.orbit.LandingPadBlockEntity;
import advRocketry.orbit.LinkTarget;
import advRocketry.orbit.LinkerItem;
import advRocketry.orbit.OrbitalInventory;
import advRocketry.orbit.OrbitalRegistry;
import advRocketry.orbit.PlanetIdChipItem;
import advRocketry.orbit.Satellite;
import advRocketry.orbit.SatelliteLink;
import advRocketry.orbit.Station;
import advRocketry.orbit.StationLink;
import advRocketry.processing.ProcessingRegistry;
import advRocketry.space.GalaxyData;
import advRocketry.space.Planet;
import advRocketry.space.PlanetRuntime;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.joml.Quaterniond;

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
        public void close() throws ReflectiveOperationException, IOException {
            FlightOwnership.observer = step -> {};
            for (ServerPlayer player : crew) {
                player.stopRiding();
                server.getPlayerList().remove(player);
            }
            RocketEntity rocket = rocket();
            if (rocket != null) rocket.discard();
            for (int slot = 0; slot < 2; slot++)
                Files.deleteIfExists(index().journal.slot(ship, slot));
            FlightOwnership.replace(new FlightOwnership(server));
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
            helper.assertTrue(flight.rocket().navigation.orbital, "A protected flight did not get orbital motion");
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

    private static Planet luna(MinecraftServer server) {
        return GalaxyData.get(server).planets.values().stream()
                .filter(planet -> GalaxyData.LUNA.equals(planet.location))
                .findFirst()
                .orElseThrow();
    }

    private static ModConfigSpec.IntValue flightLimit() throws ReflectiveOperationException {
        Field field = AdvancedRocketryConfig.class.getDeclaredField("MAX_SEAMLESS_FLIGHTS");
        field.setAccessible(true);
        return (ModConfigSpec.IntValue) field.get(null);
    }

    private static void unload(RocketEntity ship) {
        ship.ejectPassengers();
        ship.supersede();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void shipsFromOnePadGetSeparateSpaceSlots(GameTestHelper helper) throws Exception {
        for (int index = 0; index < 64; index++)
            for (int other = 0; other < index; other++)
                helper.assertTrue(
                        !FlightSlots.position(index).equals(FlightSlots.position(other)),
                        "Slots " + index + " and " + other + " are the same");
        for (int index = 0; index < 300; index++)
            helper.assertTrue(
                    FlightSlots.contains(FlightSlots.position(index))
                            && !FlightSlots.contains(FlightSlots.position(index).east(3)),
                    "Slot " + index + " is not counted correctly");
        int limit = flightLimit().get();
        try (Flight first = new Flight(helper, 20);
                Flight second = new Flight(helper, 20);
                Flight third = new Flight(helper, 20)) {
            first.rocket().enterSpaceFlight(first.earth);
            BlockPos slot = first.rocket().blockPosition();
            helper.assertTrue(
                    slot.getX() < 0
                            && slot.getZ() < 0
                            && first.rocket().launchX == second.rocket().getX(),
                    "The ship did not move to a slot or lost its launch site");
            first.save();
            RocketEntity parked = first.rocket();
            CompoundTag kept = FlightOwnership.snapshot(parked);
            unload(parked);
            FlightOwnership.replace(new FlightOwnership(first.server));
            second.rocket().enterSpaceFlight(second.earth);
            expect(helper, second.check(second.space, 3), "Second ship");
            BlockPos next = second.rocket().blockPosition();
            helper.assertTrue(
                    Math.max(Math.abs(next.getX() - slot.getX()), Math.abs(next.getZ() - slot.getZ()))
                            >= FlightSlots.SPACING,
                    "The slot of an unloaded ship was given away: " + slot + " and " + next);
            second.save();
            flightLimit().set(FlightSlots.used(third.space, third.ship));
            third.rocket().enterSpaceFlight(third.earth);
            expect(helper, third.check(third.earth, 2), "Launch over the limit");
            helper.assertTrue(third.index().record(third.ship) == null, "A refused launch wrote a flight record");
            second.rocket().discard();
            third.rocket().freeLaunch = true;
            third.rocket().enterSpaceFlight(third.earth);
            expect(helper, third.check(third.space, 3), "Launch after a slot was freed");
            helper.assertTrue(third.rocket().blockPosition().equals(next), "The freed slot was not used again");
            RocketEntity returned = RocketRegistry.ROCKET.get().create(first.space);
            returned.load(kept);
            helper.assertTrue(first.space.addFreshEntity(returned), "The parked ship could not come back");
        } finally {
            flightLimit().set(limit);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void shipsReturningToOnePadLandBesideEachOther(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 21);
                Flight second = new Flight(helper, 21)) {
            Planet luna = luna(first.server);
            ServerLevel moon = PlanetRuntime.create(first.server, luna);
            for (Flight flight : List.of(first, second)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                flight.rocket().structure.destination = luna.id;
                flight.rocket().transfer(flight.space);
                expect(helper, flight.check(moon, 2), "Arrival");
                flight.save();
            }
            RocketEntity one = first.rocket(), two = second.rocket();
            helper.assertTrue(
                    one.getX() == one.launchX
                            && one.getZ() == one.launchZ
                            && !one.getBoundingBox()
                                    .setMinY(0)
                                    .setMaxY(1)
                                    .intersects(two.getBoundingBox().setMinY(0).setMaxY(1))
                            && two.distanceToSqr(one.getX(), two.getY(), one.getZ()) < 256,
                    "Ships arrived at " + one.position() + " and " + two.position());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fullStationServesWaitingShipsInOrder(GameTestHelper helper) throws Exception {
        BlockPos pad = new BlockPos(15000000, 130, 15000000);
        try (Flight first = new Flight(helper, 22);
                Flight second = new Flight(helper, 23)) {
            GalaxyData galaxy = GalaxyData.get(first.server);
            first.space.getChunkAt(pad);
            first.space.setBlock(pad, OrbitalRegistry.LANDING_PAD.get().defaultBlockState(), 3);
            Station station = new Station();
            station.deployed = true;
            station.orbitPlanet = GalaxyData.EARTH_ID;
            station.x = pad.getX();
            station.y = pad.getY();
            station.z = pad.getZ();
            station.landingPads.put(pad.asLong(), "Only");
            long id = galaxy.newStation(station);
            RocketEntity parked = RocketRegistry.ROCKET.get().create(first.space);
            RocketStructure hull = new RocketStructure();
            hull.width = hull.depth = hull.height = 3;
            parked.initialize(hull, pad.above());
            first.space.addFreshEntity(parked);
            for (Flight flight : List.of(first, second)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                flight.rocket().structure.destination = GalaxyData.SPACE_ID;
                flight.rocket().structure.stationId = id;
            }
            LandingSites landings = first.index().landings;
            int now = first.server.getTickCount();
            helper.assertTrue(
                    landings.choose(first.rocket(), first.space, station, 0, 0, now) == null
                            && landings.choose(second.rocket(), first.space, station, 0, 0, now + 1) == null
                            && landings.waiting(first.rocket(), now + 2)
                            && landings.holds(second.rocket(), now + 2),
                    "Ships did not wait for the occupied pad");
            first.rocket().transfer(first.space);
            expect(helper, first.check(first.space, 3), "Waiting ship");
            parked.discard();
            helper.assertTrue(
                    landings.choose(second.rocket(), first.space, station, 0, 0, now + 30) == null,
                    "The later ship took the pad");
            LandingSites.Site site = landings.choose(first.rocket(), first.space, station, 0, 0, now + 31);
            helper.assertTrue(site != null && pad.equals(site.pad()), "The first ship did not get the pad");
            FlightOwnership.observer = step -> {
                if (step == FlightOwnership.Step.MOVED) throw new IllegalStateException("injected");
            };
            first.rocket().transfer(first.space);
            FlightOwnership.observer = step -> {};
            expect(helper, first.check(first.space, 3), "Refused docking");
            first.save();
            first.rocket().transfer(first.space);
            expect(helper, first.check(first.space, 2), "Docking");
            helper.assertTrue(
                    first.rocket().getX() == pad.getX() + .5
                            && landings.choose(second.rocket(), first.space, station, 0, 0, now + 60) == null
                            && landings.choose(second.rocket(), first.space, station, 0, 0, now + 200) == null,
                    "A descending ship did not keep its pad");
            first.save();
            CompoundTag kept = FlightOwnership.snapshot(first.rocket());
            helper.assertTrue(
                    kept.getInt("flight") == 2 && first.disk().state() == FlightRecord.State.STABLE,
                    "Docking did not settle");
            galaxy.stations.remove(id);
            galaxy.setDirty();
            first.space.removeBlock(pad, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void shipsLeaveStations(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 27)) {
            GalaxyData galaxy = GalaxyData.get(flight.server);
            flight.rocket().enterSpaceFlight(flight.earth);
            expect(helper, flight.check(flight.space, 3), "Leaving Earth");
            flight.save();
            RocketEntity docked = flight.rocket();
            BlockPos dock = docked.blockPosition();
            Station station = new Station();
            station.deployed = true;
            station.orbitPlanet = GalaxyData.EARTH_ID;
            station.x = dock.getX();
            station.y = 130;
            station.z = dock.getZ();
            long id = galaxy.newStation(station);
            try {
                docked.navigation = null;
                docked.sync(RocketEntity.NAVIGATION, new CompoundTag());
                docked.sync(RocketEntity.FLIGHT, 1);
                docked.freeLaunch = true;
                docked.enterSpaceFlight(flight.space);
                expect(helper, flight.check(flight.space, 3), "Leaving the station");
                RocketEntity left = flight.rocket();
                helper.assertTrue(
                        left.isAddedToLevel()
                                && FlightSlots.contains(left.blockPosition())
                                && !left.blockPosition().equals(dock)
                                && left.navigation != null
                                && left.navigation.reference() == GalaxyData.EARTH_ID,
                        "The ship did not start its flight around Earth");
                long now = flight.earth.getGameTime();
                Planet earth = galaxy.planets.get(GalaxyData.EARTH_ID);
                List<Long> stations = SpaceNavigation.stations(galaxy, earth.id).stream()
                        .map(Map.Entry::getKey)
                        .toList();
                double gap = SpaceNavigation.stationPosition(
                                earth,
                                OrbitalMotion.local(earth, earth, galaxy, now),
                                stations.indexOf(id),
                                stations.size())
                        .distanceTo(left.navigation.position);
                helper.assertTrue(
                        gap > 100 && gap < 300, "The ship started " + gap + " away from the station it had left");
                helper.assertTrue(
                        OrbitalMotion.tick(left.navigation, galaxy, now, OrbitalMotion.Input.NONE, true) == null,
                        "The ship docked again as soon as it had left");
            } finally {
                galaxy.stations.remove(id);
                galaxy.setDirty();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oldCopiesLoadedFirstDoNotReplaceTheShip(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 25)) {
            CompoundTag old = FlightOwnership.snapshot(flight.rocket());
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            CompoundTag saved = FlightOwnership.snapshot(flight.rocket());
            unload(flight.rocket());
            RocketEntity stale = RocketRegistry.ROCKET.get().create(flight.earth);
            stale.load(old);
            flight.earth.entityManager.addLegacyChunkEntities(Stream.of(stale));
            helper.assertTrue(flight.copies() == 0, "An ignored old copy was still treated as the ship");
            RocketEntity ship = RocketRegistry.ROCKET.get().create(flight.space);
            ship.load(saved);
            flight.space.entityManager.addLegacyChunkEntities(Stream.of(ship));
            ship.tick();
            helper.assertTrue(
                    flight.copies() == 1 && flight.rocket() == ship && !ship.isRemoved() && ship.shouldBeSaved(),
                    "The old copy replaced the ship");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void repairAcceptsRestoresAndReleasesShips(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 24)) {
            helper.assertTrue(
                    FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.NONE
                            && FlightRepair.apply(flight.server, flight.ship) == null,
                    "A healthy rocket was offered a repair");
            flight.rocket().enterSpaceFlight(flight.earth);
            FlightOwnership restarted = new FlightOwnership(flight.server);
            unload(flight.rocket());
            FlightOwnership.replace(restarted);
            helper.assertTrue(
                    FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.RESTORE,
                    "An unfinished transfer was not offered a restore");
            FlightRepair.apply(flight.server, flight.ship);
            helper.assertTrue(
                    flight.copies() == 1
                            && FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.NONE,
                    "The restore did not leave one ship waiting for its save");
            flight.save();
            helper.assertTrue(flight.disk().state() == FlightRecord.State.STABLE, "The restored ship did not settle");

            CompoundTag kept = FlightOwnership.snapshot(flight.rocket());
            unload(flight.rocket());
            Path newest = flight.index().journal.slot(flight.ship, 0);
            Files.write(newest, new byte[] {1, 2, 3});
            FlightOwnership.replace(new FlightOwnership(flight.server));
            helper.assertTrue(
                    FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.NONE,
                    "A damaged record without a rocket was offered a repair");
            RocketEntity found = RocketRegistry.ROCKET.get().create(flight.space);
            found.load(kept);
            helper.assertTrue(flight.space.addFreshEntity(found) && found.suspended(), "The rocket was not suspended");
            helper.assertTrue(
                    FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.ACCEPT
                            && found.suspended(),
                    "The preview changed the rocket or offered the wrong repair");
            long before = found.seamless.epoch();
            FlightRepair.apply(flight.server, flight.ship);
            flight.save();
            helper.assertTrue(
                    !found.suspended()
                            && found.propellant == 700
                            && flight.disk().state() == FlightRecord.State.STABLE
                            && flight.disk().epoch() == before + 1
                            && new FlightOwnership(flight.server).problem(flight.ship) == null
                            && TransferSaves.savedEpoch(flight.space, found.chunkPosition(), flight.ship) == before + 1,
                    "The accepted rocket was not saved as the only copy");

            kept = FlightOwnership.snapshot(found);
            unload(found);
            flight.space.entityManager.storeChunkSections(new ChunkPos(found.blockPosition()).toLong(), entity -> {});
            UUID other = UUID.randomUUID();
            int shipsBefore = flight.index().shipsIn(flight.space, other).size();
            helper.assertTrue(
                    FlightRepair.plan(flight.server, flight.ship).action() == FlightRepair.Action.RELEASE,
                    "The kept place was not offered for release");
            FlightRepair.apply(flight.server, flight.ship);
            FlightOwnership.replace(new FlightOwnership(flight.server));
            int left = flight.index().shipsIn(flight.space, other).size();
            FlightRepair.Plan after = FlightRepair.plan(flight.server, flight.ship);
            helper.assertTrue(
                    left == shipsBefore - 1
                            && flight.index().record(flight.ship).vacant()
                            && !flight.index().occupiesSlot(flight.index().record(flight.ship))
                            && after.action() == FlightRepair.Action.NONE,
                    "The place was not freed for good: " + shipsBefore + " ships then " + left + ", " + after);
            RocketEntity back = RocketRegistry.ROCKET.get().create(flight.space);
            back.load(kept);
            helper.assertTrue(
                    flight.space.addFreshEntity(back) && !back.suspended(),
                    "Freeing the place made the rocket unusable");
        }
        helper.succeed();
    }

    private static OrbitalFlightControl control(RocketEntity rocket, int sequence, int pitch, boolean toggle) {
        return new OrbitalFlightControl(
                rocket.getId(), sequence, new OrbitalMotion.Input(0, 0, 0, pitch, 0, 0), toggle, false, false);
    }

    @GameTest(template = "empty", batch = "flightControls")
    public static void orbitalControlsAreChecked(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 77)) {
            flight.rocket().setYRot(90);
            flight.rocket().enterSpaceFlight(flight.earth);
            RocketEntity rocket = flight.rocket();
            ServerPlayer pilot = flight.crew.getFirst();
            Vec3 outward = OrbitalMotion.outward(
                            rocket.navigation, GalaxyData.get(flight.earth.getServer()), rocket.navigation.tick)
                    .normalize();
            Quaterniond ground = OrbitalMotion.upright(outward).conjugate();
            helper.assertTrue(
                    OrbitalMotion.rotate(rocket.navigation.attitude, new Vec3(0, 1, 0))
                                    .dot(outward)
                            > .999,
                    "The planet is not below the ship");
            helper.assertTrue(
                    OrbitalMotion.rotate(ground.mul(rocket.navigation.attitude), new Vec3(0, 0, 1)).x < -.999,
                    "The launch heading was lost");
            rocket.orbitalControls(flight.crew.get(1), control(rocket, 5, 1, false));
            rocket.orbitalControls(pilot, control(flight.rocket(), 5, 2, false));
            rocket.orbitalControls(
                    pilot,
                    new OrbitalFlightControl(
                            rocket.getId() + 1, 5, new OrbitalMotion.Input(0, 0, 0, 1, 0, 0), false, false, false));
            rocket.spaceControls(pilot, 1, 1, 1, true);
            helper.assertTrue(
                    rocket.orbitalInput.equals(OrbitalMotion.Input.NONE) && rocket.navigation.rcs,
                    "A wrong pilot, value, ship or packet was accepted");
            rocket.orbitalControls(pilot, control(rocket, 5, 1, true));
            rocket.orbitalControls(pilot, control(rocket, 5, -1, true));
            rocket.orbitalControls(pilot, control(rocket, 4, -1, true));
            helper.assertTrue(
                    rocket.orbitalInput.pitch() == 1 && !rocket.navigation.rcs, "A repeated or old packet was used");
            rocket.navigation.rcs = true;
            for (int extra = 0; extra < 100; extra++)
                rocket.orbitalControls(pilot, control(rocket, 6 + extra, 0, true));
            helper.assertTrue(rocket.orbitalInput.pitch() == 0, "Newer packets were refused");
            rocket.tickCount++;
            rocket.orbitalControls(pilot, control(rocket, 200, -1, false));
            helper.assertTrue(rocket.orbitalInput.pitch() == -1, "The packet limit did not reset");

            var orbit = new OrbitalFlightControl(rocket.getId(), 201, OrbitalMotion.Input.NONE, false, false, true);
            rocket.navigation.rcs = false;
            rocket.orbitalControls(pilot, orbit);
            helper.assertTrue(rocket.navigation.circling && rocket.navigation.rcs, "The orbit key did nothing");
            orbit = new OrbitalFlightControl(rocket.getId(), 202, OrbitalMotion.Input.NONE, false, false, true);
            rocket.orbitalControls(pilot, orbit);
            helper.assertTrue(!rocket.navigation.circling, "The orbit key did not cancel");

            rocket.navigation.attitude = new Quaterniond().rotateXYZ(.6, 1.1, 2.2);
            rocket.setBoundingBox(rocket.makeBoundingBox());
            for (Entity rider : rocket.getPassengers()) {
                rocket.positionRider(rider);
                Vec3 up = OrbitalMotion.rotate(rocket.navigation.attitude, new Vec3(0, rider.getEyeHeight(), 0));
                helper.assertTrue(
                        rocket.getBoundingBox()
                                .inflate(1e-6)
                                .contains(rider.getEyePosition().subtract(up)),
                        "A seat is outside the turned ship");
            }
        }
        helper.succeed();
    }

    private static double fuel(RocketEntity rocket) {
        return RocketFuelRegistry.availablePoints(
                rocket.propellant, rocket.primaryFuelCarry, rocket.structure.fuel, rocket.primaryFluid);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void onlyTheAscentUsesFuel(GameTestHelper helper) throws Exception {
        helper.assertTrue(AdvancedRocketryConfig.rocketsRequireFuel(), "This test needs fuel use turned on");
        try (Flight flight = new Flight(helper, 91)) {
            RocketEntity rocket = flight.rocket();
            rocket.structure.consumption = 3;
            rocket.transferHeight = Integer.MAX_VALUE;
            double start = fuel(rocket);
            for (int tick = 0; tick < 40; tick++) LegacyFlight.tick(rocket, flight.earth);
            rocket.transferHeight = 0;
            LegacyFlight.tick(rocket, flight.earth);
            rocket = flight.rocket();
            helper.assertTrue(rocket.flight() == 3, "The ship did not reach space");
            double left = fuel(rocket);
            helper.assertTrue(
                    Math.abs(start - left - 41 * 3) < 1e-6, "41 ticks of ascent used " + (start - left) + " points");
            flight.save();
            rocket.navigation.position = new Vec3(0, 3000, 0);
            OrbitalMotion.Input[] keys = {
                new OrbitalMotion.Input(1, 1, 1, 1, 1, 1),
                new OrbitalMotion.Input(0, 0, 0, 0, 0, 0, true),
                OrbitalMotion.Input.NONE
            };
            for (int tick = 0; tick < 300; tick++) {
                if (tick == 200) rocket.navigation.circling = true;
                rocket.orbitalInput = keys[tick / 100];
                rocket.inputAge = 0;
                LegacyFlight.tick(rocket, flight.space);
                helper.assertTrue(
                        rocket.flight() == 3 && fuel(rocket) == left, "Space flight used fuel in tick " + tick);
            }
            helper.assertTrue(!rocket.navigation.rcs, "The ship is not in orbit");
            RocketEntity loaded = RocketRegistry.ROCKET.get().create(flight.space);
            loaded.load(FlightOwnership.snapshot(rocket));
            helper.assertTrue(
                    fuel(loaded) == left && loaded.propellant == rocket.propellant, "A restart changed the fuel");
            ServerLevel moon = PlanetRuntime.create(flight.server, luna(flight.server));
            rocket.structure.destination = luna(flight.server).id;
            rocket.transfer(flight.space);
            flight.save();
            rocket = flight.rocket();
            helper.assertTrue(rocket.level() == moon && rocket.flight() == 2, "The ship did not arrive");
            for (int tick = 0; tick < 3000 && rocket.flight() == 2; tick++) LegacyFlight.tick(rocket, moon);
            helper.assertTrue(rocket.flight() == 0, "The ship did not touch down");
            helper.assertTrue(fuel(rocket) == left, "The arrival used " + (left - fuel(rocket)) + " points of fuel");
        }
        helper.succeed();
    }

    private static void head(Flight flight, Planet body, double gap, double speed) {
        GalaxyData galaxy = GalaxyData.get(flight.server);
        long time = flight.earth.getGameTime();
        SpaceNavigation ship = flight.rocket().navigation;
        ship.reference = body.id;
        ship.tick = time;
        ship.rcs = true;
        ship.position = OrbitalMotion.local(body, galaxy.planets.get(ship.focus), galaxy, time)
                .add(0, SpaceNavigation.radius(body, false) * Math.sqrt(.5) + gap, 0);
        ship.velocity = new Vec3(0, -speed, 0);
        OrbitalMotion.tick(ship, galaxy, time, OrbitalMotion.Input.NONE, true);
    }

    private static void shown(GameTestHelper helper, Flight flight, ServerLevel level) throws Exception {
        var tracked =
                level.getChunkSource().chunkMap.entityMap.get(flight.rocket().getId());
        helper.assertTrue(tracked != null, "The ship is not tracked after arriving");
        Field seen = tracked.getClass().getDeclaredField("seenBy");
        seen.setAccessible(true);
        var viewers = (Set<?>) seen.get(tracked);
        for (ServerPlayer player : flight.crew)
            helper.assertTrue(
                    viewers.contains(player.connection)
                            && !player.connection.chunkSender.isPending(
                                    flight.rocket().chunkPosition().toLong()),
                    "A rider was not sent the ship together with the new world");
    }

    private static void withViewDistance(MinecraftServer server, Runnable action) throws Exception {
        Field view = PlayerList.class.getDeclaredField("viewDistance");
        view.setAccessible(true);
        int before = view.getInt(server.getPlayerList());
        view.setInt(server.getPlayerList(), 10);
        try {
            action.run();
        } finally {
            view.setInt(server.getPlayerList(), before);
        }
    }

    private static boolean load(Flight flight, ServerLevel level) {
        long end = System.nanoTime() + 20_000_000_000L;
        flight.server.managedBlock(() -> {
            while (level.getChunkSource().pollTask()) {}
            level.entityManager.tick();
            return flight.index().approaches.loaded(flight.ship) || System.nanoTime() > end;
        });
        return flight.index().approaches.loaded(flight.ship);
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void arrivalWaitsForPreparedGround(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 31)) {
            Planet luna = luna(flight.server);
            ServerLevel moon = PlanetRuntime.create(flight.server, luna);
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            RocketEntity rocket = flight.rocket();
            rocket.launchX = 100000 + flight.server.overworld().getRandom().nextInt(1000000) + .5;
            rocket.launchZ = 100000 + flight.server.overworld().getRandom().nextInt(1000000) + .5;
            ChunkPos ground = new ChunkPos(BlockPos.containing(rocket.launchX, 0, rocket.launchZ));
            FlightApproach approaches = flight.index().approaches;
            int now = flight.server.getTickCount();
            head(flight, luna, 5000, 10);
            approaches.ready(rocket, flight.space, null, now);
            helper.assertTrue(!approaches.active(flight.ship), "The ground was prepared too early");
            head(flight, luna, 1000, -10);
            approaches.ready(rocket, flight.space, null, now);
            helper.assertTrue(!approaches.active(flight.ship), "The ground was prepared for a ship flying away");
            head(flight, luna, 1000, 10);
            approaches.ready(rocket, flight.space, null, now);
            helper.assertTrue(
                    approaches.active(flight.ship) && moon.getChunkSource().getChunkNow(ground.x, ground.z) == null,
                    "The approach did not start or loaded the ground at once");
            SpaceNavigation.Arrival arrival = new SpaceNavigation.Arrival(luna.id, 0);
            helper.assertTrue(
                    !approaches.ready(rocket, flight.space, arrival, now + 1)
                            && rocket.navigation.velocity.equals(Vec3.ZERO)
                            && moon.getChunkSource().getChunkNow(ground.x, ground.z) == null,
                    "The ship did not hold for the unloaded ground");
            helper.assertTrue(load(flight, moon), "The ground was not loaded");
            head(flight, luna, 1000, 10);
            approaches.ready(rocket, flight.space, null, now + 2);
            helper.assertTrue(
                    flight.index().landings.reserved(flight.ship)
                            && approaches.ready(rocket, flight.space, arrival, now + 3),
                    "The prepared site was not ready");
            withViewDistance(flight.server, () -> approaches.ready(rocket, flight.space, null, now + 30));
            long end = System.nanoTime() + 20_000_000_000L;
            flight.server.managedBlock(() -> {
                while (moon.getChunkSource().pollTask()) {}
                return moon.getChunkSource().getChunkNow(ground.x + 3, ground.z) != null || System.nanoTime() > end;
            });
            helper.assertTrue(
                    moon.getChunkSource().getChunkNow(ground.x + 3, ground.z) != null,
                    "The ground around the site was not loaded for the riders");
            rocket.structure.destination = luna.id;
            rocket.transfer(flight.space);
            expect(helper, flight.check(moon, 2), "Prepared arrival");
            shown(helper, flight, moon);
            helper.assertTrue(
                    flight.rocket().getX() == rocket.launchX
                            && flight.rocket().getZ() == rocket.launchZ
                            && !flight.index().landings.reserved(flight.ship),
                    "The ship did not arrive at its site or kept its reservation");
            flight.save();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void guidedLaunchLoadsItsDestinationEarly(GameTestHelper helper) throws Exception {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel earth = server.overworld();
        Planet luna = luna(server);
        ServerLevel moon = PlanetRuntime.create(server, luna);
        RocketStructure hull = new RocketStructure();
        hull.width = hull.depth = hull.height = 3;
        hull.destination = luna.id;
        hull.stationId = 0;
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(earth);
        BlockPos start = new BlockPos(
                100000 + earth.getRandom().nextInt(1000000),
                300,
                100000 + earth.getRandom().nextInt(1000000));
        rocket.initialize(hull, start);
        ChunkPos ground = new ChunkPos(start);
        for (int linked = 0; linked < 2; linked++) {
            if (linked == 1) {
                rocket.overridePlanet = luna.id;
                rocket.overrideX = start.getX() + 4096.5;
                rocket.overrideZ = start.getZ() + .5;
                ground = new ChunkPos(start.east(4096));
            }
            ChunkPos expected = ground;
            helper.assertTrue(
                    moon.getChunkSource().getChunkNow(expected.x, expected.z) == null, "The ground was already loaded");
            FlightApproach.preload(rocket, earth);
            long end = System.nanoTime() + 20_000_000_000L;
            server.managedBlock(() -> {
                while (moon.getChunkSource().pollTask()) {}
                return moon.getChunkSource().getChunkNow(expected.x, expected.z) != null || System.nanoTime() > end;
            });
            helper.assertTrue(
                    moon.getChunkSource().getChunkNow(expected.x, expected.z) != null,
                    "A guided rocket did not load its landing area during the ascent");
            withViewDistance(server, () -> FlightApproach.preload(rocket, earth));
            while (moon.getChunkSource().pollTask()) {}
            helper.assertTrue(
                    moon.getChunkSource().getChunkNow(expected.x + 5, expected.z) == null,
                    "An empty rocket loaded the ground around its landing area");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void shipsLaunchedTogetherPrepareSeparateSlots(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 71);
                Flight second = new Flight(helper, 72)) {
            ServerLevel space = first.space;
            List<BlockPos> slots = FlightSlots.free(first.rocket(), space, 2);
            helper.assertTrue(
                    slots.size() == 2 && slots.getFirst().equals(FlightSlots.allocate(second.rocket(), space)),
                    "Two free slots were not found");
            FlightApproach.preload(first.rocket(), first.earth);
            FlightApproach.preload(second.rocket(), first.earth);
            long end = System.nanoTime() + 20_000_000_000L;
            first.server.managedBlock(() -> {
                while (space.getChunkSource().pollTask()) {}
                return slots.stream().allMatch(slot -> ready(space, slot)) || System.nanoTime() > end;
            });
            first.rocket().enterSpaceFlight(first.earth);
            helper.assertTrue(
                    slots.getLast().equals(FlightSlots.allocate(second.rocket(), space))
                            && ready(space, slots.getLast()),
                    "The second ship's slot was not prepared");
            second.rocket().enterSpaceFlight(second.earth);
            expect(helper, first.check(space, 3), "First ship");
            expect(helper, second.check(space, 3), "Second ship");
            first.save();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void arrivingShipWaitsUntilThePilotSeesTheGround(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 73)) {
            ServerLevel moon = PlanetRuntime.create(flight.server, luna(flight.server));
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            flight.rocket().structure.destination = luna(flight.server).id;
            flight.rocket().transfer(flight.space);
            flight.save();
            RocketEntity rocket = flight.rocket();
            helper.assertTrue(rocket.level() == moon && rocket.flight() == 2, "The ship did not arrive");
            UUID pilot = rocket.getFirstPassenger().getUUID();
            UUID guest = rocket.getPassengers().get(1).getUUID();
            double arrived = rocket.getY();
            rocket.arrivalWait.seen(guest);
            for (int tick = 0; tick < 5; tick++) rocket.tick();
            helper.assertTrue(rocket.getY() == arrived, "The ship descended before its pilot could see");
            rocket.arrivalWait.seen(pilot);
            rocket.tick();
            helper.assertTrue(rocket.getY() < arrived, "The ship did not descend once its pilot could see");
            rocket.arrivalWait.begin(rocket);
            double height = rocket.getY();
            for (int tick = 0; tick < ArrivalWait.LIMIT; tick++) rocket.tick();
            helper.assertTrue(rocket.getY() == height, "The ship did not wait for the full limit");
            rocket.tick();
            helper.assertTrue(rocket.getY() < height, "The ship waited past the limit");
            rocket.arrivalWait.begin(rocket);
            rocket.getFirstPassenger().stopRiding();
            height = rocket.getY();
            rocket.tick();
            helper.assertTrue(rocket.getY() < height, "The ship waited for a pilot who had left");
            flight.save();
        }
        helper.succeed();
    }

    private static boolean ready(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        return level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null;
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void unloadedGroundDoesNotHoldForever(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 32)) {
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            RocketEntity rocket = flight.rocket();
            rocket.launchX = 100000 + flight.server.overworld().getRandom().nextInt(1000000) + .5;
            FlightApproach approaches = flight.index().approaches;
            SpaceNavigation.Arrival arrival = new SpaceNavigation.Arrival(luna(flight.server).id, 0);
            int now = flight.server.getTickCount();
            boolean held = true;
            for (int tick = 0; tick <= FlightApproach.HOLD_LIMIT; tick++)
                held &= !approaches.ready(rocket, flight.space, arrival, now + tick);
            helper.assertTrue(
                    held && approaches.ready(rocket, flight.space, arrival, now + FlightApproach.HOLD_LIMIT + 1),
                    "The hold did not last its limit or did not end");
            approaches.release(flight.ship);
            rocket.structure.destination = arrival.planet();
            rocket.transfer(flight.space);
            ServerLevel moon = PlanetRuntime.create(flight.server, luna(flight.server));
            expect(helper, flight.check(moon, 2), "Unprepared arrival");
            shown(helper, flight, moon);
            long under = flight.rocket().chunkPosition().toLong();
            long end = System.nanoTime() + 20_000_000_000L;
            flight.server.managedBlock(() -> {
                while (moon.getChunkSource().pollTask()) {}
                return moon.getChunkSource().chunkMap.getChunkToSend(under) != null || System.nanoTime() > end;
            });
            helper.assertTrue(
                    moon.getChunkSource().chunkMap.getChunkToSend(under) != null, "The arrival chunk never got ready");
            shown(helper, flight, moon);
            flight.save();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void approachingShipsReserveSeparateSites(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 33);
                Flight second = new Flight(helper, 33)) {
            Planet luna = luna(first.server);
            ServerLevel moon = PlanetRuntime.create(first.server, luna);
            FlightApproach approaches = first.index().approaches;
            LandingSites landings = first.index().landings;
            int now = first.server.getTickCount();
            for (Flight flight : List.of(first, second)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                head(flight, luna, 1000, 10);
                approaches.ready(flight.rocket(), flight.space, null, now);
                helper.assertTrue(load(flight, moon), "The ground was not loaded");
                approaches.ready(flight.rocket(), flight.space, null, now + 1);
                helper.assertTrue(landings.reserved(flight.ship), "A site was not reserved");
            }
            double x = first.rocket().launchX, z = first.rocket().launchZ;
            helper.assertTrue(
                    landings.clear(first.rocket(), moon, x, z) && !landings.clear(second.rocket(), moon, x, z),
                    "The later ship could take the reserved site");
            approaches.ready(first.rocket(), first.space, null, now + 150);
            approaches.ready(first.rocket(), first.space, null, now + 300);
            helper.assertTrue(landings.reserved(first.ship), "A renewed reservation ended");
            approaches.ready(first.rocket(), first.space, null, now + 450);
            approaches.ready(first.rocket(), first.space, null, now + FlightApproach.HOLD_LIMIT + 1);
            helper.assertTrue(
                    !landings.reserved(first.ship) && landings.clear(second.rocket(), moon, x, z),
                    "A site stayed reserved past its limit");
            approaches.ready(first.rocket(), first.space, null, now + FlightApproach.HOLD_LIMIT + 60);
            helper.assertTrue(landings.reserved(first.ship), "The ship could not reserve again");
            SpaceNavigation.Arrival elsewhere = new SpaceNavigation.Arrival(GalaxyData.EARTH_ID, 0);
            approaches.ready(first.rocket(), first.space, elsewhere, now + FlightApproach.HOLD_LIMIT + 61);
            helper.assertTrue(!landings.reserved(first.ship), "A diverted ship kept its site");
            head(second, luna, 1000, 10);
            approaches.ready(second.rocket(), second.space, null, now + FlightApproach.HOLD_LIMIT + 62);
            approaches.ready(second.rocket(), second.space, null, now + FlightApproach.HOLD_LIMIT + 63);
            helper.assertTrue(landings.reserved(second.ship), "The second ship could not reserve");
            for (ServerPlayer player : second.crew) player.stopRiding();
            approaches.ready(second.rocket(), second.space, null, now + FlightApproach.HOLD_LIMIT + 64);
            helper.assertTrue(
                    !approaches.active(second.ship) && !landings.reserved(second.ship),
                    "A ship without a pilot kept its site");
            approaches.release(first.ship);
        }
        helper.succeed();
    }

    private static void mark(RocketEntity rocket, ServerPlayer pilot, int planet, boolean set, double x, double z) {
        rocket.tickCount += LandingMark.REST;
        new LandingMark(rocket.getId(), planet, set, (int) Math.floor(x), (int) Math.floor(z)).apply(rocket, pilot);
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void landingMarksAreChecked(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 34)) {
            Planet luna = luna(flight.server);
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            RocketEntity rocket = flight.rocket();
            ServerPlayer pilot = flight.crew.getFirst();
            double x = rocket.launchX + 500, z = rocket.launchZ - 300;
            head(flight, luna, 1000, 10);
            mark(rocket, pilot, luna.id, true, x, z);
            helper.assertTrue(rocket.navigation.landing == null, "A spot was marked from too far away");
            head(flight, luna, 50, 10);
            mark(rocket, flight.crew.get(1), luna.id, true, x, z);
            mark(rocket, pilot, GalaxyData.EARTH_ID, true, x, z);
            mark(rocket, pilot, luna.id, true, rocket.launchX + LandingMark.REACH + 2, rocket.launchZ);
            mark(rocket, pilot, luna.id, true, Integer.MIN_VALUE, Integer.MAX_VALUE);
            rocket.tickCount += LandingMark.REST;
            new LandingMark(rocket.getId() + 1, luna.id, true, (int) x, (int) z).apply(rocket, pilot);
            helper.assertTrue(
                    rocket.navigation.landing == null,
                    "A passenger, another planet, another ship or a spot out of reach was accepted");
            rocket.overridePlanet = luna.id;
            mark(rocket, pilot, luna.id, true, x, z);
            helper.assertTrue(rocket.navigation.landing == null, "A mark replaced the linked landing spot");
            rocket.overridePlanet = Integer.MIN_VALUE;
            mark(rocket, pilot, luna.id, true, x, z);
            SpaceNavigation.Landing first = rocket.navigation.landing;
            helper.assertTrue(
                    first != null && first.x() == Math.floor(x) + .5 && first.z() == Math.floor(z) + .5,
                    "The spot was not marked");
            new LandingMark(rocket.getId(), luna.id, true, (int) x + 50, (int) z).apply(rocket, pilot);
            helper.assertTrue(rocket.navigation.landing == first, "Marks can be sent without a pause");
            SpaceNavigation loaded = SpaceNavigation.load(rocket.navigation.save());
            helper.assertTrue(
                    first.equals(loaded.landing)
                            && loaded.save()
                                    .getCompound("landing")
                                    .equals(rocket.navigation.save().getCompound("landing")),
                    "A restart lost the marked spot");
            CompoundTag seen = rocket.synced(RocketEntity.NAVIGATION);
            helper.assertTrue(first.equals(SpaceNavigation.load(seen).landing), "The marked spot was not synchronized");
            helper.assertTrue(
                    RocketTransfer.anchor(rocket, null, luna.id).equals(new Vec3(first.x(), 0, first.z()))
                            && RocketTransfer.anchor(rocket, null, GalaxyData.EARTH_ID)
                                    .equals(new Vec3(rocket.launchX, 0, rocket.launchZ)),
                    "The spot is used on another planet");
            mark(rocket, pilot, luna.id, false, 0, 0);
            helper.assertTrue(
                    rocket.navigation.landing == null
                            && !rocket.navigation.save().contains("landing"),
                    "The mark was not cleared");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void shipsLandAtTheMarkedSpot(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 35)) {
            Planet luna = luna(flight.server);
            ServerLevel moon = PlanetRuntime.create(flight.server, luna);
            flight.rocket().enterSpaceFlight(flight.earth);
            flight.save();
            RocketEntity rocket = flight.rocket();
            FlightApproach approaches = flight.index().approaches;
            LandingSites landings = flight.index().landings;
            SpaceNavigation.Arrival arrival = new SpaceNavigation.Arrival(luna.id, 0);
            int now = flight.server.getTickCount();
            head(flight, luna, 50, 10);
            approaches.ready(rocket, flight.space, null, now);
            helper.assertTrue(load(flight, moon), "The usual ground was not loaded");
            approaches.ready(rocket, flight.space, null, now + 1);
            helper.assertTrue(landings.reserved(flight.ship), "The usual site was not reserved");
            double x = rocket.launchX + 1000, z = rocket.launchZ + 700;
            mark(rocket, flight.crew.getFirst(), luna.id, true, x, z);
            SpaceNavigation.Landing spot = rocket.navigation.landing;
            helper.assertTrue(spot != null, "The spot was not marked");
            helper.assertTrue(
                    !approaches.ready(rocket, flight.space, arrival, now + 2) && !landings.reserved(flight.ship),
                    "The ship kept the old site or did not wait for the new ground");
            helper.assertTrue(load(flight, moon), "The marked ground was not loaded");
            ChunkPos ground = new ChunkPos(BlockPos.containing(spot.x(), 0, spot.z()));
            helper.assertTrue(moon.getChunkSource().getChunkNow(ground.x, ground.z) != null, "Other ground was loaded");
            helper.assertTrue(
                    approaches.ready(rocket, flight.space, arrival, now + 3), "The marked spot was not ready");
            rocket.structure.destination = luna.id;
            rocket.transfer(flight.space);
            expect(helper, flight.check(moon, 2), "Arrival at a marked spot");
            rocket = flight.rocket();
            helper.assertTrue(
                    rocket.getX() == spot.x() && rocket.getZ() == spot.z(),
                    "The ship arrived at " + rocket.position() + " instead of " + spot);
            flight.save();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void pilotsSeeTheStateOfTheLandingSite(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 36);
                Flight second = new Flight(helper, 37)) {
            GalaxyData galaxy = GalaxyData.get(first.server);
            Station station = new Station();
            station.deployed = true;
            station.orbitPlanet = GalaxyData.EARTH_ID;
            station.x = 61000;
            station.y = 130;
            station.z = 61000;
            long id = galaxy.newStation(station);
            FlightApproach approaches = first.index().approaches;
            try {
                int now = first.server.getTickCount();
                for (Flight flight : List.of(first, second)) {
                    flight.rocket().enterSpaceFlight(flight.earth);
                    flight.save();
                    SpaceNavigation ship = flight.rocket().navigation;
                    ship.aimed = false;
                    ship.target = new OrbitalMotion.Target(GalaxyData.EARTH_ID, id, 50, 10, false);
                    approaches.ready(flight.rocket(), flight.space, null, now);
                    helper.assertTrue(ship.site == FlightInstruments.Site.NONE, "A ship flying past prepares a site");
                    ship.aimed = true;
                    approaches.ready(flight.rocket(), flight.space, null, now);
                    helper.assertTrue(
                            ship.site == FlightInstruments.Site.PREPARING || approaches.loaded(flight.ship),
                            "The pilot is not told that the site is being prepared");
                    helper.assertTrue(load(flight, flight.space), "The station was not loaded");
                    approaches.ready(flight.rocket(), flight.space, null, now + 1);
                }
                helper.assertTrue(
                        first.rocket().navigation.site == FlightInstruments.Site.READY
                                && second.rocket().navigation.site == FlightInstruments.Site.WAITING,
                        "Two ships for one place see " + first.rocket().navigation.site + " and "
                                + second.rocket().navigation.site);
                approaches.release(first.ship);
                approaches.ready(second.rocket(), second.space, null, now + 40);
                helper.assertTrue(
                        second.rocket().navigation.site == FlightInstruments.Site.READY,
                        "The waiting ship did not get the free place");
                second.rocket().navigation.aimed = false;
                approaches.ready(second.rocket(), second.space, null, now + 41);
                helper.assertTrue(
                        second.rocket().navigation.site == FlightInstruments.Site.NONE,
                        "A ship that turned away still shows a landing site");
            } finally {
                approaches.release(first.ship);
                approaches.release(second.ship);
                galaxy.stations.remove(id);
                galaxy.setDirty();
            }
        }
        helper.succeed();
    }

    private static void park(Flight flight, ItemStack chip) {
        RocketEntity rocket = flight.rocket();
        rocket.freeLaunch = rocket.guidedFlight = false;
        rocket.sync(RocketEntity.FLIGHT, 0);
        if (!rocket.setGuidanceChip(chip)) throw new IllegalStateException("chip refused");
    }

    private static ItemStack planetChip(Planet planet) {
        ItemStack chip = new ItemStack(OrbitalRegistry.PLANET_CHIP.get());
        PlanetIdChipItem.program(chip, planet);
        return chip;
    }

    private static ItemStack linker(ServerLevel level, BlockPos pos) {
        ItemStack linker =
                new ItemStack(ProcessingRegistry.PART_ITEMS.get("linker").get());
        LinkerItem.setTarget(
                linker, new LinkTarget(Optional.of(GlobalPos.of(level.dimension(), pos)), Optional.empty()));
        return linker;
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void onlyCrewedPlanetRoutesUseTheAutopilot(GameTestHelper helper) throws Exception {
        var guided = setting("GUIDED_SEAMLESS_FLIGHTS");
        helper.assertTrue(!setting("STATION_SEAMLESS_FLIGHTS").getDefault(), "Station trips are not off by default");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var seamless = setting("SEAMLESS_CREWED_LAUNCHES");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldGuided = guided.get(), oldFuel = fuel.get();
        helper.assertTrue(!guided.getDefault(), "The autopilot is not off by default");
        try (Flight flight = new Flight(helper, 38)) {
            Planet luna = luna(flight.server);
            ServerLevel moon = PlanetRuntime.create(flight.server, luna);
            ServerPlayer pilot = flight.crew.getFirst();
            RocketEntity rocket = flight.rocket();
            fuel.set(false);
            for (boolean s : new boolean[] {false, true})
                for (boolean f : new boolean[] {false, true})
                    for (boolean g : new boolean[] {false, true}) {
                        seamless.set(s);
                        free.set(f);
                        guided.set(g);
                        String switches = "seamless=" + s + " free=" + f + " guided=" + g;
                        for (ItemStack chip : List.of(planetChip(luna), linker(moon, new BlockPos(1200, 80, 1300)))) {
                            park(flight, chip);
                            helper.assertTrue(rocket.launch(pilot), "A guided launch was refused with " + switches);
                            helper.assertTrue(
                                    rocket.guidedFlight == (s && g)
                                            && rocket.freeLaunch == rocket.guidedFlight
                                            && rocket.structure.destination == luna.id,
                                    "Wrong flight for " + chip + " with " + switches);
                        }
                        park(flight, planetChip(luna));
                        helper.assertTrue(
                                RocketLaunch.begin(rocket, null) && !rocket.guidedFlight && !rocket.freeLaunch,
                                "An automatic launch changed with " + switches);
                        park(flight, ItemStack.EMPTY);
                        rocket.structure.destination = luna.id;
                        helper.assertTrue(
                                rocket.launch(pilot) && !rocket.guidedFlight && rocket.freeLaunch == f,
                                "A launch without a chip changed with " + switches);
                    }
            park(flight, planetChip(luna));
            rocket.launch(pilot);
            int height = rocket.transferHeight;
            guided.set(false);
            park(flight, planetChip(luna));
            rocket.launch(pilot);
            helper.assertTrue(rocket.transferHeight == height, "The autopilot changed the burn");
            guided.set(true);
            for (int kind = 0; kind < 4; kind++) {
                RocketStructure ship = rocket.structure;
                RocketStructure.Cell hatch = new RocketStructure.Cell(
                        new BlockPos(0, 2, 0), OrbitalRegistry.HATCH.get().defaultBlockState(), new CompoundTag());
                if (kind == 0) ship.intakePower = 5;
                if (kind == 1) ship.drillingPower = 5;
                if (kind == 2) {
                    ship.cells.add(hatch);
                    OrbitalInventory.setHatchPayload(
                            hatch, rocket.registryAccess(), new ItemStack(OrbitalRegistry.STATION.get()));
                }
                if (kind == 3) {
                    ship.cells.add(hatch);
                    OrbitalInventory.setHatchPayload(hatch, rocket.registryAccess(), new ItemStack(Items.DIAMOND));
                }
                park(flight, planetChip(luna));
                helper.assertTrue(
                        rocket.launch(pilot) && rocket.guidedFlight == (kind == 3),
                        "A ship with special equipment " + kind + " got the wrong flight");
                ship.intakePower = 0;
                ship.drillingPower = 0;
                ship.cells.remove(hatch);
            }
        } finally {
            guided.set(oldGuided);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 1200)
    public static void autopilotLandsWhereTheRouteSays(GameTestHelper helper) throws Exception {
        var guided = setting("GUIDED_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldGuided = guided.get(), oldFuel = fuel.get();
        try {
            for (boolean linked : new boolean[] {false, true})
                try (Flight flight = new Flight(helper, linked ? 40 : 39)) {
                    guided.set(true);
                    fuel.set(false);
                    free.set(false);
                    Planet luna = luna(flight.server);
                    ServerLevel moon = PlanetRuntime.create(flight.server, luna);
                    ServerPlayer pilot = flight.crew.getFirst();
                    BlockPos site = new BlockPos(1200, 80, 1300);
                    park(flight, linked ? linker(moon, site) : planetChip(luna));
                    RocketEntity rocket = flight.rocket();
                    helper.assertTrue(rocket.launch(pilot) && rocket.guidedFlight, "The autopilot did not start");
                    CompoundTag saved = rocket.saveWithoutId(new CompoundTag());
                    helper.assertTrue(saved.getBoolean("guided_flight"), "A restart during the climb loses the route");
                    double x = linked ? site.getX() + .5 : rocket.launchX,
                            z = linked ? site.getZ() + .5 : rocket.launchZ;
                    rocket.setPos(rocket.getX(), rocket.transferHeight, rocket.getZ());
                    LegacyFlight.tick(rocket, flight.earth);
                    expect(helper, flight.check(flight.space, 3), "Reaching space");
                    flight.save();
                    rocket = flight.rocket();
                    helper.assertTrue(
                            new SpaceNavigation.Route(GalaxyData.EARTH_ID, luna.id).equals(rocket.navigation.route()),
                            "The ship has no route");
                    rocket.orbitalControls(
                            pilot,
                            new OrbitalFlightControl(
                                    rocket.getId(), 1, new OrbitalMotion.Input(1, 0, 0, 0, 0, 0), true, true, true));
                    helper.assertTrue(
                            rocket.navigation.rcs
                                    && rocket.navigation.assist
                                    && rocket.orbitalInput.equals(OrbitalMotion.Input.NONE),
                            "The pilot steered against the autopilot");
                    int ticks = 0;
                    while (flight.rocket().level() == flight.space && ticks++ < 2000) {
                        rocket = flight.rocket();
                        if (rocket.navigation.target() != null
                                && rocket.navigation.target().gap() < 20
                                && ticks % 50 == 0) {
                            mark(rocket, pilot, luna.id, true, x + 300, z);
                            helper.assertTrue(rocket.navigation.landing == null, "The route could be changed");
                        }
                        LegacyFlight.tick(rocket, flight.space);
                        if (flight.index().approaches.active(flight.ship)
                                && !flight.index().approaches.loaded(flight.ship))
                            helper.assertTrue(load(flight, moon), "The ground was not loaded");
                    }
                    expect(helper, flight.check(moon, 2), "Arriving after " + ticks + " ticks");
                    rocket = flight.rocket();
                    helper.assertTrue(
                            rocket.getX() == x && rocket.getZ() == z,
                            "The ship arrived at " + rocket.position() + " instead of " + x + ", " + z);
                    helper.assertTrue(
                            rocket.structure.destination == GalaxyData.EARTH_ID
                                    && rocket.navigation == null
                                    && !rocket.guidedFlight,
                            "The ship did not keep its way back");
                    flight.save();
                }
        } finally {
            guided.set(oldGuided);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void climbingShipsWithoutAutopilotUseTheOldTransfer(GameTestHelper helper) throws Exception {
        var guided = setting("GUIDED_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldGuided = guided.get(), oldFuel = fuel.get();
        try {
            for (boolean left : new boolean[] {false, true})
                try (Flight flight = new Flight(helper, left ? 42 : 41)) {
                    guided.set(true);
                    fuel.set(false);
                    free.set(false);
                    Planet luna = luna(flight.server);
                    ServerLevel moon = PlanetRuntime.create(flight.server, luna);
                    park(flight, planetChip(luna));
                    RocketEntity rocket = flight.rocket();
                    double x = rocket.getX(), z = rocket.getZ();
                    helper.assertTrue(
                            rocket.launch(flight.crew.getFirst()) && rocket.guidedFlight,
                            "The autopilot did not start");
                    if (left) for (ServerPlayer player : flight.crew) player.stopRiding();
                    else guided.set(false);
                    rocket.setPos(x, rocket.transferHeight, z);
                    LegacyFlight.tick(rocket, flight.earth);
                    rocket = flight.rocket();
                    helper.assertTrue(
                            rocket.level() == moon
                                    && rocket.flight() == 2
                                    && rocket.navigation == null
                                    && rocket.getX() == x
                                    && rocket.getZ() == z,
                            "The ship did not use the old transfer, left=" + left + ": "
                                    + rocket.level().dimension() + " flight " + rocket.flight());
                }
        } finally {
            guided.set(oldGuided);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    private static Station station(Flight flight, int x, int... pads) {
        Station station = new Station();
        station.deployed = true;
        station.orbitPlanet = GalaxyData.EARTH_ID;
        station.x = x;
        station.y = 130;
        station.z = 15100000;
        flight.space.getChunkAt(new BlockPos(x, 130, 15100000));
        for (int pad : pads) {
            BlockPos pos = new BlockPos(x + pad, 130, 15100000);
            flight.space.getChunkAt(pos);
            flight.space.setBlock(pos, OrbitalRegistry.LANDING_PAD.get().defaultBlockState(), 3);
            station.landingPads.put(pos.asLong(), "Pad " + pad);
        }
        GalaxyData.get(flight.server).newStation(station);
        return station;
    }

    private static ItemStack stationChip(Station station) {
        ItemStack chip = new ItemStack(OrbitalRegistry.STATION_CHIP.get());
        chip.set(ModComponents.STATION_LINK, new StationLink(station.id));
        return chip;
    }

    private static void climb(GameTestHelper helper, Flight flight, ServerLevel from) throws Exception {
        RocketEntity rocket = flight.rocket();
        helper.assertTrue(
                rocket.launch(flight.crew.getFirst()) && rocket.guidedFlight, "The station autopilot did not start");
        rocket.setPos(rocket.getX(), rocket.transferHeight, rocket.getZ());
        LegacyFlight.tick(rocket, from);
        expect(helper, flight.check(flight.space, 3), "Leaving for the station");
        flight.save();
        helper.assertTrue(flight.rocket().navigation.route() != null, "The ship has no route");
    }

    private static int cruise(GameTestHelper helper, Flight flight, ServerLevel to, int limit) {
        int ticks = 0;
        while (flight.rocket().flight() == 3 && ticks++ < limit) {
            LegacyFlight.tick(flight.rocket(), flight.space);
            if (flight.index().approaches.active(flight.ship)
                    && !flight.index().approaches.loaded(flight.ship))
                helper.assertTrue(load(flight, to), "The place was not loaded");
        }
        return ticks;
    }

    private static void descend(Flight flight, ServerLevel level) {
        RocketEntity rocket = flight.rocket();
        rocket.setPos(rocket.getX(), rocket.landingY, rocket.getZ());
        LegacyFlight.tick(rocket, level);
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 1200)
    public static void autopilotVisitsStations(GameTestHelper helper) throws Exception {
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        var system = setting("TRAVEL_WITHIN_STAR_SYSTEM");
        boolean oldDocking = docking.get(), oldFuel = fuel.get(), oldSystem = system.get();
        try (Flight flight = new Flight(helper, 43)) {
            GalaxyData galaxy = GalaxyData.get(flight.server);
            Station station = station(flight, 15100000, 0, 40), other = station(flight, 15110000, 0);
            fuel.set(false);
            free.set(false);
            try {
                ServerPlayer pilot = flight.crew.getFirst();
                park(flight, stationChip(station));
                helper.assertTrue(
                        flight.rocket().launch(pilot) && !flight.rocket().guidedFlight,
                        "A station trip used the autopilot while it was off");
                docking.set(true);
                park(flight, planetChip(luna(flight.server)));
                helper.assertTrue(
                        flight.rocket().launch(pilot) && !flight.rocket().guidedFlight,
                        "The station setting changed a trip to a planet");
                park(flight, stationChip(station));
                BlockPos chosen = new BlockPos(station.x + 40, 130, station.z);
                helper.assertTrue(flight.rocket().selectLandingPad(chosen), "The pad could not be selected");
                climb(helper, flight, flight.earth);
                cruise(helper, flight, flight.space, 2000);
                expect(helper, flight.check(flight.space, 2), "Docking");
                RocketEntity rocket = flight.rocket();
                helper.assertTrue(
                        rocket.getX() == chosen.getX() + .5
                                && rocket.getZ() == chosen.getZ() + .5
                                && rocket.landingY == 131
                                && rocket.structure.destination == GalaxyData.EARTH_ID
                                && rocket.structure.stationId == station.id,
                        "The ship did not dock on the selected pad: " + rocket.position());
                flight.save();
                descend(flight, flight.space);
                helper.assertTrue(rocket.flight() == 0, "The ship did not land on the pad");
                park(flight, stationChip(other));
                system.set(false);
                helper.assertTrue(!rocket.launch(pilot), "The autopilot allowed a trip that the settings refuse");
                system.set(true);
                climb(helper, flight, flight.space);
                helper.assertTrue(
                        flight.rocket().navigation.route().home() == station.id
                                && flight.rocket().navigation.route().station() == other.id,
                        "The ship does not know its stations");
                cruise(helper, flight, flight.space, 2000);
                expect(helper, flight.check(flight.space, 2), "Docking at the second station");
                rocket = flight.rocket();
                helper.assertTrue(
                        rocket.getX() == other.x + .5 && rocket.structure.destination == GalaxyData.SPACE_ID,
                        "The ship did not reach the second station: " + rocket.position());
                flight.save();
                descend(flight, flight.space);
                park(flight, planetChip(galaxy.planets.get(GalaxyData.EARTH_ID)));
                double x = flight.rocket().getX(), z = flight.rocket().getZ();
                climb(helper, flight, flight.space);
                cruise(helper, flight, flight.earth, 2000);
                expect(helper, flight.check(flight.earth, 2), "Landing on Earth");
                rocket = flight.rocket();
                helper.assertTrue(
                        rocket.getX() == x && rocket.getZ() == z && rocket.structure.destination == GalaxyData.SPACE_ID,
                        "The ship landed at " + rocket.position());
                flight.save();
            } finally {
                galaxy.stations.remove(station.id);
                galaxy.stations.remove(other.id);
                galaxy.setDirty();
            }
        } finally {
            docking.set(oldDocking);
            fuel.set(oldFuel);
            system.set(oldSystem);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 1200)
    public static void autopilotWaitsForAPadOrTurnsBack(GameTestHelper helper) throws Exception {
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldDocking = docking.get(), oldFuel = fuel.get();
        try (Flight first = new Flight(helper, 44);
                Flight second = new Flight(helper, 45);
                Flight third = new Flight(helper, 46)) {
            GalaxyData galaxy = GalaxyData.get(first.server);
            Station station = station(first, 15120000, 0);
            fuel.set(false);
            free.set(false);
            docking.set(true);
            try {
                for (Flight flight : List.of(first, second, third)) park(flight, stationChip(station));
                climb(helper, first, first.earth);
                climb(helper, second, second.earth);
                cruise(helper, first, first.space, 2000);
                expect(helper, first.check(first.space, 2), "The first ship");
                first.save();
                descend(first, first.space);
                cruise(helper, second, second.space, 700);
                expect(helper, second.check(second.space, 3), "The second ship");
                SpaceNavigation waiting = second.rocket().navigation;
                helper.assertTrue(
                        waiting.waited > 0 && !waiting.route().returning() && waiting.velocity.length() < 1e-9,
                        "The second ship is not waiting: " + waiting.waited);
                waiting.waited = RocketTransfer.DOCK_WAIT - 1;
                while (!waiting.route().returning() && waiting.waited < RocketTransfer.DOCK_WAIT)
                    LegacyFlight.tick(second.rocket(), second.space);
                helper.assertTrue(waiting.route().returning(), "The second ship did not turn back");
                double x = second.rocket().launchX, z = second.rocket().launchZ;
                cruise(helper, second, second.earth, 2000);
                expect(helper, second.check(second.earth, 2), "The second ship at home");
                RocketEntity home = second.rocket();
                helper.assertTrue(
                        home.getX() == x
                                && home.getZ() == z
                                && home.structure.destination == GalaxyData.SPACE_ID
                                && home.structure.stationId == station.id,
                        "The second ship came back to " + home.position() + " and wants " + home.structure.destination);
                second.save();
                climb(helper, third, third.earth);
                cruise(helper, third, third.space, 30);
                station.warpEta = Long.MAX_VALUE;
                cruise(helper, third, third.earth, 2000);
                expect(helper, third.check(third.earth, 2), "The third ship after the station left");
                helper.assertTrue(
                        third.rocket().getX() == third.rocket().launchX
                                && third.rocket().structure.stationId == station.id,
                        "The third ship came back to " + third.rocket().position());
                third.save();
            } finally {
                galaxy.stations.remove(station.id);
                galaxy.setDirty();
            }
        } finally {
            docking.set(oldDocking);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    private enum Trip {
        MANUAL,
        PLANET,
        STATION,
        OLD,
        REFUSED
    }

    private record Launch(String name, ItemStack chip, int destination, boolean crewed, Trip trip) {}

    private static void launchesAsListed(GameTestHelper helper, Flight flight, List<Launch> launches) throws Exception {
        String[] names = {
            "SEAMLESS_CREWED_LAUNCHES",
            "EXPERIMENTAL_SPACE_FLIGHT",
            "GUIDED_SEAMLESS_FLIGHTS",
            "STATION_SEAMLESS_FLIGHTS"
        };
        RocketEntity rocket = flight.rocket();
        for (Launch launch : launches) {
            CompoundTag expected = null;
            for (int bits = 0; bits < 16; bits++) {
                String where = launch.name() + " with";
                for (int index = 0; index < names.length; index++) {
                    boolean on = (bits >> index & 1) != 0;
                    setting(names[index]).set(on);
                    if (on) where += " " + names[index];
                }
                boolean seamless = (bits & 1) != 0;
                boolean manual = launch.trip() == Trip.MANUAL && (bits & 2) != 0;
                boolean guided = seamless
                        && (launch.trip() == Trip.PLANET && (bits & 4) != 0
                                || launch.trip() == Trip.STATION && (bits & 8) != 0);
                park(flight, launch.chip().copy());
                rocket.structure.destination = launch.destination();
                rocket.structure.stationId = 0;
                boolean started = RocketLaunch.begin(rocket, launch.crewed() ? flight.crew.getFirst() : null);
                helper.assertTrue(started == (launch.trip() != Trip.REFUSED), "Launch " + started + " for " + where);
                helper.assertTrue(
                        rocket.guidedFlight == guided && rocket.freeLaunch == (guided || manual),
                        "Guided " + rocket.guidedFlight + " and free " + rocket.freeLaunch + " for " + where);
                CompoundTag state = new CompoundTag();
                state.putInt("destination", rocket.structure.destination);
                state.putLong("station", rocket.structure.stationId);
                state.putInt("flight", rocket.flight());
                state.putInt("propellant", rocket.propellant);
                state.putInt("cargo", rocket.missionCargo.size());
                state.putInt("override", rocket.overridePlanet);
                state.putDouble("override_x", rocket.overrideX);
                state.putDouble("override_z", rocket.overrideZ);
                if (started && !manual) state.putInt("height", rocket.transferHeight);
                state.put("ship", rocket.structure.save(true));
                if (manual) continue;
                if (expected == null) expected = state;
                helper.assertTrue(
                        state.equals(expected), "The settings changed " + where + ": " + state + " was " + expected);
            }
        }
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 1200)
    public static void everyKindOfLaunchGetsItsFlight(GameTestHelper helper) throws Exception {
        List<ModConfigSpec.BooleanValue> settings = List.of(
                setting("SEAMLESS_CREWED_LAUNCHES"),
                setting("EXPERIMENTAL_SPACE_FLIGHT"),
                setting("GUIDED_SEAMLESS_FLIGHTS"),
                setting("STATION_SEAMLESS_FLIGHTS"),
                setting("ROCKETS_REQUIRE_FUEL"),
                setting("TRAVEL_WITHIN_STAR_SYSTEM"));
        List<Boolean> old =
                settings.stream().map(ModConfigSpec.BooleanValue::get).toList();
        try (Flight flight = new Flight(helper, 47)) {
            GalaxyData galaxy = GalaxyData.get(flight.server);
            Station station = station(flight, 15130000, 0), other = station(flight, 15140000, 0);
            Station warping = station(flight, 15150000, 0), attached = station(flight, 15160000, 0);
            warping.warpEta = Long.MAX_VALUE;
            attached.attachedTo = other.id;
            Planet luna = luna(flight.server);
            ServerLevel moon = PlanetRuntime.create(flight.server, luna);
            Planet giant = new Planet(987654, "Launch table giant");
            giant.star = luna.star;
            giant.gasGiant = true;
            galaxy.planets.put(giant.id, giant);
            Satellite satellite = new Satellite();
            satellite.deployed = true;
            satellite.orbitPlanet = GalaxyData.EARTH_ID;
            long satelliteId = galaxy.newSatellite(satellite);
            ItemStack recovery = new ItemStack(OrbitalRegistry.SATELLITE_CHIP.get());
            recovery.set(ModComponents.SATELLITE_LINK, new SatelliteLink(satelliteId));
            ItemStack link = linker(moon, new BlockPos(1200, 80, 1300));
            ItemStack stationLink = linker(flight.space, new BlockPos(station.x + 3, 130, station.z));
            ItemStack none = ItemStack.EMPTY;
            RocketEntity rocket = flight.rocket();
            rocket.setPos(rocket.getX(), 200, rocket.getZ());
            BlockPos pad = rocket.blockPosition().below();
            try {
                settings.get(4).set(false);
                settings.get(5).set(true);
                launchesAsListed(
                        helper,
                        flight,
                        List.of(
                                new Launch("a planet chip", planetChip(luna), 0, true, Trip.PLANET),
                                new Launch("a planet linker", link, 0, true, Trip.PLANET),
                                new Launch("a station chip", stationChip(station), 0, true, Trip.STATION),
                                new Launch("a station linker", stationLink, 0, true, Trip.STATION),
                                new Launch("no chip", none, luna.id, true, Trip.MANUAL),
                                new Launch("a satellite chip", recovery, 0, true, Trip.OLD),
                                new Launch("a gas giant", planetChip(giant), 0, true, Trip.REFUSED),
                                new Launch("a warping station", stationChip(warping), 0, true, Trip.REFUSED),
                                new Launch("an attached station", stationChip(attached), 0, true, Trip.REFUSED),
                                new Launch("an automatic planet trip", planetChip(luna), 0, false, Trip.OLD),
                                new Launch("an automatic station trip", stationChip(station), 0, false, Trip.OLD),
                                new Launch("an automatic trip without a chip", none, luna.id, false, Trip.OLD)));
                settings.get(4).set(true);
                rocket.propellant = 0;
                int consumption = rocket.structure.consumption;
                rocket.structure.consumption = 5;
                launchesAsListed(
                        helper,
                        flight,
                        List.of(
                                new Launch("a planet chip without fuel", planetChip(luna), 0, true, Trip.REFUSED),
                                new Launch(
                                        "a station chip without fuel", stationChip(station), 0, true, Trip.REFUSED)));
                rocket.propellant = 700;
                rocket.structure.consumption = consumption;
                settings.get(4).set(false);
                for (ItemStack payload : List.of(new ItemStack(OrbitalRegistry.STATION.get()))) {
                    RocketStructure.Cell hatch = new RocketStructure.Cell(
                            new BlockPos(0, 2, 0), OrbitalRegistry.HATCH.get().defaultBlockState(), new CompoundTag());
                    rocket.structure.cells.add(hatch);
                    OrbitalInventory.setHatchPayload(hatch, rocket.registryAccess(), payload);
                    launchesAsListed(
                            helper,
                            flight,
                            List.of(
                                    new Launch("a payload to a planet", planetChip(luna), 0, true, Trip.OLD),
                                    new Launch("a payload to a station", stationChip(station), 0, true, Trip.OLD)));
                    rocket.structure.cells.remove(hatch);
                }
                rocket.structure.intakePower = 5;
                launchesAsListed(
                        helper, flight, List.of(new Launch("an intake", stationChip(station), 0, true, Trip.OLD)));
                rocket.structure.intakePower = 0;
                flight.earth.setBlock(pad, OrbitalRegistry.LANDING_PAD.get().defaultBlockState(), 3);
                LandingPadBlockEntity linkedPad = (LandingPadBlockEntity) flight.earth.getBlockEntity(pad);
                linkedPad.linker.setStackInSlot(0, link.copy());
                launchesAsListed(
                        helper,
                        flight,
                        List.of(
                                new Launch("a pad linked to a planet", none, 0, true, Trip.PLANET),
                                new Launch("an automatic trip from a pad", none, 0, false, Trip.OLD)));
                linkedPad.linker.setStackInSlot(0, stationLink.copy());
                launchesAsListed(
                        helper, flight, List.of(new Launch("a pad linked to a station", none, 0, true, Trip.STATION)));
                flight.earth.removeBlock(pad, false);
                List<RocketStructure.Cell> computers = rocket.structure.cells.stream()
                        .filter(cell -> cell == rocket.guidanceCell())
                        .toList();
                park(flight, none);
                rocket.structure.cells.removeAll(computers);
                for (int bits = 0; bits < 16; bits++) {
                    for (int index = 0; index < 4; index++) settings.get(index).set((bits >> index & 1) != 0);
                    rocket.sync(RocketEntity.FLIGHT, 0);
                    rocket.freeLaunch = rocket.guidedFlight = false;
                    rocket.structure.destination = luna.id;
                    RocketLaunch.begin(rocket, flight.crew.getFirst());
                    helper.assertTrue(
                            !rocket.freeLaunch && !rocket.guidedFlight,
                            "A ship without a guidance computer got a new flight");
                }
                rocket.structure.cells.addAll(0, computers);
                for (int index = 0; index < 4; index++) settings.get(index).set(true);
                settings.get(1).set(false);
                park(flight, stationChip(station));
                climb(helper, flight, flight.earth);
                cruise(helper, flight, flight.space, 2000);
                expect(helper, flight.check(flight.space, 2), "Docking");
                flight.save();
                descend(flight, flight.space);
                launchesAsListed(
                        helper,
                        flight,
                        List.of(
                                new Launch("a station to a planet", planetChip(luna), 0, true, Trip.STATION),
                                new Launch("a station to a station", stationChip(other), 0, true, Trip.STATION),
                                new Launch("a station to its planet", stationChip(station), 0, true, Trip.STATION),
                                new Launch("a station without a chip", none, luna.id, true, Trip.MANUAL),
                                new Launch("a station to a gas giant", planetChip(giant), 0, true, Trip.REFUSED),
                                new Launch("an automatic trip from a station", planetChip(luna), 0, false, Trip.OLD)));
            } finally {
                flight.earth.removeBlock(pad, false);
                for (Station made : List.of(station, other, warping, attached)) galaxy.stations.remove(made.id);
                galaxy.satellites.remove(satelliteId);
                galaxy.planets.remove(giant.id);
                galaxy.setDirty();
            }
        } finally {
            for (int index = 0; index < settings.size(); index++)
                settings.get(index).set(old.get(index));
        }
        helper.succeed();
    }

    private static float dive(Flight flight, Planet body, double speed) {
        RocketEntity rocket = flight.rocket();
        GalaxyData galaxy = GalaxyData.get(flight.server);
        SpaceNavigation ship = rocket.navigation;
        long now = flight.earth.getGameTime();
        Planet center = body.parent < 0 ? body : galaxy.planets.get(body.parent);
        ship.focus = center.id;
        ship.reference = body.id;
        ship.tick = now;
        ship.strain = 0;
        ship.assist = false;
        ship.rcs = true;
        ship.position =
                OrbitalMotion.local(body, center, galaxy, now).add(0, SpaceNavigation.radius(body, false) * .95, 0);
        ship.velocity = new Vec3(0, -speed, 0);
        for (ServerPlayer player : flight.crew) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
        }
        for (int tick = 1; tick <= 100; tick++) {
            boolean there = OrbitalMotion.tick(ship, galaxy, now, OrbitalMotion.Input.NONE, true) != null;
            for (ServerPlayer player : flight.crew) player.invulnerableTime = 0;
            ReentryHazard.tick(rocket, tick, there);
            if (there) break;
        }
        return flight.crew.getFirst().getMaxHealth() - flight.crew.getFirst().getHealth();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 600)
    public static void divingIntoAirCanBurnTheCrew(GameTestHelper helper) throws Exception {
        var hazards = setting("REENTRY_HAZARDS");
        boolean old = hazards.get();
        helper.assertTrue(!hazards.getDefault(), "Reentry hazards are not off by default");
        try (Flight flight = new Flight(helper, 48)) {
            flight.rocket().enterSpaceFlight(flight.earth);
            expect(helper, flight.check(flight.space, 3), "Reaching space");
            flight.save();
            Field joining = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            joining.setAccessible(true);
            for (ServerPlayer player : flight.crew) {
                player.setGameMode(GameType.SURVIVAL);
                joining.setInt(player, 0);
                player.hasChangedDimension();
                helper.assertTrue(player.hurt(player.damageSources().onFire(), 1), "The test crew cannot be hurt");
            }
            Planet earth = GalaxyData.get(flight.server).planets.get(GalaxyData.EARTH_ID), luna = luna(flight.server);
            hazards.set(false);
            helper.assertTrue(dive(flight, earth, 100) == 0, "The crew burned while hazards were off");
            hazards.set(true);
            float fast = dive(flight, earth, 100), slower = dive(flight, earth, 60);
            helper.assertTrue(
                    fast > slower && slower > 0 && fast <= 10.01, "A dive cost " + fast + " and " + slower + " health");
            helper.assertTrue(dive(flight, earth, 30) == 0, "A slow entry burned the crew");
            helper.assertTrue(dive(flight, luna, 100) == 0, "A world without air burned the crew");
            flight.rocket().navigation.route = new SpaceNavigation.Route(earth.id, luna.id);
            flight.rocket().navigation.strain = 60;
            ReentryHazard.tick(flight.rocket(), 0, true);
            helper.assertTrue(
                    flight.crew.getFirst().getHealth() == flight.crew.getFirst().getMaxHealth(),
                    "The autopilot burned the crew");
            flight.rocket().navigation.route = null;
            for (ServerPlayer player : flight.crew) {
                player.setHealth(3);
                player.invulnerableTime = 0;
            }
            flight.rocket().navigation.strain = 60;
            ReentryHazard.tick(flight.rocket(), 0, true);
            for (ServerPlayer player : flight.crew)
                helper.assertTrue(
                        player.isAlive() && player.getHealth() == 1,
                        "A weak passenger was left with " + player.getHealth());
            expect(helper, flight.check(flight.space, 3), "The ship after the dives");
        } finally {
            hazards.set(old);
        }
        helper.succeed();
    }

    private static List<CustomPacketPayload> received(ServerPlayer player) {
        EmbeddedChannel channel =
                (EmbeddedChannel) player.connection.getConnection().channel();
        channel.runPendingTasks();
        List<CustomPacketPayload> payloads = new ArrayList<>();
        for (Object sent = channel.readOutbound(); sent != null; sent = channel.readOutbound())
            if (sent instanceof ClientboundCustomPayloadPacket packet) payloads.add(packet.payload());
        return payloads;
    }

    private static List<NearbyShips.Payload> sightings(List<CustomPacketPayload> payloads) {
        return payloads.stream()
                .filter(NearbyShips.Payload.class::isInstance)
                .map(NearbyShips.Payload.class::cast)
                .toList();
    }

    private static long hulls(List<CustomPacketPayload> payloads) {
        return payloads.stream().filter(NearbyShips.Hull.class::isInstance).count();
    }

    @GameTest(template = "empty", batch = "flightSight", timeoutTicks = 600)
    public static void crewsInSpaceSeeEachOther(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 49);
                Flight second = new Flight(helper, 50)) {
            for (Flight flight : List.of(first, second)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                flight.save();
            }
            RocketEntity one = first.rocket(), two = second.rocket();
            List<RocketEntity> both = List.of(one, two);
            alone(List.of(first, second));
            two.navigation.position = one.navigation.position.add(150, 20, -10);
            two.navigation.burning = true;
            two.structure.destination = 4321;
            two.structure.stationId = 8765;
            NearbyShips.Seen seen = NearbyShips.around(one, both).getFirst();
            NearbyShips.Seen back = NearbyShips.around(two, both).getFirst();
            helper.assertTrue(
                    seen.ship() == two.getId()
                            && seen.burning()
                            && seen.offset().distanceTo(new Vec3(150, 20, -10)) < 1e-3
                            && back.ship() == one.getId()
                            && back.offset().distanceTo(new Vec3(-150, -20, 10)) < 1e-3,
                    "The ships see " + seen + " and " + back);
            CompoundTag blocks = NearbyShips.hull(two).blocks();
            helper.assertTrue(
                    RocketStructure.load(blocks).cells.size() == two.structure.cells.size()
                            && !blocks.contains("destination")
                            && !blocks.contains("station_id")
                            && !blocks.contains("block_entities"),
                    "The hull shows " + blocks.getAllKeys());
            ServerPlayer pilot = first.crew.getFirst(), rider = first.crew.getLast();
            received(pilot);
            received(rider);
            NearbyShips.tick(first.server);
            NearbyShips.tick(first.server);
            for (ServerPlayer player : List.of(pilot, rider)) {
                List<CustomPacketPayload> payloads = received(player);
                helper.assertTrue(
                        sightings(payloads).size() == 2
                                && sightings(payloads).getLast().ships().stream()
                                        .anyMatch(ship -> ship.ship() == two.getId())
                                && hulls(payloads) == 1,
                        player.getScoreboardName() + " received " + payloads);
            }
            two.navigation.position = one.navigation.position.add(1000, 0, 0);
            NearbyShips.tick(first.server);
            List<CustomPacketPayload> far = received(pilot);
            helper.assertTrue(
                    sightings(far).size() == 1
                            && sightings(far).getFirst().ships().size() == 1
                            && hulls(far) == 0,
                    "A distant ship was shown as " + far);
            two.navigation.position = one.navigation.position.add(NearbyShips.SIGHT_RANGE + 1, 0, 0);
            NearbyShips.tick(first.server);
            NearbyShips.tick(first.server);
            List<CustomPacketPayload> gone = received(pilot);
            helper.assertTrue(
                    sightings(gone).size() == 1
                            && sightings(gone).getFirst().ships().isEmpty(),
                    "A ship out of sight was shown as " + gone);
            two.navigation.position = one.navigation.position.add(100, 0, 0);
            NearbyShips.tick(first.server);
            helper.assertTrue(hulls(received(pilot)) == 1, "A returning ship has no hull");
            int focus = two.navigation.focus;
            two.navigation.focus = luna(first.server).id;
            helper.assertTrue(NearbyShips.around(one, both).isEmpty(), "A ship in another frame was shown");
            two.navigation.focus = focus;
            one.sync(RocketEntity.FLIGHT, 2);
            NearbyShips.tick(first.server);
            NearbyShips.tick(first.server);
            List<CustomPacketPayload> landed = received(pilot);
            helper.assertTrue(
                    sightings(landed).size() == 1
                            && sightings(landed).getFirst().ships().isEmpty(),
                    "A landing crew still sees " + landed);
            one.sync(RocketEntity.FLIGHT, 3);
            List<RocketEntity> crowd = new ArrayList<>();
            for (int index = 0; index < 64; index++) {
                RocketEntity ship = RocketRegistry.ROCKET.get().create(first.space);
                ship.navigation = SpaceNavigation.load(one.navigation.save());
                ship.navigation.position = one.navigation.position.add(10 + 10 * index, 0, 0);
                crowd.add(ship);
            }
            List<NearbyShips.Seen> nearest = NearbyShips.around(one, crowd);
            helper.assertTrue(
                    nearest.size() == NearbyShips.MOST_SHIPS
                            && nearest.getLast().offset().length() < 10 * NearbyShips.MOST_SHIPS + 1,
                    "A crowd was not limited to the nearest ships");
            for (int warm = 0; warm < 50; warm++) for (RocketEntity ship : crowd) NearbyShips.around(ship, crowd);
            long start = System.nanoTime();
            for (int round = 0; round < 20; round++) for (RocketEntity ship : crowd) NearbyShips.around(ship, crowd);
            System.out.println("NEARBY_SHIPS ships=64 microsPerUpdate=" + (System.nanoTime() - start) / 20000);
        }
        helper.succeed();
    }

    private static void alone(List<Flight> flights) {
        List<UUID> own = flights.stream().map(flight -> flight.ship).toList();
        RocketEntity.loaded(flights.getFirst().server)
                .filter(ship -> NearbyShips.flies(ship) && !own.contains(ship.getUUID()))
                .toList()
                .forEach(RocketEntity::discard);
    }

    private static double together(GameTestHelper helper, List<Flight> flights, ServerLevel to, int ticks)
            throws Exception {
        double closest = Double.MAX_VALUE;
        for (int tick = 0; tick < ticks; tick++) {
            for (Flight flight : flights) {
                if (flight.rocket().flight() != 3) continue;
                LegacyFlight.tick(flight.rocket(), flight.space);
                if (flight.index().approaches.active(flight.ship)
                        && !flight.index().approaches.loaded(flight.ship))
                    helper.assertTrue(load(flight, to), "The place was not loaded");
            }
            for (Flight one : flights)
                for (Flight two : flights)
                    if (one != two
                            && one.rocket().flight() == 3
                            && two.rocket().flight() == 3
                            && one.rocket().navigation.focus == two.rocket().navigation.focus)
                        closest = Math.min(
                                closest, one.rocket().navigation.position.distanceTo(two.rocket().navigation.position));
        }
        return closest;
    }

    @GameTest(template = "empty", batch = "flightConvoy", timeoutTicks = 2400)
    public static void convoyKeepsApartOnEveryWayAroundThePlanet(GameTestHelper helper) throws Exception {
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldDocking = docking.get(), oldFuel = fuel.get();
        StringBuilder report = new StringBuilder();
        boolean apart = true, arrived = true;
        try {
            for (int place = 0; place < 4; place++)
                try (Flight first = new Flight(helper, 100 + place * 3);
                        Flight second = new Flight(helper, 101 + place * 3);
                        Flight third = new Flight(helper, 102 + place * 3)) {
                    List<Flight> convoy = List.of(first, second, third);
                    GalaxyData galaxy = GalaxyData.get(first.server);
                    List<Station> ring = new ArrayList<>();
                    for (int index = 0; index < 8; index++)
                        ring.add(station(first, 15200000 + place * 80000 + index * 10000, 0, 40, 80));
                    fuel.set(false);
                    free.set(false);
                    docking.set(true);
                    try {
                        for (Flight flight : convoy) park(flight, stationChip(ring.get(place * 2)));
                        for (Flight flight : convoy) climb(helper, flight, flight.earth);
                        alone(convoy);
                        double closest = together(helper, convoy, first.space, 900);
                        long docked = convoy.stream()
                                .filter(flight -> flight.rocket().flight() == 2)
                                .count();
                        report.append(place)
                                .append(": ")
                                .append(closest)
                                .append(", docked ")
                                .append(docked)
                                .append("; ");
                        apart &= closest > NearbyShips.BERTH * .6;
                        arrived &= docked == 3;
                    } finally {
                        for (Station station : ring) galaxy.stations.remove(station.id);
                        galaxy.setDirty();
                    }
                }
        } finally {
            docking.set(oldDocking);
            fuel.set(oldFuel);
        }
        helper.assertTrue(apart, "Ships of a convoy came too close: " + report);
        helper.assertTrue(arrived, "Ships of a convoy did not dock: " + report);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightConvoy", timeoutTicks = 2400)
    public static void convoySharesTheStationPads(GameTestHelper helper) throws Exception {
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldDocking = docking.get(), oldFuel = fuel.get();
        try (Flight first = new Flight(helper, 51);
                Flight second = new Flight(helper, 52);
                Flight third = new Flight(helper, 53)) {
            List<Flight> convoy = List.of(first, second, third);
            GalaxyData galaxy = GalaxyData.get(first.server);
            Station station = station(first, 15170000, 0, 40);
            fuel.set(false);
            free.set(false);
            docking.set(true);
            try {
                for (Flight flight : convoy) park(flight, stationChip(station));
                for (Flight flight : convoy) climb(helper, flight, flight.earth);
                alone(convoy);
                helper.assertTrue(
                        convoy.stream()
                                        .map(flight -> flight.rocket().blockPosition())
                                        .distinct()
                                        .count()
                                == 3,
                        "Two ships share a place in space");
                together(helper, convoy, first.space, 5);
                String report = FlightDiagnostics.describe(first.rocket());
                helper.assertTrue(
                        report.contains("autopilot=to_station#" + station.id) && report.contains("ships_in_sight=2"),
                        "The status shows " + report);
                ServerPlayer rider = second.crew.getLast();
                first.server.getPlayerList().remove(rider);
                helper.assertTrue(
                        second.rocket().awaitingCrew.contains(rider.getUUID())
                                && first.check(first.space, 3) == null
                                && third.check(third.space, 3) == null,
                        "A rider leaving changed another ship");
                CompoundTag course = third.rocket().navigation.save();
                helper.assertTrue(
                        third.rocket().navigation.lane.length() > 0
                                && SpaceNavigation.load(course).lane.equals(third.rocket().navigation.lane),
                        "The lane was not saved");
                double closest = together(helper, convoy, first.space, 900);
                helper.assertTrue(
                        closest > NearbyShips.BERTH * .6, "The convoy came within " + closest + " of each other");
                List<Flight> docked = convoy.stream()
                        .filter(flight -> flight.rocket().flight() == 2)
                        .toList();
                List<Flight> left = convoy.stream()
                        .filter(flight -> flight.rocket().flight() == 3)
                        .toList();
                helper.assertTrue(
                        docked.size() == 2
                                && left.size() == 1
                                && Math.abs(docked.getFirst().rocket().getX()
                                                - docked.getLast().rocket().getX())
                                        == 40,
                        docked.size() + " ships docked");
                Flight last = left.getFirst();
                helper.assertTrue(
                        last.rocket().navigation.waited > 0
                                && !last.rocket().navigation.route().returning()
                                && FlightDiagnostics.describe(last.rocket())
                                        .contains("waiting for a free landing site"),
                        "The last ship is not waiting: " + FlightDiagnostics.describe(last.rocket()));
                Flight leaving = docked.getFirst();
                double pad = leaving.rocket().getX();
                leaving.rocket().setPos(pad, leaving.rocket().getY(), 15100000 + 300);
                leaving.save();
                Field clock = MinecraftServer.class.getDeclaredField("tickCount");
                clock.setAccessible(true);
                clock.setInt(first.server, first.server.getTickCount() + 21);
                together(helper, List.of(last), first.space, 100);
                helper.assertTrue(
                        last.rocket().flight() == 2 && last.rocket().getX() == pad,
                        "The last ship did not take the free pad: " + FlightDiagnostics.describe(last.rocket()));
                last.save();
            } finally {
                galaxy.stations.remove(station.id);
                galaxy.setDirty();
            }
        } finally {
            docking.set(oldDocking);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 2400)
    public static void repeatedRestartsKeepEveryShip(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 54);
                Flight second = new Flight(helper, 55);
                Flight third = new Flight(helper, 56)) {
            List<Flight> flights = List.of(first, second, third);
            for (Flight flight : flights) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                flight.rocket().navigation.velocity = new Vec3(flights.indexOf(flight), 2, 3);
            }
            long epoch = first.rocket().seamless.epoch();
            for (int restart = 0; restart < 25; restart++) {
                List<CompoundTag> saved = new ArrayList<>();
                List<BlockPos> places = new ArrayList<>();
                for (Flight flight : flights) {
                    RocketEntity rocket = flight.rocket();
                    saved.add(FlightOwnership.snapshot(rocket));
                    places.add(rocket.blockPosition());
                    rocket.ejectPassengers();
                    rocket.supersede();
                }
                FlightOwnership.replace(new FlightOwnership(first.server));
                first.index().recover();
                for (int index = 0; index < flights.size(); index++) {
                    Flight flight = flights.get(index);
                    RocketEntity rocket = RocketRegistry.ROCKET.get().create(flight.space);
                    rocket.load(saved.get(index));
                    helper.assertTrue(
                            flight.space.addFreshEntity(rocket) && rocket.awaitingCrew.size() == 2,
                            "Restart " + restart + " refused ship " + index);
                    helper.assertTrue(!rocket.holdForCrew(flight.space), "The crew did not return");
                    expect(helper, flight.check(flight.space, 3), "Restart " + restart + " ship " + index);
                    helper.assertTrue(
                            rocket.blockPosition().equals(places.get(index))
                                    && rocket.navigation.velocity.equals(new Vec3(index, 2, 3)),
                            "Restart " + restart + " moved ship " + index);
                }
                for (Flight flight : flights) flight.save();
            }
            helper.assertTrue(first.rocket().seamless.epoch() == epoch, "Restarts counted as transfers");
            helper.assertTrue(
                    FlightSlots.used(first.space, null) >= 3
                            && FlightDiagnostics.summary(first.server).contains("navigating="),
                    "The places in space were lost");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApproach", timeoutTicks = 1200)
    public static void linkedLandingPlaceIsReserved(GameTestHelper helper) throws Exception {
        try (Flight first = new Flight(helper, 57);
                Flight second = new Flight(helper, 58)) {
            Planet luna = luna(first.server);
            ServerLevel moon = PlanetRuntime.create(first.server, luna);
            FlightApproach approaches = first.index().approaches;
            LandingSites landings = first.index().landings;
            double x = first.rocket().launchX + 4096, z = first.rocket().launchZ;
            int now = first.server.getTickCount();
            for (Flight flight : List.of(first, second)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                RocketEntity rocket = flight.rocket();
                rocket.overridePlanet = luna.id;
                rocket.overrideX = x;
                rocket.overrideZ = z;
                head(flight, luna, 1000, 10);
                approaches.ready(rocket, flight.space, null, now);
                helper.assertTrue(
                        approaches.active(flight.ship) && load(flight, moon), "The linked place was not loaded");
                approaches.ready(rocket, flight.space, null, now + 1);
            }
            helper.assertTrue(
                    landings.reserved(first.ship) && !landings.reserved(second.ship),
                    "Both ships reserved one linked place");
            for (Flight flight : List.of(second, first)) {
                flight.rocket().structure.destination = luna.id;
                flight.rocket().transfer(flight.space);
            }
            expect(helper, first.check(moon, 2), "The first ship");
            expect(helper, second.check(second.space, 3), "The second ship");
            helper.assertTrue(
                    first.rocket().getX() == x
                            && first.rocket().getZ() == z
                            && second.rocket().navigation.velocity.equals(Vec3.ZERO)
                            && second.rocket().overridePlanet == luna.id,
                    "The first ship is at " + first.rocket().position());
            first.save();
            first.rocket().setPos(x + 300, first.rocket().getY(), z);
            first.save();
            landings.release(second.ship);
            second.rocket().transfer(second.space);
            expect(helper, second.check(moon, 2), "The second ship after the place was free");
            helper.assertTrue(
                    second.rocket().getX() == x && second.rocket().getZ() == z,
                    "The second ship is at " + second.rocket().position());
            second.save();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightApart", timeoutTicks = 600)
    public static void shipsLaunchedTogetherStartApart(GameTestHelper helper) throws Exception {
        List<Flight> flights = new ArrayList<>();
        try {
            for (int site = 59; site < 67; site++) flights.add(new Flight(helper, site));
            for (Flight flight : flights) {
                flight.rocket().enterSpaceFlight(flight.earth);
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                flight.save();
            }
            List<Vec3> places = flights.stream()
                    .map(flight -> flight.rocket().navigation.position)
                    .toList();
            for (int one = 0; one < places.size(); one++)
                for (int two = 0; two < one; two++) {
                    double gap = places.get(one).distanceTo(places.get(two));
                    helper.assertTrue(
                            gap > NearbyShips.BERTH * .85 && gap < NearbyShips.BERTH * 5,
                            "Ships " + one + " and " + two + " start " + gap + " apart");
                }
        } finally {
            for (Flight flight : flights.reversed()) flight.close();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightLoad", timeoutTicks = 1200)
    public static void fourShipsStaySmallAndFast(GameTestHelper helper) throws Exception {
        List<Flight> flights = new ArrayList<>();
        try {
            for (int site = 67; site < 71; site++) flights.add(new Flight(helper, site));
            for (Flight flight : flights) {
                flight.rocket().enterSpaceFlight(flight.earth);
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                flight.save();
            }
            alone(flights);
            MinecraftServer server = flights.getFirst().server;
            List<Long> times = new ArrayList<>();
            for (int tick = 0; tick < 400; tick++) {
                for (Flight flight : flights)
                    flight.rocket().navigation.velocity = new Vec3(0, 0, tick % 2 == 0 ? 1 : -1);
                long start = System.nanoTime();
                for (Flight flight : flights) LegacyFlight.tick(flight.rocket(), flight.space);
                if (tick % NearbyShips.INTERVAL == 0) NearbyShips.tick(server);
                if (tick >= 100) times.add(System.nanoTime() - start);
            }
            times.sort(null);
            RocketEntity ship = flights.getFirst().rocket();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
            try {
                buffer.writeNbt(ship.navigation.save());
                int own = buffer.readableBytes();
                buffer.clear();
                var ships = flights.stream().map(Flight::rocket).toList();
                NearbyShips.Payload.CODEC.encode(
                        buffer,
                        new NearbyShips.Payload(
                                NearbyShips.around(flights.getFirst().rocket(), ships)));
                int others = buffer.readableBytes();
                int rate = own * 20 + others * 20 / NearbyShips.INTERVAL;
                System.out.println("FLIGHT_LOAD ships=4 medianMicros=" + times.get(times.size() / 2) / 1000
                        + " p95Micros=" + times.get(times.size() * 95 / 100) / 1000 + " navigationBytes=" + own
                        + " sightBytes=" + others + " bytesPerSecond=" + rate);
                helper.assertTrue(rate < 32 * 1024, "A rider receives " + rate + " bytes each second");
            } finally {
                buffer.release();
            }
        } finally {
            for (Flight flight : flights.reversed()) flight.close();
        }
        helper.succeed();
    }

    private static void restart(GameTestHelper helper, List<Flight> flights) throws Exception {
        List<CompoundTag> saved = new ArrayList<>();
        List<ServerLevel> levels = new ArrayList<>();
        for (Flight flight : flights) {
            RocketEntity rocket = flight.rocket();
            saved.add(FlightOwnership.snapshot(rocket));
            levels.add((ServerLevel) rocket.level());
            rocket.ejectPassengers();
            rocket.supersede();
        }
        FlightOwnership.replace(new FlightOwnership(flights.getFirst().server));
        flights.getFirst().index().recover();
        for (int index = 0; index < flights.size(); index++) {
            RocketEntity rocket = RocketRegistry.ROCKET.get().create(levels.get(index));
            rocket.load(saved.get(index));
            helper.assertTrue(levels.get(index).addFreshEntity(rocket), "The restart refused ship " + index);
            helper.assertTrue(!rocket.holdForCrew(levels.get(index)), "The crew of ship " + index + " did not return");
        }
    }

    @GameTest(template = "empty", batch = "flightOff", timeoutTicks = 2400)
    public static void switchingEverythingOffFinishesShipsInSpace(GameTestHelper helper) throws Exception {
        var seamless = setting("SEAMLESS_CREWED_LAUNCHES");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        var guided = setting("GUIDED_SEAMLESS_FLIGHTS");
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        var fuel = setting("ROCKETS_REQUIRE_FUEL");
        boolean oldGuided = guided.get(), oldDocking = docking.get(), oldFuel = fuel.get();
        try (Flight docks = new Flight(helper, 71);
                Flight lands = new Flight(helper, 72);
                Flight steered = new Flight(helper, 73)) {
            List<Flight> flights = List.of(docks, lands, steered);
            GalaxyData galaxy = GalaxyData.get(docks.server);
            Planet luna = luna(docks.server);
            ServerLevel moon = PlanetRuntime.create(docks.server, luna);
            Station station = station(docks, 15180000, 0);
            fuel.set(false);
            try {
                steered.rocket().enterSpaceFlight(steered.earth);
                steered.save();
                free.set(false);
                guided.set(true);
                docking.set(true);
                park(docks, stationChip(station));
                park(lands, planetChip(luna));
                climb(helper, docks, docks.earth);
                climb(helper, lands, lands.earth);
                for (Flight flight : flights) expect(helper, flight.check(flight.space, 3), "Before switching off");
                for (var each : List.of(seamless, free, guided, docking)) each.set(false);
                restart(helper, flights);
                for (Flight flight : flights) expect(helper, flight.check(flight.space, 3), "After switching off");
                cruise(helper, docks, docks.space, 2000);
                expect(helper, docks.check(docks.space, 2), "The ship going to the station");
                helper.assertTrue(
                        Math.abs(docks.rocket().getX() - 15180000) < 2,
                        "The ship docked at " + docks.rocket().position());
                descend(docks, docks.space);
                expect(helper, docks.check(docks.space, 0), "The docked ship");
                cruise(helper, lands, moon, 3000);
                expect(helper, lands.check(moon, 2), "The ship going to Luna");
                descend(lands, moon);
                expect(helper, lands.check(moon, 0), "The landed ship");
                head(steered, luna, 200, 20);
                cruise(helper, steered, moon, 400);
                expect(helper, steered.check(moon, 2), "The ship flown by hand");
                descend(steered, moon);
                expect(helper, steered.check(moon, 0), "The ship landed by hand");
                lands.save();
                RocketEntity again = lands.rocket();
                again.setGuidanceChip(planetChip(galaxy.planets.get(GalaxyData.EARTH_ID)));
                helper.assertTrue(
                        again.launch(lands.crew.getFirst()) && !again.guidedFlight && !again.freeLaunch,
                        "A new launch still used the seamless flight");
                again.setPos(again.getX(), again.transferHeight, again.getZ());
                LegacyFlight.tick(again, moon);
                expect(helper, lands.check(lands.earth, 2), "The ordinary trip home");
                descend(lands, lands.earth);
                seamless.set(true);
                guided.set(true);
                RocketEntity home = lands.rocket();
                home.setGuidanceChip(planetChip(luna));
                helper.assertTrue(
                        home.launch(lands.crew.getFirst()) && home.guidedFlight,
                        "Switching it on again did not bring the autopilot back");
            } finally {
                galaxy.stations.remove(station.id);
                galaxy.setDirty();
            }
        } finally {
            guided.set(oldGuided);
            docking.set(oldDocking);
            fuel.set(oldFuel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "review_adrift")
    public static void abandonedShipsFlyHomeToTheirLaunchPlanet(GameTestHelper helper) throws Exception {
        for (boolean station : new boolean[] {false, true})
            try (Flight flight = new Flight(helper, station ? 84 : 80)) {
                ServerLevel goal = station ? flight.earth : PlanetRuntime.create(flight.server, luna(flight.server));
                flight.rocket().launchPlanet = station ? GalaxyData.SPACE_ID : luna(flight.server).id;
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                RocketEntity rocket = flight.rocket();
                rocket.ejectPassengers();
                rocket.awaitingCrew.clear();
                for (int tick = 1; tick < RocketEntity.ADRIFT_TICKS; tick++) rocket.holdForCrew(flight.space);
                helper.assertTrue(flight.rocket() == rocket && rocket.flight() == 3, "The ship left at once");
                rocket.holdForCrew(flight.space);
                RocketEntity home = flight.rocket();
                helper.assertTrue(
                        flight.copies() == 1 && home.level() == goal && home.flight() == 2,
                        "The abandoned ship is in " + home.level().dimension().location() + " with flight "
                                + home.flight());
                flight.save();
                helper.assertTrue(
                        flight.disk().dimension().equals(goal.dimension().location()),
                        "The record of the landed ship still names "
                                + flight.disk().dimension());
            }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "review_station_moved")
    public static void stationMovedDuringAscentIsCheckedAgain(GameTestHelper helper) throws Exception {
        var docking = setting("STATION_SEAMLESS_FLIGHTS");
        boolean oldDocking = docking.get();
        try (Flight flight = new Flight(helper, 81)) {
            Station station = station(flight, 15240000, 0);
            docking.set(true);
            try {
                park(flight, stationChip(station));
                RocketEntity rocket = flight.rocket();
                helper.assertTrue(
                        rocket.launch(flight.crew.getFirst()) && rocket.guidedFlight, "The autopilot did not start");
                station.orbitPlanet = Integer.MAX_VALUE;
                rocket.setPos(rocket.getX(), rocket.transferHeight, rocket.getZ());
                LegacyFlight.tick(rocket, flight.earth);
                helper.assertTrue(
                        flight.copies() == 1
                                && flight.rocket().level() == flight.earth
                                && flight.rocket().navigation == null,
                        "The ship left for a station it cannot reach");
            } finally {
                GalaxyData.get(flight.server).stations.remove(station.id);
                GalaxyData.get(flight.server).setDirty();
            }
        } finally {
            docking.set(oldDocking);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "review_pad_removed")
    public static void reservedPadThatWasRemovedIsGivenUp(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 82)) {
            Station station = station(flight, 15270000, 0, 20);
            try {
                LandingSites sites = new LandingSites();
                LandingSites.Site first =
                        sites.reserve(flight.rocket(), flight.space, station, station.x + .5, station.z + .5, 1);
                helper.assertTrue(first != null && first.pad() != null, "No pad was reserved");
                flight.space.setBlock(first.pad(), Blocks.AIR.defaultBlockState(), 2);
                LandingSites.Site second =
                        sites.reserve(flight.rocket(), flight.space, station, station.x + .5, station.z + .5, 2);
                helper.assertTrue(
                        second != null && second.pad() != null && !second.pad().equals(first.pad()),
                        "The ship still heads for the removed pad");
                for (int pad : new int[] {0, 20})
                    flight.space.setBlock(
                            new BlockPos(station.x + pad, 130, station.z), Blocks.AIR.defaultBlockState(), 2);
            } finally {
                GalaxyData.get(flight.server).stations.remove(station.id);
                GalaxyData.get(flight.server).setDirty();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "review_restored_rider")
    public static void restoredShipKeepsItsOtherPassengers(GameTestHelper helper) throws Exception {
        try (Flight flight = new Flight(helper, 83)) {
            RocketEntity source = flight.rocket();
            source.ejectPassengers();
            var pig = EntityType.PIG.create(flight.earth);
            pig.moveTo(source.position());
            flight.earth.addFreshEntity(pig);
            helper.assertTrue(
                    flight.crew.getFirst().startRiding(source, true) && pig.startRiding(source, true),
                    "The passengers could not board");
            helper.assertTrue(FlightOwnership.begin(source, flight.earth) != null, "The transfer did not start");
            FlightOwnership restarted = new FlightOwnership(flight.server);
            source.ejectPassengers();
            pig.discard();
            source.supersede();
            FlightOwnership.replace(restarted);
            restarted.recover();
            RocketEntity restored = flight.rocket();
            restored.tick();
            boolean kept = restored.getPassengers().stream().anyMatch(rider -> rider.getType() == EntityType.PIG);
            for (var rider : List.copyOf(restored.getPassengers()))
                if (rider.getType() == EntityType.PIG) rider.discard();
            helper.assertTrue(
                    flight.copies() == 1 && !restored.isRemoved() && kept,
                    "The restored ship was thrown away or lost its passenger");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "flightCrew", timeoutTicks = 1200)
    public static void shipsInSpaceWaitForTheirCrewOrFlyHome(GameTestHelper helper) throws Exception {
        for (boolean back : new boolean[] {true, false})
            try (Flight flight = new Flight(helper, back ? 74 : 75)) {
                flight.rocket().enterSpaceFlight(flight.earth);
                flight.save();
                expect(helper, flight.check(flight.space, 3), "Reaching space");
                RocketEntity rocket = flight.rocket();
                double x = rocket.launchX, z = rocket.launchZ;
                List<ServerPlayer> crew = List.copyOf(flight.crew);
                rocket.ejectPassengers();
                for (int absent = 0; absent < 2; absent++) rocket.awaitingCrew.add(UUID.randomUUID());
                for (int tick = 0; tick < RocketEntity.CREW_WAIT_TICKS + 100; tick++)
                    helper.assertTrue(rocket.holdForCrew(flight.space), "The ship left without its crew");
                helper.assertTrue(
                        flight.rocket() == rocket
                                && rocket.flight() == 3
                                && rocket.level() == flight.space
                                && rocket.awaitingCrew.size() == 2,
                        "The waiting ship is in flight " + rocket.flight());
                rocket.awaitingCrew.clear();
                for (ServerPlayer player : crew) rocket.awaitingCrew.add(player.getUUID());
                if (back) {
                    helper.assertTrue(!rocket.holdForCrew(flight.space), "The returning crew was not seated");
                    expect(helper, flight.check(flight.space, 3), "The crew came back");
                    continue;
                }
                RocketEntity parked = RocketRegistry.ROCKET.get().create(flight.earth);
                parked.initialize(rocket.structure, BlockPos.containing(x, 100, z));
                parked.setPos(x, 100, z);
                flight.earth.addFreshEntity(parked);
                for (ServerPlayer player : crew) player.teleportTo(flight.earth, 0, 200, 0, 0, 0);
                rocket.holdForCrew(flight.space);
                RocketEntity home = flight.rocket();
                double gap = Math.max(Math.abs(home.getX() - x), Math.abs(home.getZ() - z));
                parked.discard();
                helper.assertTrue(
                        flight.copies() == 1
                                && home.level() == flight.earth
                                && home.flight() == 2
                                && gap >= 2
                                && gap < 40
                                && home.propellant == 700
                                && home.missionCargo.size() == 1,
                        "The empty ship is in " + home.level().dimension().location() + " at " + home.position()
                                + " with flight " + home.flight());
            }
        helper.succeed();
    }
}
