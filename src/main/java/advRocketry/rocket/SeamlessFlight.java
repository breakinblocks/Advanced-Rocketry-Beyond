package advRocketry.rocket;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

final class SeamlessFlight {
    static final String KEY = "seamless_flight";
    static final String SCHEMA = "schema";
    static final int CURRENT_SCHEMA = 1;
    static final SeamlessFlight ABSENT = new SeamlessFlight(null);

    enum Status {
        ABSENT,
        INACTIVE_WRITER,
        NEWER_SCHEMA,
        MALFORMED
    }

    @Nullable
    private final Tag raw;

    private SeamlessFlight(@Nullable Tag raw) {
        this.raw = raw;
    }

    static SeamlessFlight read(CompoundTag rocket) {
        Tag saved = rocket.get(KEY);
        return saved == null ? ABSENT : new SeamlessFlight(saved.copy());
    }

    void write(CompoundTag rocket) {
        if (raw == null) rocket.remove(KEY);
        else rocket.put(KEY, raw.copy());
    }

    boolean present() {
        return raw != null;
    }

    int schema() {
        return raw instanceof CompoundTag data && data.contains(SCHEMA, Tag.TAG_INT) ? data.getInt(SCHEMA) : 0;
    }

    Status status() {
        if (raw == null) return Status.ABSENT;
        int schema = schema();
        if (schema <= 0) return Status.MALFORMED;
        return schema > CURRENT_SCHEMA ? Status.NEWER_SCHEMA : Status.INACTIVE_WRITER;
    }

    @Nullable
    String reason() {
        return switch (status()) {
            case ABSENT -> null;
            case INACTIVE_WRITER ->
                "saved seamless flight data (schema " + schema() + ") cannot be resumed by this version";
            case NEWER_SCHEMA ->
                "saved seamless flight data (schema " + schema() + ") is newer than supported schema " + CURRENT_SCHEMA;
            case MALFORMED -> "saved seamless flight data has no valid schema version";
        };
    }
}
