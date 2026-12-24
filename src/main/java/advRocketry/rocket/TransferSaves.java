package advRocketry.rocket;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.IOUtilities;
import org.slf4j.Logger;

public final class TransferSaves {
    private record Transfer(ServerLevel source, ChunkPos departure, RocketEntity rocket) {}

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LOAD_ATTEMPTS = 20;
    private static final List<Transfer> PENDING = new ArrayList<>();

    private TransferSaves() {}

    static void request(ServerLevel source, ChunkPos departure, RocketEntity arrived) {
        PENDING.add(new Transfer(source, departure, arrived));
    }

    public static void flush(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        List<Transfer> transfers = List.copyOf(PENDING);
        clear();
        Set<ServerLevel> levels = new LinkedHashSet<>();
        levels.add(server.overworld());
        for (Transfer transfer : transfers) {
            levels.add(transfer.source);
            levels.add((ServerLevel) transfer.rocket.level());
        }
        for (ServerLevel level : levels) level.getDataStorage().save();
        IOUtilities.waitUntilIOWorkerComplete();
        List<Transfer> saved = transfers.stream()
                .filter(transfer -> !transfer.rocket.isRemoved()
                        && saveEntities((ServerLevel) transfer.rocket.level(), transfer.rocket.chunkPosition()))
                .toList();
        for (Transfer transfer : transfers)
            for (Entity passenger : transfer.rocket.getPassengers())
                if (passenger instanceof ServerPlayer player)
                    server.getPlayerList().save(player);
        if (!server.isDedicatedServer())
            server.storageSource.saveDataTag(
                    server.registryAccess(),
                    server.getWorldData(),
                    server.getPlayerList().getSingleplayerData());
        for (Transfer transfer : saved) saveEntities(transfer.source, transfer.departure);
    }

    private static boolean saveEntities(ServerLevel level, ChunkPos chunk) {
        var entities = level.entityManager;
        for (int attempt = 0; attempt < LOAD_ATTEMPTS; attempt++) {
            if (entities.storeChunkSections(chunk.toLong(), entity -> {})) {
                entities.permanentStorage.flush(true);
                return true;
            }
            entities.permanentStorage.flush(false);
            entities.processPendingLoads();
        }
        LOGGER.error(
                "Could not save entities in chunk {} of {} after a rocket transfer",
                chunk,
                level.dimension().location());
        return false;
    }

    static void clear() {
        PENDING.clear();
    }
}
