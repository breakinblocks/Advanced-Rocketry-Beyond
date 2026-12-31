package advRocketry.rocket;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

record FlightRecord(
        UUID ship,
        State state,
        long epoch,
        ResourceLocation dimension,
        BlockPos berth,
        List<UUID> crew,
        @Nullable CompoundTag snapshot,
        @Nullable CompoundTag deployment,
        boolean vacant) {
    enum State {
        STABLE,
        PREPARED,
        COMMITTED,
        RETIRED
    }

    static FlightRecord stable(RocketEntity ship) {
        return of(ship, State.STABLE, null, null);
    }

    static FlightRecord of(
            RocketEntity ship, State state, @Nullable CompoundTag snapshot, @Nullable CompoundTag deployment) {
        return new FlightRecord(
                ship.getUUID(),
                state,
                ship.seamless.epoch(),
                key(ship.level()),
                ship.blockPosition(),
                List.copyOf(ship.seatOrder),
                snapshot,
                deployment,
                false);
    }

    FlightRecord retired() {
        return new FlightRecord(ship, State.RETIRED, epoch, dimension, berth, List.of(), null, null, false);
    }

    FlightRecord vacated() {
        return new FlightRecord(ship, state, epoch, dimension, berth, crew, snapshot, deployment, true);
    }

    boolean unsettled() {
        return state == State.PREPARED || state == State.COMMITTED;
    }

    private static ResourceLocation key(Level level) {
        return level.dimension().location();
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("ship", ship);
        tag.putString("state", state.name());
        tag.putLong("epoch", epoch);
        tag.putString("dimension", dimension.toString());
        tag.putLong("berth", berth.asLong());
        ListTag riders = new ListTag();
        for (UUID rider : crew) riders.add(NbtUtils.createUUID(rider));
        tag.put("crew", riders);
        if (snapshot != null) tag.put("snapshot", snapshot);
        if (deployment != null) tag.put("deployment", deployment);
        if (vacant) tag.putBoolean("vacant", true);
        return tag;
    }

    static FlightRecord load(UUID expected, CompoundTag tag) throws IOException {
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        State state = null;
        for (State candidate : State.values()) if (candidate.name().equals(tag.getString("state"))) state = candidate;
        List<UUID> crew = new ArrayList<>();
        for (Tag rider : tag.getList("crew", Tag.TAG_INT_ARRAY)) crew.add(NbtUtils.loadUUID(rider));
        FlightRecord record = new FlightRecord(
                expected,
                state,
                tag.getLong("epoch"),
                dimension,
                BlockPos.of(tag.getLong("berth")),
                crew,
                tag.contains("snapshot", Tag.TAG_COMPOUND) ? tag.getCompound("snapshot") : null,
                tag.contains("deployment", Tag.TAG_COMPOUND) ? tag.getCompound("deployment") : null,
                tag.getBoolean("vacant"));
        if (!tag.hasUUID("ship")
                || !expected.equals(tag.getUUID("ship"))
                || state == null
                || dimension == null
                || record.epoch < 1
                || !tag.contains("berth", Tag.TAG_LONG)
                || record.unsettled() == (record.snapshot == null))
            throw new IOException("flight record contents are not valid");
        return record;
    }
}
