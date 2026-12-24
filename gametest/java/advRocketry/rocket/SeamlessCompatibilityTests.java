package advRocketry.rocket;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.space.GalaxyData;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class SeamlessCompatibilityTests {
    private static ModConfigSpec.BooleanValue setting(String name) throws ReflectiveOperationException {
        Field field = AdvancedRocketryConfig.class.getDeclaredField(name);
        field.setAccessible(true);
        return (ModConfigSpec.BooleanValue) field.get(null);
    }

    private static RocketEntity rocket(GameTestHelper helper) {
        RocketStructure structure = new RocketStructure();
        structure.seats = 1;
        structure.height = 2;
        structure.thrust = 1000;
        structure.capacity = 100000;
        structure.consumption = 3;
        structure.destination = Integer.MAX_VALUE;
        structure.cells.add(new RocketStructure.Cell(
                BlockPos.ZERO,
                RocketRegistry.PARTS.get("guidance_computer").get().defaultBlockState(),
                new CompoundTag()));
        structure.cells.add(new RocketStructure.Cell(
                new BlockPos(0, 1, 0), RocketRegistry.PARTS.get("seat").get().defaultBlockState(), new CompoundTag()));
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(helper.getLevel());
        rocket.initialize(structure, helper.absolutePos(new BlockPos(2, 3, 2)));
        rocket.propellant = 90000;
        rocket.primaryFuelCarry = .37;
        return rocket;
    }

    private static CompoundTag unknownEnvelope(int schema) {
        CompoundTag envelope = new CompoundTag();
        envelope.putInt(SeamlessFlight.SCHEMA, schema);
        envelope.putLong("epoch", Long.MAX_VALUE - 3);
        envelope.putIntArray("future_seats", new int[] {4, 1, 9});
        envelope.putDouble("precise", 1.0000000000000002);
        ListTag nested = new ListTag();
        nested.add(StringTag.valueOf("future"));
        envelope.put("nested", nested);
        return envelope;
    }

    private static CompoundTag save(RocketEntity rocket) {
        return rocket.saveWithoutId(new CompoundTag());
    }

    @GameTest(template = "empty")
    public static void switchCombinationsLeaveLegacyFlightIdentical(GameTestHelper helper)
            throws ReflectiveOperationException {
        var seamless = setting("SEAMLESS_CREWED_LAUNCHES");
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        boolean oldSeamless = seamless.get(), oldFree = free.get();
        try {
            helper.assertTrue(!seamless.getDefault(), "Seamless launches are not off by default");
            for (boolean freeFlight : new boolean[] {false, true}) {
                List<List<CompoundTag>> traces = new ArrayList<>();
                for (boolean enabled : new boolean[] {false, true}) {
                    seamless.set(enabled);
                    free.set(freeFlight);
                    RocketEntity rocket = rocket(helper);
                    var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
                    pilot.startRiding(rocket);
                    helper.assertTrue(
                            rocket.launch(pilot) == freeFlight,
                            "Seamless switch changed admission; seamless=" + enabled + " free=" + freeFlight);
                    List<CompoundTag> trace = new ArrayList<>();
                    for (int tick = 0; tick < 20; tick++) {
                        rocket.tick();
                        CompoundTag state = save(rocket);
                        helper.assertTrue(
                                !state.contains(SeamlessFlight.KEY), "Legacy flight wrote seamless flight data");
                        state.remove("UUID");
                        state.remove("crew");
                        state.remove("seat_order");
                        state.remove("Passengers");
                        trace.add(state);
                    }
                    traces.add(trace);
                    pilot.stopRiding();
                    rocket.discard();
                }
                helper.assertTrue(
                        traces.get(0).equals(traces.get(1)),
                        "Seamless switch changed a legacy trace; free=" + freeFlight);
            }
        } finally {
            seamless.set(oldSeamless);
            free.set(oldFree);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unknownFlightDataSurvivesRepeatedSaves(GameTestHelper helper) {
        List<Tag> samples = List.of(
                unknownEnvelope(1),
                unknownEnvelope(987),
                unknownEnvelope(-4),
                new CompoundTag(),
                StringTag.valueOf("not a compound"));
        for (Tag sample : samples) {
            CompoundTag tag = save(rocket(helper));
            tag.put(SeamlessFlight.KEY, sample.copy());
            for (int cycle = 0; cycle < 3; cycle++) {
                RocketEntity loaded = RocketRegistry.ROCKET.get().create(helper.getLevel());
                loaded.load(tag);
                helper.assertTrue(loaded.seamless.reason() != null, "Unusable flight data has no reported reason");
                RocketEntity moved = RocketRegistry.ROCKET.get().create(helper.getLevel());
                moved.restoreFrom(loaded);
                tag = save(moved);
                helper.assertTrue(sample.equals(tag.get(SeamlessFlight.KEY)), "Flight data changed on save: " + sample);
            }
        }
        CompoundTag legacy = save(rocket(helper));
        RocketEntity loaded = RocketRegistry.ROCKET.get().create(helper.getLevel());
        loaded.load(legacy);
        helper.assertTrue(!loaded.seamless.present() && save(loaded).equals(legacy), "Legacy save changed on reload");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unknownFlightDataSuspendsOnlyItsRocket(GameTestHelper helper)
            throws ReflectiveOperationException {
        var free = setting("EXPERIMENTAL_SPACE_FLIGHT");
        boolean oldFree = free.get();
        var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            free.set(true);
            for (int flight = 0; flight <= 3; flight++) {
                CompoundTag tag = save(rocket(helper));
                tag.putInt("flight", flight);
                tag.putDouble("vertical_speed", .5);
                tag.putInt("transfer_height", 1000);
                if (flight == 3) {
                    var galaxy = GalaxyData.get(helper.getLevel().getServer());
                    SpaceNavigation navigation =
                            SpaceNavigation.launch(galaxy.planets.get(GalaxyData.EARTH_ID), galaxy);
                    navigation.velocity = new Vec3(3, 0, 0);
                    tag.put("space_navigation", navigation.save());
                }
                tag.put(SeamlessFlight.KEY, unknownEnvelope(987));
                RocketEntity rocket = RocketRegistry.ROCKET.get().create(helper.getLevel());
                rocket.load(tag);
                helper.assertTrue(pilot.startRiding(rocket), "Pilot could not board a suspended rocket");
                CompoundTag before = save(rocket);
                rocket.spaceControls(pilot, 1, 1, 1, true);
                helper.assertTrue(!rocket.launch(pilot), "Suspended rocket launched");
                for (int tick = 0; tick < 20; tick++) rocket.tick();
                helper.assertTrue(save(rocket).equals(before), "Suspended rocket changed in flight state " + flight);
                pilot.stopRiding();
                rocket.disassemble(null);
                helper.assertTrue(!rocket.isRemoved(), "Suspended rocket was disassembled");
                rocket.discard();
            }
            RocketEntity ordinary = rocket(helper);
            pilot.startRiding(ordinary);
            helper.assertTrue(ordinary.launch(pilot), "Suspension affected an ordinary rocket");
            ordinary.discard();
        } finally {
            free.set(oldFree);
            pilot.stopRiding();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suspendedFlightSeatsEveryReturningRiderOnlyInFlight(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        List<ServerPlayer> crew = new ArrayList<>();
        try {
            for (int rider = 0; rider < 2; rider++) {
                var cookie = CommonListenerCookie.createInitial(
                        new GameProfile(UUID.randomUUID(), "suspended-" + rider), false);
                var player =
                        new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
                var connection = new Connection(PacketFlow.SERVERBOUND);
                new EmbeddedChannel(connection);
                NetworkRegistry.configureMockConnection(connection);
                server.getPlayerList().placeNewPlayer(connection, player, cookie);
                crew.add(player);
            }
            for (int flight : new int[] {0, 3}) {
                RocketEntity template = rocket(helper);
                template.structure.seats = 2;
                template.structure.cells.add(new RocketStructure.Cell(
                        new BlockPos(0, 2, 0),
                        RocketRegistry.PARTS.get("seat").get().defaultBlockState(),
                        new CompoundTag()));
                CompoundTag tag = save(template);
                tag.putInt("flight", flight);
                tag.put(SeamlessFlight.KEY, unknownEnvelope(987));
                ListTag waiting = new ListTag();
                for (ServerPlayer player : crew) waiting.add(NbtUtils.createUUID(player.getUUID()));
                tag.put("crew", waiting);
                RocketEntity rocket = RocketRegistry.ROCKET.get().create(helper.getLevel());
                rocket.load(tag);
                rocket.tick();
                helper.assertTrue(
                        rocket.getPassengers().size() == (flight == 0 ? 0 : 2),
                        "Wrong suspended crew in flight state " + flight + ": " + rocket.getPassengers());
                rocket.ejectPassengers();
                rocket.discard();
            }
        } finally {
            for (ServerPlayer player : crew) {
                player.stopRiding();
                server.getPlayerList().remove(player);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void diagnosticsExplainSuspensionWithoutChangingTheRocket(GameTestHelper helper) {
        CompoundTag tag = save(rocket(helper));
        tag.put(SeamlessFlight.KEY, unknownEnvelope(987));
        RocketEntity rocket = RocketRegistry.ROCKET.get().create(helper.getLevel());
        rocket.load(tag);
        helper.getLevel().addFreshEntity(rocket);
        CompoundTag before = save(rocket);
        var server = helper.getLevel().getServer();
        String report = FlightDiagnostics.report(server, rocket.getUUID());
        helper.assertTrue(
                report != null
                        && report.contains(rocket.getUUID().toString())
                        && report.contains("phase=landed")
                        && report.contains("schema 987")
                        && FlightDiagnostics.report(server).contains(report),
                "Diagnostics omitted the suspended rocket: " + report);
        helper.assertTrue(save(rocket).equals(before), "Diagnostics changed the rocket");
        rocket.load(before);
        rocket.sync(RocketEntity.FLIGHT, 3);
        helper.assertTrue(
                FlightDiagnostics.describe(rocket).contains("navigation data is missing"),
                "Diagnostics missed absent navigation data");
        rocket.discard();
        helper.succeed();
    }
}
