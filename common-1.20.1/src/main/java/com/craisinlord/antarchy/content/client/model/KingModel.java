package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.king.KingGaze;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.model.GeoModel;

public class KingModel extends GeoModel<KingEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/king.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/king.animation.json");
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/king/king.png");
    public static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king");
    public static final ResourceLocation GLIMMER_EMISSIVE_TEXTURE = GlimmerEchoRendering.emissiveTexture("king");
    public static final float RENDER_SCALE = 2.0F;

    private final Map<KingEntity, NeckDroop> droops = new WeakHashMap<>();

    @Override
    public ResourceLocation getModelResource(KingEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(KingEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(KingEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(KingEntity animatable, long instanceId, AnimationState<KingEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        for (KingHead head : KingHead.values()) {
            this.getBone(head.stumpBone()).ifPresent(bone -> bone.setTrackingMatrices(true));
        }
        this.look(animatable, (float) state.getPartialTick());
        this.droop(animatable, BossClock.renderTime((float) state.getPartialTick()));
        this.getAnimationProcessor().getRegisteredBones().forEach(CoreGeoBone::resetStateChanges);
    }

    private void droop(KingEntity king, double time) {
        NeckDroop droop = this.droops.computeIfAbsent(king, ignored -> new NeckDroop());
        for (KingHead head : KingHead.values()) {
            float sag = droop.sag(head, king.broken(head), time);
            this.getBone(head.stumpBone()).ifPresent(bone -> {
                bone.setRotX(bone.getRotX() - NeckDroop.PITCH * sag);
                bone.setRotY(bone.getRotY() + NeckDroop.SPLAY * sag * (float) head.sign());
            });
        }
    }

    private void look(KingEntity king, float partialTick) {
        KingGaze gaze = king.gaze();
        gaze.update(king, partialTick);
        double now = gaze.now();
        for (KingGaze.Head head : gaze.heads()) {
            double weight = head.weight();
            if (weight <= 0.0D) {
                continue;
            }
            for (int part = 0; part < 4; part++) {
                double fidget = part == 3 ? head.fidgetDegrees(now) : 0.0D;
                double yaw = Math.toRadians(head.yawDegrees(part) + fidget) * weight;
                double pitch = Math.toRadians(head.pitchDegrees(part)) * weight;
                this.getBone(head.bone(part)).ifPresent(bone -> {
                    bone.setRotY(bone.getRotY() - (float) yaw);
                    bone.setRotX(bone.getRotX() - (float) pitch);
                });
            }
            double jaw = Math.toRadians(head.jawDegrees(now)) * weight;
            this.getBone(head.bone(4)).ifPresent(bone -> bone.setRotX(bone.getRotX() - (float) jaw));
        }
    }
}
