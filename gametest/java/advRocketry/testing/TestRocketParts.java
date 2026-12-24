package advRocketry.testing;

import advRocketry.Main;
import advRocketry.rocket.RocketPartBlock;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Main.MODID)
public final class TestRocketParts {
    public static final ResourceLocation SCRAP_MOTOR = id("scrap_motor");
    public static final ResourceLocation BARE_MOTOR = id("bare_motor");
    public static final ResourceLocation SCRAP_TANK = id("scrap_tank");
    public static final ResourceLocation MOON_GUIDANCE = id("moon_guidance");
    public static final ResourceLocation INNER_GUIDANCE = id("inner_guidance");
    public static final ResourceLocation OUTER_GUIDANCE = id("outer_guidance");
    public static final ResourceLocation LIMITED_BUILDER = id("limited_builder");
    private static final Map<ResourceLocation, RocketPartBlock.Kind> KINDS = Map.of(
            LIMITED_BUILDER, RocketPartBlock.Kind.BUILDER,
            SCRAP_MOTOR, RocketPartBlock.Kind.ENGINE,
            BARE_MOTOR, RocketPartBlock.Kind.ENGINE,
            SCRAP_TANK, RocketPartBlock.Kind.TANK,
            MOON_GUIDANCE, RocketPartBlock.Kind.GUIDANCE,
            INNER_GUIDANCE, RocketPartBlock.Kind.GUIDANCE,
            OUTER_GUIDANCE, RocketPartBlock.Kind.GUIDANCE);

    private TestRocketParts() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("rocket_part_test", path);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        if (!GameTestHooks.isGametestEnabled()) return;
        KINDS.forEach((id, kind) ->
                event.register(Registries.BLOCK, id, () -> new RocketPartBlock(kind, BlockBehaviour.Properties.of())));
    }

    public static RocketPartBlock block(ResourceLocation id) {
        if (BuiltInRegistries.BLOCK.get(id) instanceof RocketPartBlock part) return part;
        throw new IllegalStateException("Test rocket part " + id + " is not registered");
    }
}
