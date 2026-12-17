package com.craisinlord.antarchy.content.client.model;

import com.google.common.collect.Collections2;
import java.util.Arrays;
import java.util.Collection;
import java.util.WeakHashMap;
import java.util.Map;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.queen.QueenGaze;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class QueenModel extends GeoModel<QueenEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/queen.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/queen.animation.json");
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/queen/queen.png");
    public static final ResourceLocation EMISSIVE_TEXTURE = Antarchy.id("textures/entity/queen/queen_emissive.png");
    public static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("queen");
    public static final ResourceLocation GLIMMER_EMISSIVE_TEXTURE = GlimmerEchoRendering.emissiveTexture("queen");
    public static final float RENDER_SCALE = 2.0F;
    private static final double DROOP_TICKS = 14.0D;
    private static final float DROOP = (float) Math.toRadians(34.0D);
    private static final float SPLAY = (float) Math.toRadians(10.0D);
    private static final float TUCK = (float) Math.toRadians(35.0D);

    private final Map<QueenEntity, QueenBlend> blends = new WeakHashMap<>();
    private final Map<QueenEntity, QueenSway> sways = new WeakHashMap<>();
    private final Map<QueenEntity, QueenLookThrough> looks = new WeakHashMap<>();
    private final Map<QueenEntity, double[]> broke = new WeakHashMap<>();

    @Override
    public ResourceLocation getModelResource(QueenEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(QueenEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(QueenEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(QueenEntity animatable, long instanceId, AnimationState<QueenEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        for (QueenHead head : QueenHead.values()) {
            this.getBone(head.stumpBone()).ifPresent(bone -> bone.setTrackingMatrices(true));
        }
        this.blends.computeIfAbsent(animatable, ignored -> new QueenBlend())
                .apply(animatable, this.geoBones(), BossClock.renderTime((float) state.getPartialTick()));
        this.sways.computeIfAbsent(animatable, ignored -> new QueenSway()).apply(animatable, this, (float) state.getPartialTick());
        this.look(animatable, (float) state.getPartialTick());
        this.tuck(animatable, (float) state.getPartialTick());
        this.droop(animatable, BossClock.renderTime((float) state.getPartialTick()));
        this.looks.computeIfAbsent(animatable, ignored -> new QueenLookThrough()).apply(animatable, this, (float) state.getPartialTick());
        this.getAnimationProcessor().getRegisteredBones().forEach(CoreGeoBone::resetStateChanges);
    }

    private Collection<GeoBone> geoBones() {
        Collection<CoreGeoBone> bones = this.getAnimationProcessor().getRegisteredBones();
        return Collections2.transform(bones, GeoBone.class::cast);
    }

    private void droop(QueenEntity queen, double time) {
        double[] since = this.broke.computeIfAbsent(queen, ignored -> {
            double[] fresh = new double[QueenHead.values().length];
            Arrays.fill(fresh, Double.NaN);
            return fresh;
        });
        for (QueenHead head : QueenHead.values()) {
            int slot = head.ordinal();
            if (!queen.broken(head)) {
                since[slot] = Double.NaN;
                continue;
            }
            if (Double.isNaN(since[slot])) {
                since[slot] = time;
            }
            double share = Mth.clamp((time - since[slot]) / DROOP_TICKS, 0.0D, 1.0D);
            float sag = (float) (share * share * (3.0D - 2.0D * share));
            this.getBone(head.stumpBone()).ifPresent(bone -> {
                bone.setRotX(bone.getRotX() - DROOP * sag);
                bone.setRotY(bone.getRotY() + SPLAY * sag * (float) head.side());
            });
        }
    }

    private void tuck(QueenEntity queen, float partialTick) {
        QueenPose.Lean lean = queen.lean();
        if (lean == null) {
            return;
        }
        float turn = TUCK * (float) lean.share(BossClock.renderTime(partialTick));
        this.getBone(QueenHead.RIGHT.stumpBone()).ifPresent(bone -> bone.setRotY(bone.getRotY() + turn));
        this.getBone(QueenHead.LEFT.stumpBone()).ifPresent(bone -> bone.setRotY(bone.getRotY() - turn));
    }

    private void look(QueenEntity queen, float partialTick) {
        QueenGaze gaze = queen.gaze();
        gaze.update(queen, partialTick);
        for (QueenGaze.Head head : gaze.heads()) {
            double weight = head.weight();
            if (weight <= 0.0D) {
                continue;
            }
            for (int part = 0; part < 4; part++) {
                double yaw = Math.toRadians(head.yawDegrees(part)) * weight;
                double pitch = Math.toRadians(head.pitchDegrees(part)) * weight;
                double tilt = part == 3 ? Math.toRadians(head.tiltDegrees(gaze.now())) * weight : 0.0D;
                this.getBone(head.bone(part)).ifPresent(bone -> {
                    bone.setRotY(bone.getRotY() - (float) yaw);
                    bone.setRotX(bone.getRotX() - (float) pitch);
                    bone.setRotZ(bone.getRotZ() + (float) tilt);
                });
            }
        }
    }
}
