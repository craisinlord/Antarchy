package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MantisModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class MantisRenderer extends GeoEntityRenderer<MantisEntity> {
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("mantis");

    private final BladeStreakLayer<MantisEntity> streaks = BladeStreaks.mantis(this);

    public MantisRenderer(EntityRendererProvider.Context context) {
        super(context, new MantisModel());
        this.shadowRadius = 1.0F;
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("mantis")));
        this.addRenderLayer(this.streaks);
    }

    @Override
    public boolean shouldRender(MantisEntity animatable, Frustum frustum, double x, double y, double z) {
        return this.streaks.isShowing(animatable) || super.shouldRender(animatable, frustum, x, y, z);
    }

    @Override
    protected void applyRotations(MantisEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        double sink = animatable.motion().sink(partialTick);
        if (sink != 0.0D) {
            poseStack.translate(0.0D, sink, 0.0D);
        }
        float yaw = animatable.isPassenger() ? Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot) : rotationYaw;
        super.applyRotations(animatable, poseStack, ageInTicks, yaw, partialTick, nativeScale);
    }

    @Override
    public int getPackedOverlay(MantisEntity animatable, float u, float partialTick) {
        if (animatable.isDeadOrDying()) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(MantisEntity animatable) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(MantisEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, super.getTextureLocation(animatable));
    }

    @Override
    public RenderType getRenderType(MantisEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(MantisEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }
}
