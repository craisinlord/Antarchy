package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class KingOpeningLayer extends GeoRenderLayer<KingEntity> {
    private static final Set<String> BODY = Set.of("Torso", "R_tight", "R_leg", "R_foot", "L_tight", "L_leg", "L_foot", "Tail", "Tail2", "Tail3", "Tail4");
    private static final ResourceLocation PLAIN = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.16F;
    private static final float PULSE = 0.44F;
    private static final float GOLD_GREEN = 0.74F;
    private static final float GOLD_BLUE = 0.22F;

    KingOpeningLayer(KingRenderer renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, KingEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        double time = BossClock.renderTime(partialTick);
        KingOpening opening = animatable.openingAt(time);
        if (opening == KingOpening.NONE || !opens(opening, bone)) {
            return;
        }
        RenderType glow = RenderType.eyes(PLAIN);
        this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(glow), 0xF000F0, OverlayTexture.NO_OVERLAY, gold(time));
        if (buffer != null) {
            bufferSource.getBuffer(renderType);
        }
    }

    private static boolean opens(KingOpening opening, GeoBone bone) {
        KingHead head = opening.head();
        if (head == null) {
            return BODY.contains(bone.getName());
        }
        for (GeoBone link = bone; link != null; link = link.getParent()) {
            if (link.getName().equals(head.stumpBone())) {
                return true;
            }
        }
        return false;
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
