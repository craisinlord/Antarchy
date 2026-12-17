package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class KingOpeningLayer extends GeoRenderLayer<KingEntity> {
    private static final ResourceLocation PLAIN = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.16F;
    private static final float PULSE = 0.44F;
    private static final float GOLD_GREEN = 0.74F;
    private static final float GOLD_BLUE = 0.22F;

    private static final RenderType GLOW = RenderType.eyes(PLAIN);

    private final List<Lit> lit = new ArrayList<>();
    private KingOpening opening = KingOpening.NONE;
    private double time;

    KingOpeningLayer(KingRenderer renderer) {
        super(renderer);
    }

    @Override
    public void preRender(PoseStack poseStack, KingEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                          MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        this.lit.clear();
        this.time = BossClock.renderTime(partialTick);
        this.opening = animatable.openingAt(this.time);
    }

    @Override
    public void renderForBone(PoseStack poseStack, KingEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (this.opening == KingOpening.NONE || bone.isHidden() || !opens(this.opening, bone)) {
            return;
        }
        PoseStack.Pose pose = poseStack.last();
        this.lit.add(new Lit(bone, new Matrix4f(pose.pose()), new Matrix3f(pose.normal())));
    }

    @Override
    public void render(PoseStack poseStack, KingEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                       MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (this.lit.isEmpty()) {
            return;
        }
        VertexConsumer glow = bufferSource.getBuffer(GLOW);
        int color = gold(this.time);
        PoseStack at = new PoseStack();
        for (Lit bone : this.lit) {
            at.last().pose().set(bone.pose());
            at.last().normal().set(bone.normal());
            this.getRenderer().renderCubesOfBone(at, bone.bone(), glow, 0xF000F0, OverlayTexture.NO_OVERLAY, color);
        }
        this.lit.clear();
    }

    private record Lit(GeoBone bone, Matrix4f pose, Matrix3f normal) {
    }

    private static boolean opens(KingOpening opening, GeoBone bone) {
        if (opening == KingOpening.ALL) {
            for (KingHead head : KingHead.values()) {
                if (under(head, bone)) {
                    return true;
                }
            }
            return false;
        }
        return opening.head() != null && under(opening.head(), bone);
    }

    private static boolean under(KingHead head, GeoBone bone) {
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
