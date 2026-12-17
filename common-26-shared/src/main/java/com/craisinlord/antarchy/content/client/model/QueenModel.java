package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.queen.QueenGaze;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;

public class QueenModel extends GeoModel<QueenEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_queen_glimmer_echo", Boolean.class);
    public static final Identifier GEOMETRY = Antarchy.id("queen");
    public static final Identifier ANIMATIONS = Antarchy.id("queen");
    public static final Identifier TEXTURE = Antarchy.id("textures/entity/queen/queen.png");
    public static final Identifier EMISSIVE_TEXTURE = Antarchy.id("textures/entity/queen/queen_emissive.png");
    public static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("queen");
    public static final Identifier GLIMMER_EMISSIVE_TEXTURE = GlimmerEchoRendering.emissiveTexture("queen");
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
    public void addAdditionalStateData(QueenEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false) ? GLIMMER_TEXTURE : TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(QueenEntity animatable) {
        return ANIMATIONS;
    }

    public void pose(QueenEntity queen, Collection<GeoBone> bones, BoneSnapshots snapshots, float partialTick) {
        this.blends.computeIfAbsent(queen, ignored -> new QueenBlend()).apply(queen, bones, snapshots, BossClock.renderTime(partialTick));
        this.sways.computeIfAbsent(queen, ignored -> new QueenSway()).apply(queen, snapshots, partialTick);
        look(queen, snapshots, partialTick);
        tuck(queen, snapshots, partialTick);
        this.droop(queen, snapshots, BossClock.renderTime(partialTick));
        this.looks.computeIfAbsent(queen, ignored -> new QueenLookThrough()).apply(queen, snapshots, partialTick);
    }

    private void droop(QueenEntity queen, BoneSnapshots snapshots, double time) {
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
            double share = Math.clamp((time - since[slot]) / DROOP_TICKS, 0.0D, 1.0D);
            float sag = (float) (share * share * (3.0D - 2.0D * share));
            snapshots.ifPresent(head.stumpBone(), bone -> {
                bone.setRotX(bone.getRotX() - DROOP * sag);
                bone.setRotY(bone.getRotY() + SPLAY * sag * (float) head.side());
            });
        }
    }

    private static void tuck(QueenEntity queen, BoneSnapshots snapshots, float partialTick) {
        QueenPose.Lean lean = queen.lean();
        if (lean == null) {
            return;
        }
        float turn = TUCK * (float) lean.share(BossClock.renderTime(partialTick));
        snapshots.ifPresent(QueenHead.RIGHT.stumpBone(), bone -> bone.setRotY(bone.getRotY() + turn));
        snapshots.ifPresent(QueenHead.LEFT.stumpBone(), bone -> bone.setRotY(bone.getRotY() - turn));
    }

    private static void look(QueenEntity queen, BoneSnapshots snapshots, float partialTick) {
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
                snapshots.ifPresent(head.bone(part), bone -> {
                    bone.setRotY(bone.getRotY() - (float) yaw);
                    bone.setRotX(bone.getRotX() - (float) pitch);
                    bone.setRotZ(bone.getRotZ() + (float) tilt);
                });
            }
        }
    }
}
