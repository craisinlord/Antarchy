package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.client.model.NeckDroop;
import com.craisinlord.antarchy.content.entity.king.KingGaze;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KingRenderer extends GeoEntityRenderer<KingEntity, KingRenderer.KingRenderState> {
    private static final float SHADOW_RADIUS = 3.0F * KingModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final double CULL_OUT = 22.0D;
    private static final double CULL_UP = 24.0D;

    private final Map<KingEntity, Stumps> stumps = new WeakHashMap<>();
    private final Map<KingEntity, NeckDroop> droops = new WeakHashMap<>();

    public KingRenderer(EntityRendererProvider.Context context) {
        super(context, new KingModel());
        this.shadowRadius = SHADOW_RADIUS;
        this.withRenderLayer(new GlimmerLayer(this));
        this.withRenderLayer(new KingOpeningLayer(this));
    }

    @Override
    public KingRenderState createRenderState(KingEntity entity, Void relatedObject) {
        return new KingRenderState();
    }

    @Override
    public void addRenderData(KingEntity entity, Void relatedObject, KingRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.clockTime = BossClock.renderTime(partialTick);
        state.opening = entity.openingAt(state.clockTime);
        state.broken = entity.brokenHeads();
        state.glimmer = entity.isGlimmerEcho();
        state.turns = turns(entity, partialTick);
        NeckDroop droop = this.droops.computeIfAbsent(entity, ignored -> new NeckDroop());
        for (KingHead head : KingHead.values()) {
            float sag = droop.sag(head, entity.broken(head), state.clockTime);
            if (sag > 0.0F) {
                state.turns.add(new Turn(head.stumpBone(), -NeckDroop.SPLAY * sag * (float) head.sign(), NeckDroop.PITCH * sag));
            }
        }
        state.stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(state.broken));
        state.stumps.watch(state.broken, state.clockTime);
        state.stumps.smoke(entity, state.clockTime);
    }

    private static List<Turn> turns(KingEntity king, float partialTick) {
        KingGaze gaze = king.gaze();
        gaze.update(king, partialTick);
        double now = gaze.now();
        List<Turn> turns = new ArrayList<>();
        for (KingGaze.Head head : gaze.heads()) {
            double weight = head.weight();
            if (weight <= 0.0D) {
                continue;
            }
            for (int part = 0; part < 4; part++) {
                double fidget = part == 3 ? head.fidgetDegrees(now) : 0.0D;
                double yaw = Math.toRadians(head.yawDegrees(part) + fidget) * weight;
                double pitch = Math.toRadians(head.pitchDegrees(part)) * weight;
                turns.add(new Turn(head.bone(part), (float) yaw, (float) pitch));
            }
            turns.add(new Turn(head.bone(4), 0.0F, (float) (Math.toRadians(head.jawDegrees(now)) * weight)));
        }
        return turns;
    }

    @Override
    public void preRenderPass(RenderPassInfo<KingRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        pass.poseStack().scale(KingModel.RENDER_SCALE, KingModel.RENDER_SCALE, KingModel.RENDER_SCALE);
        KingRenderState state = pass.renderState();
        for (KingHead head : KingHead.values()) {
            if (state.stumps.smokes(head, state.clockTime)) {
                pass.addBonePositionListener(head.pieceBone(), (world, model, local) -> state.stumps.tornAt(head, world));
            }
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<KingRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        KingRenderState state = pass.renderState();
        for (Turn turn : state.turns) {
            snapshots.ifPresent(turn.bone(), bone -> bone.setRotY(bone.getRotY() - turn.yaw()).setRotX(bone.getRotX() - turn.pitch()));
        }
        for (KingHead head : KingHead.values()) {
            if ((state.broken & head.bit()) != 0) {
                snapshots.ifPresent(head.pieceBone(), bone -> bone.skipRender(true).skipChildrenRender(true));
            }
        }
    }

    @Override
    public int getPackedOverlay(KingEntity animatable, Void relatedObject, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0 && !animatable.isDeadOrDying()));
    }

    @Override
    public RenderType getRenderType(KingRenderState state, Identifier texture) {
        return state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
    }

    @Override
    public int getRenderColor(KingEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    protected AABB getBoundingBoxForCulling(KingEntity entity) {
        return entity.getBoundingBox().inflate(CULL_OUT, 0.0D, CULL_OUT).expandTowards(0.0D, CULL_UP, 0.0D);
    }

    protected AABB getBoundingBoxForCulling(KingEntity entity, float partialTick) {
        return this.getBoundingBoxForCulling(entity);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0.0F;
    }

    private static final class GlimmerLayer extends GeoRenderLayer<KingEntity, Void, KingRenderState> {
        private GlimmerLayer(GeoRenderer<KingEntity, Void, KingRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<KingRenderState> pass, SubmitNodeCollector collector) {
            if (pass.willRender() && pass.renderState().glimmer) {
                BoneSubmits.model(pass, collector, RenderTypes.eyes(GlimmerEchoRendering.emissiveTexture("king")), 1, 0xF000F0,
                        OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.emissiveColor());
            }
        }
    }

    private record Turn(String bone, float yaw, float pitch) {
    }

    public static final class KingRenderState extends LivingEntityRenderState {
        KingOpening opening = KingOpening.NONE;
        double clockTime;
        private List<Turn> turns = List.of();
        private Stumps stumps = new Stumps(0);
        private int broken;
        private boolean glimmer;
    }

    private static final class Stumps {
        private final double[] brokeAt = new double[KingHead.values().length];
        private final Vec3[] torn = new Vec3[KingHead.values().length];
        private int known;
        private long smoked = Long.MIN_VALUE;

        private Stumps(int known) {
            this.known = known;
            Arrays.fill(this.brokeAt, Double.NEGATIVE_INFINITY);
        }

        private void watch(int broken, double time) {
            int fresh = broken & ~this.known;
            for (KingHead head : KingHead.values()) {
                if ((fresh & head.bit()) != 0) {
                    this.brokeAt[head.ordinal()] = time;
                    this.torn[head.ordinal()] = null;
                }
            }
            this.known = broken;
        }

        private boolean smokes(KingHead head, double time) {
            double age = time - this.brokeAt[head.ordinal()];
            return age >= 0.0D && age <= STUMP_SMOKE_TICKS;
        }

        private void tornAt(KingHead head, Vec3 world) {
            this.torn[head.ordinal()] = world;
        }

        private void smoke(KingEntity king, double time) {
            long tick = Mth.floor(time);
            if (tick <= this.smoked) {
                return;
            }
            this.smoked = tick;
            Level level = king.level();
            RandomSource random = king.getRandom();
            for (KingHead head : KingHead.values()) {
                Vec3 end = this.torn[head.ordinal()];
                if (end == null || !this.smokes(head, time)) {
                    continue;
                }
                for (int i = 0; i < 2; i++) {
                    level.addParticle(ParticleTypes.LARGE_SMOKE, end.x + random.nextGaussian() * 0.5D, end.y, end.z + random.nextGaussian() * 0.5D,
                            random.nextGaussian() * 0.02D, 0.08D + random.nextDouble() * 0.06D, random.nextGaussian() * 0.02D);
                }
                if (time - this.brokeAt[head.ordinal()] < STUMP_SPARK_TICKS || random.nextInt(6) == 0) {
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(ParticleTypes.CRIT, end.x, end.y, end.z,
                                random.nextGaussian() * 0.35D, random.nextDouble() * 0.45D, random.nextGaussian() * 0.35D);
                    }
                }
            }
        }
    }
}
