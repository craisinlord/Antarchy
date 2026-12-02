package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.StatueBlock;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class StatueRenderer implements BlockEntityRenderer<StatueBlockEntity> {
    private static final float LARGE_WIDTH = 1.0F;
    private static final float LARGE_HEIGHT = 2.0F;

    public StatueRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void renderFrozen(Entity entity, StatuePose pose, float bodyYaw, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        pose.applyRotation(entity, bodyYaw);
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0.0D, 0.0D, 0.0D, bodyYaw, 1.0F, poseStack, StatueStoneBufferSource.wrap(buffer), packedLight);
        } catch (RuntimeException ignored) {
        } finally {
            StatueGeckoPoses.restoreSharedBones();
        }
    }

    @Override
    public void render(StatueBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        Entity entity = blockEntity.getOrCreateClientDisplayEntity(level);
        if (entity == null) {
            return;
        }

        StatueGeckoPoses.track(entity, blockEntity.bones());
        BlockPos pos = blockEntity.getBlockPos();
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.xOld = entity.getX();
        entity.yOld = entity.getY();
        entity.zOld = entity.getZ();
        entity.xo = entity.getX();
        entity.yo = entity.getY();
        entity.zo = entity.getZ();

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        renderFrozen(entity, blockEntity.pose(), StatueBlock.bodyYaw(blockEntity.getBlockState()), poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(StatueBlockEntity blockEntity) {
        StatuePose pose = blockEntity.pose();
        return pose.width() > LARGE_WIDTH || pose.height() > LARGE_HEIGHT;
    }

    public AABB getRenderBoundingBox(StatueBlockEntity blockEntity) {
        return blockEntity.renderBounds();
    }
}
