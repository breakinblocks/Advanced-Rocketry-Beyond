package advRocketry.life;

import advRocketry.DataMaps;
import advRocketry.api.HazardProtection;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class SuitLiningItem extends Item {
    public SuitLiningItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        HazardProtection protection = stack.getItemHolder().getData(DataMaps.HAZARD_PROTECTION);
        if (protection == null) return;
        Hazards.describe(protection, tooltip);
        tooltip.add(Component.translatable("message.adv_rocketry.space_suit.install_in_chestpiece"));
    }
}
