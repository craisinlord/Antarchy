package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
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

final class AlphaMantisOpeningLayer extends GeoRenderLayer<AlphaMantisEntity> {
    private static final Set<String> BODY = Set.of("body", "torso2", "torso", "abdomen", "neck", "head");
    private static final String CLAW = "left_razor";
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.28F;
    private static final float PULSE = 0.62F;
    private static final float GOLD_GREEN = 0.72F;
    private static final float GOLD_BLUE = 0.16F;

    AlphaMantisOpeningLayer(AlphaMantisRenderer renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, AlphaMantisEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        double tick = animatable.actionTick(partialTick);
        MantisAction.Opening opening = animatable.action().openingAt(tick);
        if (opening == MantisAction.Opening.NONE || !glows(opening, bone.getName())) {
            return;
        }
        RenderType glow = RenderType.eyes(this.getRenderer().getTextureLocation(animatable));
        this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(glow), 0xF000F0, OverlayTexture.NO_OVERLAY, gold(tick));
        if (buffer != null) {
            bufferSource.getBuffer(renderType);
        }
    }

    private static boolean glows(MantisAction.Opening opening, String bone) {
        return opening == MantisAction.Opening.CLAW ? CLAW.equals(bone) : BODY.contains(bone);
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
