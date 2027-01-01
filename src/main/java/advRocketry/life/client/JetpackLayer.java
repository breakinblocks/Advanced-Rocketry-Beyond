// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.life.client;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.Main;
import advRocketry.client.ui.UiTheme;
import advRocketry.life.ElectricJetpackItem;
import advRocketry.life.JetpackBurn;
import advRocketry.life.JetpackControl;
import advRocketry.life.SpaceSuitItem;
import advRocketry.life.SuitColors;
import advRocketry.processing.client.ObjModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renders the original MIT jetpack OBJ when installed in a space suit. */
public final class JetpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "multiblock/jetpack.obj");
    private static final ResourceLocation TEXTURE = texture("jetpack");
    private static final ResourceLocation DYE = texture("jetpack_dye");
    private static final ResourceLocation GLOW = texture("jetpack_glow");
    private static final ResourceLocation GLOW_DYE = texture("jetpack_glow_dye");
    private static final ResourceLocation GLOW_CORE = texture("jetpack_glow_core");
    private static ObjModel model;

    public JetpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/machine/" + name + ".png");
    }

    public static void register(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new JetpackLayer(renderer));
        }
    }

    public static void clearModel() {
        model = null;
    }

    @Override
    public void render(
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack jetpack = SpaceSuitItem.findModule(chest, JetpackControl::jetpack);
        if (jetpack.isEmpty()) return;
        if (model == null) model = new ObjModel(MODEL);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        boolean electric = jetpack.getItem() instanceof ElectricJetpackItem;
        String kind = electric ? "electric" : "fuel";
        SuitColors colors = SuitColors.of(chest);
        housing(kind, pose, buffers, TEXTURE, light, -1);
        int dye = SpaceSuitModel.dye(colors);
        if (dye != 0) housing(kind, pose, buffers, DYE, light, dye);
        if (colors.secondary() < 0) lights(kind, "_glow", pose, buffers, GLOW, -1);
        else {
            int color = 0xff000000 | colors.secondary();
            lights(kind, "_glow", pose, buffers, GLOW_DYE, color);
            lights(kind, "_core", pose, buffers, GLOW_CORE, UiTheme.mix(color, -1, SpaceHelmetLayer.CORE_WHITENESS));
        }
        float strength = player.isInvisible() ? 0 : JetpackBurn.strength(player, partialTick);
        if (strength > 0) {
            if (JetpackBurn.starry(player) && AdvancedRocketryConfig.devThrusters())
                DevFlames.render(pose, buffers, player, strength, ageInTicks);
            else JetExhaust.render(pose, buffers, player, strength, ageInTicks, electric, colors.secondary());
        }
        pose.popPose();
    }

    private static void housing(
            String kind, PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int light, int color) {
        VertexConsumer vertices = buffers.getBuffer(RenderType.armorCutoutNoCull(texture));
        model.renderPart("body", pose, vertices, light, OverlayTexture.NO_OVERLAY, color);
        model.renderPart(kind, pose, vertices, light, OverlayTexture.NO_OVERLAY, color);
    }

    private static void lights(
            String kind, String part, PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int color) {
        VertexConsumer vertices =
                new Unshaded(buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), Unshaded.up(pose.last()));
        model.renderPart("body" + part, pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        model.renderPart(kind + part, pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
    }
}
