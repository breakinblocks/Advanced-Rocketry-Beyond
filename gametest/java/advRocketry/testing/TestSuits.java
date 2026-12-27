package advRocketry.testing;

import advRocketry.Main;
import advRocketry.api.HelmetDisplay;
import advRocketry.api.SuitCapabilities;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Main.MODID)
public final class TestSuits {
    private static final Map<String, ArmorItem.Type> PIECES = Map.of(
            "vacuum_helmet", ArmorItem.Type.HELMET,
            "vacuum_chest", ArmorItem.Type.CHESTPLATE,
            "vacuum_legs", ArmorItem.Type.LEGGINGS,
            "vacuum_boots", ArmorItem.Type.BOOTS,
            "heat_boots", ArmorItem.Type.BOOTS);

    private TestSuits() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("suit_test", path);
    }

    public static ItemStack piece(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id(path)));
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        if (!GameTestHooks.isGametestEnabled()) return;
        PIECES.forEach((piece, type) -> {
            event.register(
                    Registries.ITEM,
                    id(piece),
                    () -> new ArmorItem(ArmorMaterials.LEATHER, type, new Item.Properties()));
        });
    }

    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        if (!GameTestHooks.isGametestEnabled()) return;
        var full = new HelmetDisplay(Set.of(HelmetDisplay.Readout.values()));
        event.registerItem(
                SuitCapabilities.HELMET_DISPLAY,
                (stack, context) -> stack.has(DataComponents.CUSTOM_NAME) ? full : null,
                BuiltInRegistries.ITEM.get(id("vacuum_helmet")));
    }
}
