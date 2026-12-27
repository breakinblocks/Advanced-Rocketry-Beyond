package advRocketry.space;

import advRocketry.Main;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record DistantTerrainRing(
        ResourceLocation level, int x, int z, int ring, short[] heights, byte[] surfaces, List<Surface> palette)
        implements CustomPacketPayload {
    public static final int RINGS = 4;
    public static final int CELLS = 64;
    public static final int POINTS = CELLS + 1;
    public static final int COUNT = POINTS * POINTS;
    static final int PALETTE_LIMIT = 255;

    public record Surface(int block, int biome) {}

    public static final Type<DistantTerrainRing> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Main.MODID, "distant_terrain"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DistantTerrainRing> CODEC =
            StreamCodec.of(DistantTerrainRing::write, DistantTerrainRing::read);

    public static int spacing(int ring) {
        return 8 << 2 * ring;
    }

    @Override
    public Type<DistantTerrainRing> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buffer, DistantTerrainRing value) {
        buffer.writeResourceLocation(value.level);
        buffer.writeInt(value.x);
        buffer.writeInt(value.z);
        buffer.writeByte(value.ring);
        for (short height : value.heights) buffer.writeShort(height);
        buffer.writeBytes(value.surfaces);
        buffer.writeByte(value.palette.size());
        for (Surface surface : value.palette) {
            buffer.writeVarInt(surface.block);
            buffer.writeVarInt(surface.biome);
        }
    }

    private static DistantTerrainRing read(RegistryFriendlyByteBuf buffer) {
        ResourceLocation level = buffer.readResourceLocation();
        int x = buffer.readInt(), z = buffer.readInt(), ring = buffer.readByte();
        if (ring < 0 || ring >= RINGS) throw new IllegalArgumentException("Unknown terrain ring " + ring);
        short[] heights = new short[COUNT];
        for (int point = 0; point < COUNT; point++) heights[point] = buffer.readShort();
        byte[] surfaces = new byte[COUNT];
        buffer.readBytes(surfaces);
        int size = buffer.readUnsignedByte();
        List<Surface> palette = new ArrayList<>(size);
        for (int entry = 0; entry < size; entry++) palette.add(new Surface(buffer.readVarInt(), buffer.readVarInt()));
        for (byte surface : surfaces)
            if (Byte.toUnsignedInt(surface) >= size)
                throw new IllegalArgumentException("Terrain surface outside its palette");
        return new DistantTerrainRing(level, x, z, ring, heights, surfaces, palette);
    }
}
