package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity> {
    private static final float INNER_WIDTH = 0.55F;
    private static final float INNER_HEIGHT = 1.6F;

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(new BroodWombModel());
    }

    public AABB getRenderBoundingBox(BroodWombBlockEntity womb) {
        BlockPos pos = womb.getBlockPos();
        return new AABB(pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D, pos.getX() + 1.25D, pos.getY() + 2.25D, pos.getZ() + 1.25D);
    }

    @Override
    public RenderType getRenderType(BroodWombBlockEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    public void render(BroodWombBlockEntity womb, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        this.renderSilhouette(womb, partialTick, poseStack, bufferSource);
        super.render(womb, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
    }

    private void renderSilhouette(BroodWombBlockEntity womb, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Level level = womb.getLevel();
        if (level == null || womb.phase() == BroodWombBlockEntity.Phase.EMPTY) {
            return;
        }
        Entity entity = womb.displayEntity(level);
        if (entity == null) {
            return;
        }
        float progress = womb.progressFraction();
        float fit = Math.min(INNER_WIDTH / Math.max(entity.getBbWidth(), 0.1F), INNER_HEIGHT / Math.max(entity.getBbHeight(), 0.1F));
        fit = Math.min(fit, 1.0F);
        float growth = Mth.lerp(progress, 0.2F, 1.0F);
        float scale = fit * growth;
        float time = level.getGameTime() + partialTick;
        float bob = womb.phase() == BroodWombBlockEntity.Phase.READY
                ? Mth.sin(time * 0.6F) * 0.015F
                : Mth.sin(time * 0.08F) * 0.02F;
        float yaw = (womb.getBlockPos().hashCode() & 255) * 1.41F;
        int light = LightTexture.pack(progress < 0.25F ? 0 : 2, 0);

        entity.tickCount = 0;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
            living.yHeadRot = yaw;
            living.yHeadRotO = yaw;
        }

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.15D + (INNER_HEIGHT - entity.getBbHeight() * scale) * 0.5D + bob, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0.0D, 0.0D, 0.0D, yaw, 0.0F, poseStack, bufferSource, light);
        poseStack.popPose();
    }
}
