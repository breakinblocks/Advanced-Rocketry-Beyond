// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.life.client;

import advRocketry.AdvancedRocketryConfig;
import advRocketry.Main;
import advRocketry.client.effects.ShaderCompatibility;
import advRocketry.life.DevThrusters;
import advRocketry.life.SpaceSuitItem;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renders the original MIT jetpack OBJ when installed in a space suit. */
public final class JetpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "multiblock/jetpack.obj");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/machine/jetpack.png");
    private static final ResourceLocation STARS =
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/machine/dev_thruster.png");
    private static final float NOZZLE_X = .21875f;
    private static final float NOZZLE_Y = .75f;
    private static final float NOZZLE_Z = .390625f;
    private static ObjModel model;

    public JetpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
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
        if (!(chest.getItem() instanceof SpaceSuitItem suit) || suit.countModule(chest, "jetpack") == 0) return;
        if (model == null) model = new ObjModel(MODEL);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        model.renderAll(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, 0, -1);
        thrusters(pose, buffers, player, partialTick, ageInTicks);
        pose.popPose();
    }

    private static void thrusters(
            PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, float partialTick, float age) {
        if (!AdvancedRocketryConfig.devThrusters() || player.isInvisible()) return;
        float strength = DevThrusters.strength(player, partialTick);
        if (strength <= 0) return;
        float time = AdvancedRocketryConfig.reducedMotion() ? 0 : age;
        if (!ShaderCompatibility.shaderPackActive()) {
            flames(buffers.getBuffer(RenderType.endPortal()), pose.last(), strength, time, 0);
            return;
        }
        flames(buffers.getBuffer(RenderType.entityCutoutNoCull(STARS)), pose.last(), strength, time, 0);
        flames(buffers.getBuffer(RenderType.entityTranslucentEmissive(STARS)), pose.last(), strength, time, .004f);
    }

    private static void flames(VertexConsumer vertices, PoseStack.Pose pose, float strength, float time, float grow) {
        float flicker = Mth.sin(time * 2.3f) * .06f;
        float offset = -time * .03f;
        for (int side = -1; side <= 1; side += 2) {
            float length = strength * (1 + side * flicker);
            float x = side * NOZZLE_X;
            float shoulder = NOZZLE_Y + length * .3f;
            flame(vertices, pose, x, NOZZLE_Y, .08f + grow, shoulder, .13f + grow, offset);
            flame(vertices, pose, x, shoulder, .13f + grow, NOZZLE_Y + length, .02f + grow, offset);
        }
    }

    private static void flame(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float x,
            float top,
            float topHalf,
            float bottom,
            float bottomHalf,
            float offset) {
        for (int face = 0; face < 4; face++) {
            corner(vertices, pose, x, top, topHalf, face, 0, offset);
            corner(vertices, pose, x, top, topHalf, face, 1, offset);
            corner(vertices, pose, x, bottom, bottomHalf, face, 1, offset);
            corner(vertices, pose, x, bottom, bottomHalf, face, 0, offset);
        }
    }

    private static void corner(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float x,
            float y,
            float half,
            int face,
            int end,
            float offset) {
        int index = (face + end) % 4;
        float normalX = face == 1 ? 1 : face == 3 ? -1 : 0;
        float normalZ = face == 0 ? -1 : face == 2 ? 1 : 0;
        vertices.addVertex(
                        pose, x + (index == 1 || index == 2 ? half : -half), y, NOZZLE_Z + (index >= 2 ? half : -half))
                .setColor(-1)
                .setUv((face * .31f + x + (end * 2 - 1) * half) * .5f, y * .5f + offset)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, normalX, 0, normalZ);
    }
}
