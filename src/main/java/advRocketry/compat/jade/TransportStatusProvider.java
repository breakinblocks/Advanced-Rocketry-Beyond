package advRocketry.compat.jade;

import advRocketry.Main;
import advRocketry.transport.TransportBlock;
import advRocketry.transport.TransportBlockEntity;
import advRocketry.transport.TransportNetworks;
import advRocketry.transport.TransportTexts;
import advRocketry.util.Texts;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Tooltip snapshots never discover topology or inspect inventories. */
enum TransportStatusProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public ResourceLocation getUid() {
        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "transport_status");
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof TransportBlockEntity pipe)) return;
        data.putInt("nodes", pipe.networkSize);
        data.putInt("channel", pipe.channel);
        data.putInt(
                "moved", accessor.getLevel().getGameTime() - pipe.lastTransferTick <= 20 ? pipe.lastTransferAmount : 0);
        var status = TransportNetworks.knownStatus(pipe);
        if (status == null && !pipe.getBlockState().getValue(TransportBlock.ENDPOINT))
            status = TransportNetworks.Status.NO_SOURCE;
        if (status != null) data.putString("status", TransportTexts.status(status));
        var side = accessor.getSide();
        var config = pipe.side(side);
        data.putInt("side", side.ordinal());
        data.putInt("mode", pipe.modes[side.ordinal()]);
        data.putInt("priority", config.priority);
        data.putBoolean("filter", config.configured);
        data.putBoolean("void", config.disposal && pipe.modes[side.ordinal()] == TransportBlockEntity.INSERT);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        var data = accessor.getServerData();
        if (data.contains("status")) tooltip.add(Component.translatable(data.getString("status")));
        tooltip.add(Texts.translate(
                "jade.adv_rocketry.transport.side",
                TransportTexts.side(Direction.values()[Math.clamp(data.getInt("side"), 0, 5)]),
                TransportTexts.mode(data.getInt("mode"))));
        if (data.getInt("nodes") > 0)
            tooltip.add(Texts.translate(
                    "jade.adv_rocketry.transport.network",
                    data.getInt("nodes"),
                    TransportTexts.channel(data.getInt("channel"))));
        if (data.getInt("moved") > 0)
            tooltip.add(Texts.translate("jade.adv_rocketry.transport.moved", data.getInt("moved")));
        if (data.getInt("priority") != 0)
            tooltip.add(Texts.translate("jade.adv_rocketry.transport.priority", data.getInt("priority")));
        if (data.getBoolean("filter")) tooltip.add(Component.translatable("jade.adv_rocketry.transport.filter"));
        if (data.getBoolean("void")) tooltip.add(Component.translatable("jade.adv_rocketry.transport.void"));
    }
}
