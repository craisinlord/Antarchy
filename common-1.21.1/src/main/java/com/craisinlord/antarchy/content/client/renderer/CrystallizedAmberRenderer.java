package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class CrystallizedAmberRenderer implements BlockEntityRenderer<CrystallizedAmberBlockEntity> {
    public CrystallizedAmberRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CrystallizedAmberBlockEntity amber, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Level level = amber.getLevel();
        if (level == null) {
            return;
        }
        if (amber.isSpecimen()) {
            this.renderSpecimen(amber, level, poseStack, buffer, packedLight);
            return;
        }
        ItemStack contents = amber.contents();
        if (contents.isEmpty()) {
            return;
        }
        long hash = amber.getBlockPos().asLong() * 0x9E3779B97F4A7C15L;
        float yaw = (hash >>> 40 & 0xFFFF) / 65535.0F * 360.0F;
        float tilt = ((hash >>> 24 & 0xFF) / 255.0F - 0.5F) * 40.0F;
        Entity entity = amber.displayEntity(level);
        poseStack.pushPose();
        if (entity != null) {
            float scale = 0.6F / Math.max(Math.max(entity.getBbWidth(), entity.getBbHeight()), 0.4F);
            entity.tickCount = 0;
            if (entity instanceof LivingEntity living) {
                living.yBodyRot = yaw;
                living.yBodyRotO = yaw;
                living.yHeadRot = yaw;
                living.yHeadRotO = yaw;
            }
            poseStack.translate(0.5D, 0.5D - entity.getBbHeight() * scale * 0.5D, 0.5D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(tilt * 0.5F));
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.scale(scale, scale, scale);
            Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0.0D, 0.0D, 0.0D, yaw, 0.0F, poseStack, buffer, packedLight);
        } else {
            poseStack.translate(0.5D, 0.5D, 0.5D);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
            poseStack.scale(0.55F, 0.55F, 0.55F);
            Minecraft.getInstance().getItemRenderer().renderStatic(contents, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, level, 0);
        }
        poseStack.popPose();
    }

    private void renderSpecimen(CrystallizedAmberBlockEntity amber, Level level, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (amber.specimenAnchor(level) != amber) {
            return;
        }
        Entity entity = amber.displayEntity(level);
        BlockPos origin = amber.specimenOrigin();
        if (entity == null || origin == null) {
            return;
        }
        Vec3i size = amber.specimenSize();
        float yaw = amber.specimenYaw();
        float fit = Math.min(1.0F, Math.min(Math.min(size.getX(), size.getZ()) / Math.max(entity.getBbWidth(), 0.1F), size.getY() / Math.max(entity.getBbHeight(), 0.1F)));
        float scale = fit * 0.92F;
        entity.tickCount = 0;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
            living.yHeadRot = yaw;
            living.yHeadRotO = yaw;
        }
        BlockPos pos = amber.getBlockPos();
        double x = origin.getX() + size.getX() / 2.0D - pos.getX();
        double y = origin.getY() + (size.getY() - entity.getBbHeight() * scale) / 2.0D - pos.getY();
        double z = origin.getZ() + size.getZ() / 2.0D - pos.getZ();
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0.0D, 0.0D, 0.0D, yaw, 0.0F, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    public AABB getRenderBoundingBox(CrystallizedAmberBlockEntity amber) {
        BlockPos origin = amber.specimenOrigin();
        if (amber.isSpecimen() && origin != null) {
            Vec3i size = amber.specimenSize();
            return new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + size.getX(), origin.getY() + size.getY(), origin.getZ() + size.getZ());
        }
        return new AABB(amber.getBlockPos());
    }
}
