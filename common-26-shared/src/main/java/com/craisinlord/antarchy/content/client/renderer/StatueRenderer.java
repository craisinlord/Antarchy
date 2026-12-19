package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.StatueBlock;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class StatueRenderer implements BlockEntityRenderer<StatueBlockEntity, StatueRenderer.StatueRenderState> {
    private static final Set<EntityType<?>> WARNED = new HashSet<>();
    private final EntityRenderDispatcher entityRenderer;

    public StatueRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.entityRenderer();
    }

    @Nullable
    public static EntityRenderState extractFrozen(EntityRenderDispatcher dispatcher, Entity entity, StatuePose pose, float bodyYaw, @Nullable Map<String, StatueBones.Bone> bones) {
        pose.applyRotation(entity, bodyYaw);
        EntityRenderState state;
        try {
            state = dispatcher.extractEntity(entity, 1.0F);
        } catch (RuntimeException exception) {
            warnOnce(entity.getType(), exception);
            return null;
        }
        state.nameTag = null;
        state.displayFireAnimation = false;
        state.outlineColor = 0;
        StatueGeckoPoses.track(state, bones);
        return state;
    }

    public static void submitFrozen(EntityRenderDispatcher dispatcher, EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        PoseStack.Pose before = poseStack.last();
        try {
            dispatcher.submit(state, camera, 0.0D, 0.0D, 0.0D, poseStack, StatueStoneCollector.wrap(collector));
        } catch (RuntimeException exception) {
            while (poseStack.last() != before) {
                poseStack.popPose();
            }
            warnOnce(state.entityType, exception);
        }
    }

    private static void warnOnce(EntityType<?> type, RuntimeException exception) {
        if (WARNED.add(type)) {
            Antarchy.LOGGER.warn("Could not render a statue of {}", EntityType.getKey(type), exception);
        }
    }

    @Override
    public StatueRenderState createRenderState() {
        return new StatueRenderState();
    }

    @Override
    public void extractRenderState(StatueBlockEntity blockEntity, StatueRenderState state, float partialTick, Vec3 cameraPosition,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        state.entity = null;
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        Entity entity = blockEntity.getOrCreateClientDisplayEntity(level);
        if (entity == null) {
            return;
        }

        BlockPos pos = blockEntity.getBlockPos();
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.xOld = entity.getX();
        entity.yOld = entity.getY();
        entity.zOld = entity.getZ();
        entity.xo = entity.getX();
        entity.yo = entity.getY();
        entity.zo = entity.getZ();

        state.entity = extractFrozen(this.entityRenderer, entity, blockEntity.pose(), StatueBlock.bodyYaw(blockEntity.getBlockState()), blockEntity.parsedBones());
        if (state.entity != null) {
            state.entity.lightCoords = state.lightCoords;
        }
    }

    @Override
    public void submit(StatueRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.entity == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        submitFrozen(this.entityRenderer, state.entity, poseStack, collector, camera);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return false;
    }

    public AABB getRenderBoundingBox(StatueBlockEntity blockEntity) {
        return blockEntity.renderBounds();
    }

    public static class StatueRenderState extends BlockEntityRenderState {
        public @Nullable EntityRenderState entity;
    }
}
