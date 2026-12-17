package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class KingOpeningLayer extends GeoRenderLayer<KingEntity> {
    private static final Set<String> BODY = Set.of("Torso", "R_tight", "R_leg", "R_foot", "L_tight", "L_leg", "L_foot", "Tail", "Tail2", "Tail3", "Tail4");
    private static final ResourceLocation PLAIN = new ResourceLocation("textures/misc/white.png");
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
        float strength = gold(this.time);
        PoseStack at = new PoseStack();
        for (Lit bone : this.lit) {
            at.last().pose().set(bone.pose());
            at.last().normal().set(bone.normal());
            this.getRenderer().renderCubesOfBone(at, bone.bone(), glow, 0xF000F0, OverlayTexture.NO_OVERLAY,
                    strength, strength * GOLD_GREEN, strength * GOLD_BLUE, 1.0F);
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
        KingHead head = opening.head();
        return head == null ? BODY.contains(bone.getName()) : under(head, bone);
    }

    private static boolean under(KingHead head, GeoBone bone) {
        for (GeoBone link = bone; link != null; link = link.getParent()) {
            if (link.getName().equals(head.stumpBone())) {
                return true;
            }
        }
        return false;
    }

    private static float gold(double tick) {
        double beat = Math.floor((0.5D + 0.5D * Math.sin(tick * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
        return DIMMEST + PULSE * (float) beat;
    }
}
