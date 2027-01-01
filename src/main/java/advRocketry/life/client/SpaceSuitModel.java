package advRocketry.life.client;

import advRocketry.Main;
import advRocketry.life.LifeSupportRegistry;
import advRocketry.life.SuitColors;
import advRocketry.processing.ProcessingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;

public final class SpaceSuitModel implements IClientItemExtensions {
    private static final ModelLayerLocation HELMET = layer("helmet");
    private static final ModelLayerLocation CHESTPLATE = layer("chestplate");
    private static final ModelLayerLocation LEGGINGS = layer("leggings");
    private static final ModelLayerLocation BOOTS = layer("boots");
    private final ModelLayerLocation layer;
    private @Nullable HumanoidModel<LivingEntity> model;

    private SpaceSuitModel(ModelLayerLocation layer) {
        this.layer = layer;
    }

    private static ModelLayerLocation layer(String piece) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Main.MODID, "space_suit"), piece);
    }

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new SpaceSuitModel(HELMET), LifeSupportRegistry.HELMET.get());
        event.registerItem(new SpaceSuitModel(CHESTPLATE), LifeSupportRegistry.CHEST.get());
        event.registerItem(new SpaceSuitModel(LEGGINGS), LifeSupportRegistry.LEGS.get());
        event.registerItem(new SpaceSuitModel(BOOTS), LifeSupportRegistry.BOOTS.get());
    }

    public static void definitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HELMET, () -> bake(empty()));
        event.registerLayerDefinition(CHESTPLATE, SpaceSuitModel::chestplate);
        event.registerLayerDefinition(LEGGINGS, SpaceSuitModel::leggings);
        event.registerLayerDefinition(BOOTS, SpaceSuitModel::boots);
    }

    private static MeshDefinition empty() {
        MeshDefinition mesh = new MeshDefinition();
        for (String part : new String[] {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            mesh.getRoot().addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }

    private static LayerDefinition bake(MeshDefinition mesh) {
        return LayerDefinition.create(mesh, 128, 128);
    }

    static void cube(
            CubeListBuilder cubes,
            int u,
            int v,
            float x,
            float y,
            float z,
            float width,
            float height,
            float depth,
            float grow) {
        int w = (int) (width + 0.001F);
        int h = (int) (height + 0.001F);
        int d = (int) (depth + 0.001F);
        float growX = (width - w) / 2.0F;
        float growY = (height - h) / 2.0F;
        float growZ = (depth - d) / 2.0F;
        cubes.texOffs(u, v)
                .addBox(
                        x + growX,
                        y + growY,
                        z + growZ,
                        w,
                        h,
                        d,
                        new CubeDeformation(growX + grow, growY + grow, growZ + grow));
    }

    private static LayerDefinition chestplate() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder body = CubeListBuilder.create();
        cube(body, 36, 32, -4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, 0.4F);
        cube(body, 38, 0, -4.75F, 8.5F, -2.85F, 9.5F, 2.0F, 5.0F, 0.0F);
        cube(body, 72, 13, -4.5F, 9.5F, -4.75F, 4.0F, 3.5F, 2.0F, 0.0F);
        cube(body, 64, 48, -3.0F, 0.5F, 2.3F, 6.0F, 7.5F, 3.0F, 0.0F);
        cube(body, 38, 13, -5.5F, 1.0F, -5.75F, 4.25F, 1.5F, 1.5F, 0.0F);
        cube(body, 16, 72, -7.0F, -2.0F, -5.75F, 1.5F, 4.5F, 3.0F, 0.0F);
        cube(body, 72, 6, -7.0F, -1.9F, -2.75F, 1.5F, 1.5F, 6.5F, 0.0F);
        cube(body, 64, 71, -7.0F, -2.0F, 3.5F, 1.5F, 6.0F, 1.5F, 0.0F);
        cube(body, 48, 13, -5.5F, 2.5F, 3.25F, 3.0F, 1.5F, 1.5F, 0.0F);
        root.addOrReplaceChild("body", body, PartPose.offset(0.0F, 0.0F, 0.0F));
        CubeListBuilder rightArm = CubeListBuilder.create();
        cube(rightArm, 56, 7, -3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.3F);
        cube(rightArm, 70, 68, -3.0F, 6.5F, -2.0F, 4.0F, 2.0F, 4.0F, 0.55F);
        root.addOrReplaceChild("right_arm", rightArm, PartPose.offset(-5.0F, 2.0F, 0.0F));
        CubeListBuilder leftArm = CubeListBuilder.create();
        cube(leftArm, 0, 59, -1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, 0.3F);
        cube(leftArm, 48, 71, -1.0F, 6.5F, -2.0F, 4.0F, 2.0F, 4.0F, 0.55F);
        root.addOrReplaceChild("left_arm", leftArm, PartPose.offset(5.0F, 2.0F, 0.0F));
        return bake(mesh);
    }

    private static LayerDefinition leggings() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        cube(rightLeg, 32, 64, -2.55F, -0.5F, -2.3F, 4.85F, 9.0F, 4.6F, 0.0F);
        cube(rightLeg, 66, 0, -2.75F, 2.0F, -2.55F, 4.5F, 1.5F, 5.0F, 0.0F);
        root.addOrReplaceChild("right_leg", rightLeg, PartPose.offset(-2.0F, 12.0F, 0.0F));
        CubeListBuilder leftLeg = CubeListBuilder.create();
        cube(leftLeg, 16, 59, -2.3F, -0.5F, -2.3F, 4.6F, 9.0F, 4.6F, 0.02F);
        cube(leftLeg, 64, 58, -1.95F, 2.0F, -2.55F, 4.5F, 1.5F, 5.0F, 0.02F);
        root.addOrReplaceChild("left_leg", leftLeg, PartPose.offset(2.0F, 12.0F, 0.0F));
        return bake(mesh);
    }

    private static LayerDefinition boots() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder rightBoot = CubeListBuilder.create();
        cube(rightBoot, 60, 32, -3.1F, 9.2F, -3.1F, 5.4F, 3.1F, 6.0F, 0.0F);
        cube(rightBoot, 48, 64, -3.15F, 8.25F, -3.25F, 5.0F, 1.5F, 6.0F, 0.0F);
        root.addOrReplaceChild("right_leg", rightBoot, PartPose.offset(-2.0F, 12.0F, 0.0F));
        CubeListBuilder leftBoot = CubeListBuilder.create();
        cube(leftBoot, 56, 23, -2.3F, 9.2F, -3.1F, 5.05F, 3.1F, 6.0F, 0.02F);
        cube(leftBoot, 60, 41, -2.1F, 8.25F, -3.25F, 5.0F, 1.5F, 6.0F, 0.02F);
        root.addOrReplaceChild("left_leg", leftBoot, PartPose.offset(2.0F, 12.0F, 0.0F));
        return bake(mesh);
    }

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(
            LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (model == null)
            model = new HumanoidModel<>(
                    Minecraft.getInstance().getEntityModels().bakeLayer(layer));
        return model;
    }

    @Override
    public int getArmorLayerTintColor(
            ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer, int index, int fallback) {
        return layer.dyeable() ? dye(SuitColors.of(stack)) : -1;
    }

    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, layer) -> {
                    if (layer == 0) return -1;
                    SuitColors colors = SuitColors.of(stack);
                    int color = layer == 1 ? colors.primary() : colors.secondary();
                    return color < 0 ? 0 : 0xff000000 | color;
                },
                LifeSupportRegistry.HELMET.get(),
                LifeSupportRegistry.CHEST.get(),
                LifeSupportRegistry.LEGS.get(),
                LifeSupportRegistry.BOOTS.get(),
                ProcessingRegistry.item("jetpack"),
                ProcessingRegistry.item("electric_jetpack"));
    }

    static int dye(SuitColors colors) {
        return colors.primary() < 0 ? 0 : 0xff000000 | colors.primary();
    }
}
