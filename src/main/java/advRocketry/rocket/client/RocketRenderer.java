// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.rocket.client;

import advRocketry.rocket.RocketAttitude;
import advRocketry.rocket.RocketEntity;
import advRocketry.rocket.RocketStructure;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;

public final class RocketRenderer extends EntityRenderer<RocketEntity> {
    private final BlockRenderDispatcher blocks;
    private final Map<RocketStructure, ModelData[]> modelData = new WeakHashMap<>();

    public RocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public boolean shouldRender(RocketEntity rocket, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(rocket, frustum, x, y, z)) return true;
        return (rocket.enginesActive() || ReentrySound.active(rocket))
                && rocket.shouldRender(x, y, z)
                && frustum.isVisible(rocket.getBoundingBoxForCulling()
                        .expandTowards(0, -10, 0)
                        .inflate(2.5));
    }

    @Override
    public void render(
            RocketEntity rocket, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        var structure = rocket.structure();
        pose.pushPose();
        float tilt = rocket.tilt(partialTick);
        Quaterniondc attitude = rocket.attitude(partialTick);
        if (attitude != null) {
            pose.mulPose(new Quaternionf(attitude));
            pose.mulPose(Axis.XP.rotationDegrees(RocketAttitude.FLAT));
        } else if (tilt > 0) {
            pose.mulPose(Axis.YP.rotationDegrees(-rocket.heading(yaw, tilt)));
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
        }
        pose.translate(-structure.width / 2d, 0, -structure.depth / 2d);
        var data = modelData.computeIfAbsent(structure, ship -> modelData(rocket, ship));
        drawHull(blocks, structure, data, pose, buffers, light);
        RocketExhaust.render(rocket, partialTick, pose, buffers);
        pose.popPose();
        ReentryGlow.render(rocket, partialTick, pose, buffers);
        super.render(rocket, yaw, partialTick, pose, buffers, light);
    }

    static void drawHull(
            BlockRenderDispatcher blocks,
            RocketStructure structure,
            ModelData[] data,
            PoseStack pose,
            MultiBufferSource buffers,
            int light) {
        for (int i = 0; i < structure.cells.size(); i++) {
            var cell = structure.cells.get(i);
            pose.pushPose();
            pose.translate(
                    cell.position().getX(),
                    cell.position().getY(),
                    cell.position().getZ());
            blocks.renderSingleBlock(cell.state(), pose, buffers, light, OverlayTexture.NO_OVERLAY, data[i], null);
            pose.popPose();
        }
    }

    static ModelData[] plain(RocketStructure structure) {
        ModelData[] data = new ModelData[structure.cells.size()];
        Arrays.fill(data, ModelData.EMPTY);
        return data;
    }

    private static ModelData[] modelData(RocketEntity rocket, RocketStructure structure) {
        ModelData[] data = plain(structure);
        if (!(rocket.level() instanceof ClientLevel level)) return data;
        BlockPos origin = rocket.origin();
        for (int i = 0; i < data.length; i++) {
            var cell = structure.cells.get(i);
            if (cell.data().isEmpty() || !(cell.state().getBlock() instanceof EntityBlock block)) continue;
            BlockEntity entity = block.newBlockEntity(origin.offset(cell.position()), cell.state());
            if (entity == null) continue;
            entity.setLevel(level);
            entity.handleUpdateTag(cell.data(), level.registryAccess());
            data[i] = entity.getModelData();
        }
        return data;
    }

    @Override
    public ResourceLocation getTextureLocation(RocketEntity rocket) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
