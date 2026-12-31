package advRocketry.rocket.client;

import advRocketry.rocket.RocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ViewArea;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

public final class SectionGridReuse {
    private static final int SEAT_MEMORY = 20;
    private static final int PLACEHOLDER_DISTANCE = 2;

    private static @Nullable ViewArea kept;
    private static int serverDistance;
    private static int sinceSeated = SEAT_MEMORY;

    private SectionGridReuse() {}

    static boolean aboard() {
        return sinceSeated < SEAT_MEMORY;
    }

    static boolean gridInUse(Minecraft client) {
        ViewArea area = client.levelRenderer.viewArea;
        return area != null
                && area.getClass() == ViewArea.class
                && area.getViewDistance() == client.options.getEffectiveRenderDistance();
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (kept != null) abandon(client);
        if (client.player != null && client.player.getRootVehicle() instanceof RocketEntity) sinceSeated = 0;
        else if (sinceSeated < SEAT_MEMORY) sinceSeated++;
    }

    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        sinceSeated = SEAT_MEMORY;
    }

    public static void unload(LevelEvent.Unload event) {
        Minecraft client = Minecraft.getInstance();
        if (!aboard() || kept != null || event.getLevel() != client.level || !gridInUse(client)) return;
        kept = client.levelRenderer.viewArea;
        serverDistance = client.options.serverRenderDistance;
        client.levelRenderer.viewArea = null;
        client.options.setServerRenderDistance(PLACEHOLDER_DISTANCE);
    }

    public static void arrived(ClientPlayerNetworkEvent.Clone event) {
        if (kept == null) return;
        Minecraft client = Minecraft.getInstance();
        ViewArea placeholder = client.levelRenderer.viewArea;
        if (placeholder == null || client.level == null || !fits(client, kept, client.level)) {
            abandon(client);
            return;
        }
        ViewArea area = kept;
        kept = null;
        client.options.setServerRenderDistance(serverDistance);
        area.level = client.level;
        for (var section : area.sections) {
            var origin = section.getOrigin();
            section.setNotDirty();
            section.globalBlockEntities.clear();
            section.setOrigin(origin.getX(), origin.getY(), origin.getZ());
        }
        client.levelRenderer.viewArea = area;
        client.levelRenderer.lastViewDistance = area.getViewDistance();
        client.levelRenderer.sectionOcclusionGraph.waitAndReset(area);
        placeholder.releaseAllBuffers();
    }

    private static boolean fits(Minecraft client, ViewArea area, ClientLevel level) {
        int distance = Math.min(
                client.options.renderDistance().get(), serverDistance > 0 ? serverDistance : Integer.MAX_VALUE);
        var height = area.getLevelHeightAccessor();
        return area.getViewDistance() == distance
                && height.getMinSection() == level.getMinSection()
                && height.getSectionsCount() == level.getSectionsCount();
    }

    private static void abandon(Minecraft client) {
        ViewArea area = kept;
        kept = null;
        client.options.setServerRenderDistance(serverDistance);
        if (area != null) area.releaseAllBuffers();
        client.levelRenderer.allChanged();
    }
}
