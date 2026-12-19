package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.client.vfx.ShadowPass;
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
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class KingRenderer extends GeoEntityRenderer<KingEntity, KingRenderer.KingRenderState> {
    private static final float SHADOW_RADIUS = 3.0F * KingModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final double CULL_OUT = 22.0D;
    private static final double CULL_UP = 24.0D;

    private static final Map<KingEntity, Throats> THROATS = new WeakHashMap<>();
    private static final Map<String, KingHead> THROAT_BONES = Map.of("beam_anchor_left", KingHead.FIRE, "beam_anchor_center", KingHead.CROWN, "beam_anchor_right", KingHead.ICE);
    private static final double THROAT_FRESH_TICKS = 2.0D;

    private final KingModel posed;
    private final Map<KingEntity, Stumps> stumps = new WeakHashMap<>();

    public KingRenderer(EntityRendererProvider.Context context) {
        this(context, new KingModel());
    }

    private KingRenderer(EntityRendererProvider.Context context, KingModel model) {
        super(context, model);
        this.posed = model;
        this.shadowRadius = SHADOW_RADIUS;
        this.withRenderLayer(new Emissive(this));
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
        state.king = entity;
        state.renderTick = partialTick;
        state.clockTime = BossClock.renderTime(partialTick);
        state.opening = entity.openingAt(state.clockTime);
        state.broken = entity.brokenHeads();
        state.glimmer = entity.isGlimmerEcho();
        state.flashing = entity.hurtTime > 0 && !entity.isDeadOrDying();
        state.stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(state.broken));
        state.stumps.watch(state.broken, state.clockTime);
        state.stumps.smoke(entity, state.clockTime);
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
        if (state.king != null && !ShadowPass.isDrawing()) {
            Throats throats = THROATS.computeIfAbsent(state.king, ignored -> new Throats());
            throats.time = state.clockTime;
            THROAT_BONES.forEach((name, head) ->
                    pass.model().getBone(name).ifPresent(bone -> pass.addPerBoneRender(bone, (posed, part, tasks) -> throats.find(posed, head))));
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<KingRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        KingRenderState state = pass.renderState();
        if (state.king != null) {
            this.posed.pose(state.king, pass.model().boneLookup().get().values(), snapshots, state.renderTick);
        }
        for (KingHead head : KingHead.values()) {
            if ((state.broken & head.bit()) != 0) {
                snapshots.ifPresent(head.pieceBone(), bone -> bone.skipRender(true).skipChildrenRender(true));
            }
        }
    }

    @Override
    protected int getBlockLightLevel(KingEntity entity, BlockPos pos) {
        return KingLight.around(entity.level(), pos, LightLayer.BLOCK);
    }

    @Override
    protected int getSkyLightLevel(KingEntity entity, BlockPos pos) {
        return KingLight.around(entity.level(), pos, LightLayer.SKY);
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

    private static final class Emissive extends GeoRenderLayer<KingEntity, Void, KingRenderState> {
        private Emissive(GeoRenderer<KingEntity, Void, KingRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<KingRenderState> pass, SubmitNodeCollector collector) {
            KingRenderState state = pass.renderState();
            if (pass.willRender() && !state.glimmer && !state.flashing) {
                BoneSubmits.model(pass, collector, RenderTypes.eyes(KingModel.EMISSIVE_TEXTURE), 1, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        }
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

    @Nullable
    public static Vec3 throat(@Nullable KingEntity king, KingHead head, double time) {
        Throats throats = king == null ? null : THROATS.get(king);
        return throats != null && Math.abs(time - throats.time) < THROAT_FRESH_TICKS ? throats.at[head.ordinal()] : null;
    }

    private static final class Throats {
        private final Vec3[] at = new Vec3[KingHead.values().length];
        private double time;

        private void find(RenderPassInfo<KingRenderState> pass, KingHead head) {
            if ((pass.renderState().broken & head.bit()) == 0) {
                Vector3f point = pass.poseStack().last().pose().transformPosition(new Vector3f());
                this.at[head.ordinal()] = pass.cameraState().pos.add(point.x, point.y, point.z);
            }
        }
    }

    public static final class KingRenderState extends LivingEntityRenderState {
        KingOpening opening = KingOpening.NONE;
        double clockTime;
        @Nullable
        private KingEntity king;
        private float renderTick;
        private Stumps stumps = new Stumps(0);
        private int broken;
        private boolean glimmer;
        private boolean flashing;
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
