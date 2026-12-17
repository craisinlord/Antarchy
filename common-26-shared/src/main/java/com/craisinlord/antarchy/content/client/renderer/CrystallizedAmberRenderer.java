package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CrystallizedAmberRenderer implements BlockEntityRenderer<CrystallizedAmberBlockEntity, CrystallizedAmberRenderer.AmberRenderState> {
    private final EntityRenderDispatcher entityRenderer;
    private final ItemModelResolver itemModelResolver;

    public CrystallizedAmberRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.entityRenderer();
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public AmberRenderState createRenderState() {
        return new AmberRenderState();
    }

    @Override
    public void extractRenderState(CrystallizedAmberBlockEntity amber, AmberRenderState state, float partialTick,
                                   Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(amber, state, partialTick, cameraPosition, breakProgress);
        state.entity = null;
        state.item.clear();
        state.specimen = amber.isSpecimen();
        Level level = amber.getLevel();
        if (level == null) {
            return;
        }
        if (state.specimen) {
            this.extractSpecimen(amber, state, level, partialTick);
            return;
        }
        ItemStack contents = amber.contents();
        if (contents.isEmpty()) {
            return;
        }
        long hash = amber.getBlockPos().asLong() * 0x9E3779B97F4A7C15L;
        state.yaw = (hash >>> 40 & 0xFFFF) / 65535.0F * 360.0F;
        state.tilt = ((hash >>> 24 & 0xFF) / 255.0F - 0.5F) * 40.0F;
        Entity entity = amber.displayEntity(level);
        if (entity == null) {
            this.itemModelResolver.updateForTopItem(state.item, contents, ItemDisplayContext.FIXED, level, null, 0);
            return;
        }
        state.scale = 0.6F / Math.max(Math.max(entity.getBbWidth(), entity.getBbHeight()), 0.4F);
        state.x = 0.5D;
        state.y = 0.5D - entity.getBbHeight() * state.scale * 0.5D;
        state.z = 0.5D;
        this.extractEntity(entity, state, partialTick);
    }

    private void extractSpecimen(CrystallizedAmberBlockEntity amber, AmberRenderState state, Level level, float partialTick) {
        if (amber.specimenAnchor(level) != amber) {
            return;
        }
        Entity entity = amber.displayEntity(level);
        BlockPos origin = amber.specimenOrigin();
        if (entity == null || origin == null) {
            return;
        }
        Vec3i size = amber.specimenSize();
        float fit = Math.min(1.0F, Math.min(Math.min(size.getX(), size.getZ()) / Math.max(entity.getBbWidth(), 0.1F), size.getY() / Math.max(entity.getBbHeight(), 0.1F)));
        BlockPos pos = amber.getBlockPos();
        state.yaw = amber.specimenYaw();
        state.scale = fit * 0.92F;
        state.x = origin.getX() + size.getX() / 2.0D - pos.getX();
        state.y = origin.getY() + (size.getY() - entity.getBbHeight() * state.scale) / 2.0D - pos.getY();
        state.z = origin.getZ() + size.getZ() / 2.0D - pos.getZ();
        this.extractEntity(entity, state, partialTick);
    }

    private void extractEntity(Entity entity, AmberRenderState state, float partialTick) {
        entity.tickCount = 0;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = state.yaw;
            living.yBodyRotO = state.yaw;
            living.yHeadRot = state.yaw;
            living.yHeadRotO = state.yaw;
        }
        state.entity = this.entityRenderer.extractEntity(entity, partialTick);
        state.entity.lightCoords = state.lightCoords;
    }

    @Override
    public void submit(AmberRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.entity == null && state.item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        if (state.entity != null) {
            poseStack.translate(state.x, state.y, state.z);
            if (!state.specimen) {
                poseStack.last().rotate(Axis.ZP.rotationDegrees(state.tilt * 0.5F));
                poseStack.last().rotate(Axis.YP.rotationDegrees(state.yaw));
            }
            poseStack.scale(state.scale, state.scale, state.scale);
            this.entityRenderer.submit(state.entity, camera, 0.0D, 0.0D, 0.0D, poseStack, collector);
        } else {
            poseStack.translate(0.5D, 0.5D, 0.5D);
            poseStack.last().rotate(Axis.YP.rotationDegrees(state.yaw));
            poseStack.last().rotate(Axis.XP.rotationDegrees(state.tilt));
            poseStack.scale(0.55F, 0.55F, 0.55F);
            state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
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

    public static class AmberRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public @Nullable EntityRenderState entity;
        public boolean specimen;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float tilt;
        public float scale;
    }
}
