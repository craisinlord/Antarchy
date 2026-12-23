package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.QueenModel;
import com.craisinlord.antarchy.content.client.vfx.ShadowPass;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.queen.QueenCut;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenOpening;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Arrays;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class QueenRenderer extends GeoEntityRenderer<QueenEntity, QueenRenderer.QueenRenderState> {
    private static final float SHADOW_RADIUS = 8.0F * QueenModel.RENDER_SCALE;
    private static final double CULL_OUT = 36.0D;
    private static final double CULL_UP = 28.0D;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final int[] AFTERIMAGE_COLOURS = {0x66FF5F6F, 0x4DFF4D60, 0x33FF3B52, 0x1FFF2944};

    private static final Map<QueenEntity, Throats> THROATS = new WeakHashMap<>();
    private static final double THROAT_DOWN = -0.35D;
    private static final double THROAT_AHEAD = -0.95D;
    private static final double THROAT_NEAR = 5.0D;
    private static final double THROAT_FRESH_TICKS = 2.0D;

    private final QueenModel posed;
    private final Map<QueenEntity, Stumps> stumps = new WeakHashMap<>();

    public QueenRenderer(EntityRendererProvider.Context context) {
        this(context, new QueenModel());
    }

    private QueenRenderer(EntityRendererProvider.Context context, QueenModel model) {
        super(context, model);
        this.posed = model;
        this.shadowRadius = SHADOW_RADIUS;
        this.withRenderLayer(new Afterimage(this));
        this.withRenderLayer(new TemporalContractionGeoLayer<>(this));
        this.withRenderLayer(new Emissive(this));
        this.withRenderLayer(new QueenOpeningLayer(this));
    }

    @Override
    public QueenRenderState createRenderState(QueenEntity entity, Void relatedObject) {
        return new QueenRenderState();
    }

    @Override
    public void extractRenderState(QueenEntity entity, QueenRenderState state, float partialTick) {
        entity.snapFacing();
        super.extractRenderState(entity, state, partialTick);
    }

    @Override
    public void addRenderData(QueenEntity entity, Void relatedObject, QueenRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.queen = entity;
        state.renderTick = partialTick;
        state.clockTime = BossClock.renderTime(partialTick);
        state.opening = entity.openingAt(state.clockTime);
        state.broken = entity.goneHeads();
        state.glimmer = entity.isGlimmerEcho();
        state.cageScale = entity.cageScale();
        QueenCut cut = entity.cut();
        state.cut = cut != null && cut.active(state.clockTime) ? cut : null;
        QueenPose.Lean lean = entity.lean();
        state.lean = lean == null ? 0.0F : (float) -lean.pitch(state.clockTime);
        boolean contracted = RoyalEffectHooks.contractedHolder() != null && entity.hasEffect(RoyalEffectHooks.contractedHolder());
        if (contracted || entity.hasted()) {
            Vec3 moved = new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo);
            state.trail = moved.lengthSqr() < 1.0E-5D ? entity.getDeltaMovement() : moved;
        } else {
            state.trail = Vec3.ZERO;
        }
        state.stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(state.broken));
        state.stumps.watch(state.broken, state.clockTime);
        state.stumps.smoke(entity, state.clockTime);
    }

    @Override
    public void preRenderPass(RenderPassInfo<QueenRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        QueenRenderState state = pass.renderState();
        float scale = QueenModel.RENDER_SCALE * state.cageScale;
        pass.poseStack().scale(scale, scale, scale);
        for (QueenHead head : QueenHead.values()) {
            if (state.stumps.smokes(head, state.clockTime)) {
                pass.addBonePositionListener(head.pieceBone(), (world, model, local) -> state.stumps.tornAt(head, world));
            }
        }
        if (state.queen != null && !ShadowPass.isDrawing()) {
            Throats throats = THROATS.computeIfAbsent(state.queen, ignored -> new Throats());
            throats.time = state.clockTime;
            for (QueenHead head : QueenHead.values()) {
                pass.model().getBone(head.headBone()).ifPresent(bone -> pass.addPerBoneRender(bone, (posed, part, tasks) -> throats.find(posed, head)));
            }
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<QueenRenderState> pass, PoseStack poseStack, float nativeScale) {
        super.applyRotations(pass, poseStack, nativeScale);
        if (pass.renderState().lean != 0.0F) {
            poseStack.last().rotate(Axis.XP.rotation(pass.renderState().lean));
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<QueenRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        QueenRenderState state = pass.renderState();
        if (state.queen != null) {
            this.posed.pose(state.queen, pass.model().boneLookup().get().values(), snapshots, state.renderTick);
        }
        for (QueenHead head : QueenHead.values()) {
            if ((state.broken & head.bit()) != 0) {
                snapshots.ifPresent(head.pieceBone(), bone -> bone.skipRender(true).skipChildrenRender(true));
            }
        }
        if (state.cut != null) {
            PoseStack poseStack = new PoseStack();
            poseStack.last().set(pass.getModelRenderMatrixPose());
            for (GeoBone bone : pass.model().topLevelBones()) {
                hideCut(state.cut, pass.cameraState().pos, poseStack, bone, snapshots);
            }
        }
    }

    private static void hideCut(QueenCut cut, Vec3 camera, PoseStack poseStack, GeoBone bone, BoneSnapshots snapshots) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        Vector3f pivot = poseStack.last().pose().transformPosition(bone.pivotX() / 16.0F, bone.pivotY() / 16.0F, bone.pivotZ() / 16.0F, new Vector3f());
        if (cut.hides(camera.add(pivot.x, pivot.y, pivot.z))) {
            snapshots.get(bone).skipRender(true);
        }
        for (GeoBone child : bone.children()) {
            hideCut(cut, camera, poseStack, child, snapshots);
        }
        poseStack.popPose();
    }

    @Override
    public RenderType getRenderType(QueenRenderState state, Identifier texture) {
        return state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
    }

    @Override
    public int getRenderColor(QueenEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    protected AABB getBoundingBoxForCulling(QueenEntity entity) {
        double scale = entity.cageScale();
        return new AABB(entity.position(), entity.position()).inflate(CULL_OUT * scale, CULL_UP * scale, CULL_OUT * scale);
    }

    protected AABB getBoundingBoxForCulling(QueenEntity entity, float partialTick) {
        return this.getBoundingBoxForCulling(entity);
    }

    @Override
    protected float getShadowRadius(QueenRenderState state) {
        return super.getShadowRadius(state) * state.cageScale;
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0.0F;
    }

    @Nullable
    public static Vec3 throat(QueenHead head, Vec3 near, double time) {
        Vec3 best = null;
        double closest = THROAT_NEAR * THROAT_NEAR;
        for (Throats throats : THROATS.values()) {
            Vec3 at = throats.at[head.ordinal()];
            if (at != null && Math.abs(time - throats.time) < THROAT_FRESH_TICKS && at.distanceToSqr(near) < closest) {
                closest = at.distanceToSqr(near);
                best = at;
            }
        }
        return best;
    }

    private static final class Throats {
        private final Vec3[] at = new Vec3[QueenHead.values().length];
        private double time;

        private void find(RenderPassInfo<QueenRenderState> pass, QueenHead head) {
            if ((pass.renderState().broken & head.bit()) == 0) {
                Vector3f point = pass.poseStack().last().pose().transformPosition(0.0F, (float) THROAT_DOWN, (float) THROAT_AHEAD, new Vector3f());
                this.at[head.ordinal()] = pass.cameraState().pos.add(point.x, point.y, point.z);
            }
        }
    }

    private static final class Emissive extends GeoRenderLayer<QueenEntity, Void, QueenRenderState> {
        private Emissive(GeoRenderer<QueenEntity, Void, QueenRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<QueenRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            boolean glimmer = pass.renderState().glimmer;
            RenderType glow = glimmer ? RenderTypes.eyes(QueenModel.GLIMMER_EMISSIVE_TEXTURE) : RenderTypes.energySwirl(QueenModel.EMISSIVE_TEXTURE, 0.0F, 0.0F);
            BoneSubmits.model(pass, collector, glow, 1, 0xF000F0,
                    OverlayTexture.NO_OVERLAY, glimmer ? GlimmerEchoRendering.emissiveColor() : 0xFFFFFFFF);
        }
    }

    private static final class Afterimage extends GeoRenderLayer<QueenEntity, Void, QueenRenderState> {
        private Afterimage(GeoRenderer<QueenEntity, Void, QueenRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<QueenRenderState> pass, SubmitNodeCollector collector) {
            Vec3 movement = pass.renderState().trail;
            if (!pass.willRender() || movement.lengthSqr() < 1.0E-5D) {
                return;
            }
            RenderType fading = RenderTypes.entityTranslucent(this.getRenderer().getTextureLocation(pass.renderState()));
            PoseStack poseStack = pass.poseStack();
            for (int i = AFTERIMAGE_COLOURS.length - 1; i >= 0; i--) {
                poseStack.pushPose();
                Vec3 offset = movement.scale(-(i + 1) * 3.0D / (QueenModel.RENDER_SCALE * pass.renderState().cageScale));
                poseStack.translate(offset.x, offset.y, offset.z);
                BoneSubmits.model(pass, collector, fading, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, AFTERIMAGE_COLOURS[i]);
                poseStack.popPose();
            }
        }
    }

    public static final class QueenRenderState extends LivingEntityRenderState {
        QueenOpening opening = QueenOpening.NONE;
        double clockTime;
        @Nullable
        private QueenEntity queen;
        @Nullable
        private QueenCut cut;
        private Vec3 trail = Vec3.ZERO;
        private Stumps stumps = new Stumps(0);
        private float renderTick;
        private float cageScale = 1.0F;
        private float lean;
        private int broken;
        private boolean glimmer;
    }

    private static final class Stumps {
        private final double[] brokeAt = new double[QueenHead.values().length];
        private final Vec3[] torn = new Vec3[QueenHead.values().length];
        private int known;
        private long smoked = Long.MIN_VALUE;

        private Stumps(int known) {
            this.known = known;
            Arrays.fill(this.brokeAt, Double.NEGATIVE_INFINITY);
        }

        private void watch(int broken, double time) {
            int fresh = broken & ~this.known;
            for (QueenHead head : QueenHead.values()) {
                if ((fresh & head.bit()) != 0) {
                    this.brokeAt[head.ordinal()] = time;
                    this.torn[head.ordinal()] = null;
                }
            }
            this.known = broken;
        }

        private boolean smokes(QueenHead head, double time) {
            double age = time - this.brokeAt[head.ordinal()];
            return age >= 0.0D && age <= STUMP_SMOKE_TICKS;
        }

        private void tornAt(QueenHead head, Vec3 world) {
            this.torn[head.ordinal()] = world;
        }

        private void smoke(QueenEntity queen, double time) {
            long tick = Mth.floor(time);
            if (tick <= this.smoked) {
                return;
            }
            this.smoked = tick;
            Level level = queen.level();
            RandomSource random = queen.getRandom();
            double up = queen.upsideDown() ? -1.0D : 1.0D;
            for (QueenHead head : QueenHead.values()) {
                Vec3 end = this.torn[head.ordinal()];
                if (end == null || !this.smokes(head, time)) {
                    continue;
                }
                for (int i = 0; i < 2; i++) {
                    level.addParticle(ParticleTypes.LARGE_SMOKE, end.x + random.nextGaussian() * 0.5D, end.y, end.z + random.nextGaussian() * 0.5D,
                            random.nextGaussian() * 0.02D, up * (0.08D + random.nextDouble() * 0.06D), random.nextGaussian() * 0.02D);
                }
                if (time - this.brokeAt[head.ordinal()] < STUMP_SPARK_TICKS || random.nextInt(6) == 0) {
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(ParticleTypes.CRIT, end.x, end.y, end.z,
                                random.nextGaussian() * 0.35D, up * random.nextDouble() * 0.45D, random.nextGaussian() * 0.35D);
                    }
                }
            }
        }
    }
}
