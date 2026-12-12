package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.ToreterrorModel;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class ToreterrorRenderer extends GeoEntityRenderer<ToreterrorEntity> {
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("toreterror");
    private static final ResourceLocation[] CRACKED_TEXTURES = {
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_1.png"),
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_2.png"),
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_3.png")
    };

    public ToreterrorRenderer(EntityRendererProvider.Context context) {
        super(context, new ToreterrorModel());
        this.shadowRadius = 1.6F;
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("toreterror")));
        this.addRenderLayer(new ToreterrorOpeningLayer(this));
    }

    @Override
    protected void applyRotations(ToreterrorEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        double spin = animatable.action().spinDegrees(animatable.actionTick(partialTick));
        if (spin != 0.0D) {
            poseStack.mulPose(Axis.YN.rotationDegrees((float) (spin % 360.0D)));
        }
    }

    @Override
    public int getPackedOverlay(ToreterrorEntity animatable, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
    }

    @Override
    protected float getDeathMaxRotation(ToreterrorEntity animatable) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(ToreterrorEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, shellTexture(animatable, super.getTextureLocation(animatable)));
    }

    private static ResourceLocation shellTexture(ToreterrorEntity animatable, ResourceLocation whole) {
        int cracks = animatable.isDeadOrDying() ? CRACKED_TEXTURES.length : animatable.stage() - 1;
        return cracks <= 0 ? whole : CRACKED_TEXTURES[cracks - 1];
    }

    @Override
    public RenderType getRenderType(ToreterrorEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(ToreterrorEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }
}
