package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class HerculesOpeningLayer extends GeoRenderLayer<HerculesBeetleEntity> {
    private static final Set<String> HEAD = Set.of("head", "upper_mandibule", "lower_mandibule");
    private static final String BELLY = "torso";
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.28F;
    private static final float PULSE = 0.62F;
    private static final float GOLD_GREEN = 0.72F;
    private static final float GOLD_BLUE = 0.16F;

    HerculesOpeningLayer(HerculesBeetleRenderer renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, HerculesBeetleEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        double tick = animatable.actionTick(partialTick);
        HerculesAction.Opening opening = animatable.action().openingAt(tick);
        if (opening == HerculesAction.Opening.NONE || !glows(opening, bone.getName())) {
            return;
        }
        RenderType glow = RenderType.eyes(this.getRenderer().getTextureLocation(animatable));
        this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(glow), 0xF000F0, OverlayTexture.NO_OVERLAY, gold(tick));
        if (buffer != null) {
            bufferSource.getBuffer(renderType);
        }
    }

    private static boolean glows(HerculesAction.Opening opening, String bone) {
        return opening == HerculesAction.Opening.HEAD ? HEAD.contains(bone) : BELLY.equals(bone);
    }

    private static int gold(double tick) {
        double beat = Math.floor((0.5D + 0.5D * Math.sin(tick * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
        float strength = DIMMEST + PULSE * (float) beat;
        return FastColor.ARGB32.color(255, channel(strength), channel(strength * GOLD_GREEN), channel(strength * GOLD_BLUE));
    }

    private static int channel(float value) {
        return Mth.clamp((int) (value * 255.0F), 0, 255);
    }
}
