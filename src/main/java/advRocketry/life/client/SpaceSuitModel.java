package advRocketry.life.client;

import advRocketry.Main;
import advRocketry.life.LifeSupportRegistry;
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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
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

    private static LayerDefinition chestplate() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeDeformation shell = new CubeDeformation(1.0F);
        root.addOrReplaceChild(
                "body",
                CubeListBuilder.create().texOffs(64, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, shell),
                PartPose.ZERO);
        root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create().texOffs(88, 0).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create().texOffs(104, 0).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        return bake(mesh);
    }

    private static LayerDefinition leggings() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeDeformation shell = new CubeDeformation(0.4F);
        root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(64, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.ZERO);
        root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create().texOffs(88, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create().texOffs(104, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        return bake(mesh);
    }

    private static LayerDefinition boots() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        CubeDeformation shell = new CubeDeformation(0.9F);
        root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create().texOffs(64, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create().texOffs(80, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, shell),
                PartPose.offset(1.9F, 12.0F, 0.0F));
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
}
