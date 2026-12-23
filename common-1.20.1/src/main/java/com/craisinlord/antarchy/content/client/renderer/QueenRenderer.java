package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.QueenModel;
import com.craisinlord.antarchy.content.client.vfx.ShadowPass;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.queen.QueenCut;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class QueenRenderer extends GeoEntityRenderer<QueenEntity> {
    private static final float SHADOW_RADIUS = 8.0F * QueenModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final int[] AFTERIMAGE_COLOURS = {0x66FF5F6F, 0x4DFF4D60, 0x33FF3B52, 0x1FFF2944};

    private static final Map<QueenEntity, Throats> THROATS = new WeakHashMap<>();
    private static final double THROAT_DOWN = -0.35D;
    private static final double THROAT_AHEAD = -0.95D;
    private static final double THROAT_NEAR = 5.0D;
    private static final double THROAT_FRESH_TICKS = 2.0D;

    private final Map<QueenEntity, Stumps> stumps = new WeakHashMap<>();
    @Nullable
    private Throats throats;
    private int broken;
    @Nullable
    private QueenCut cut;
    private Vec3 camera = Vec3.ZERO;

    public QueenRenderer(EntityRendererProvider.Context context) {
        super(context, new QueenModel());
        this.shadowRadius = SHADOW_RADIUS;
        this.addRenderLayer(new Afterimage(this));
        this.addRenderLayer(new TemporalContractionGeoLayer<>(this));
        this.addRenderLayer(new Emissive(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, QueenModel.GLIMMER_EMISSIVE_TEXTURE));
        this.addRenderLayer(new QueenOpeningLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(QueenEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, QueenModel.GLIMMER_TEXTURE, QueenModel.TEXTURE);
    }

    @Override
    public RenderType getRenderType(QueenEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, RenderType.entityCutoutNoCull(texture));
    }

    @Override
    public Color getRenderColor(QueenEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    @Override
    protected float getDeathMaxRotation(QueenEntity animatable) {
        return 0.0F;
    }

    @Override
    public void preRender(PoseStack poseStack, QueenEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            float scale = QueenModel.RENDER_SCALE * animatable.cageScale();
            poseStack.scale(scale, scale, scale);
        }
    }

    @Override
    protected void applyRotations(QueenEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick);
        QueenPose.Lean lean = animatable.lean();
        if (lean != null) {
            poseStack.mulPose(Axis.XP.rotation((float) -lean.pitch(BossClock.renderTime(partialTick))));
        }
    }

    @Override
    public void render(QueenEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        entity.snapFacing();
        this.shadowRadius = SHADOW_RADIUS * entity.cageScale();
        double time = BossClock.renderTime(partialTick);
        QueenCut cut = entity.cut();
        this.broken = entity.goneHeads();
        this.cut = cut != null && cut.active(time) ? cut : null;
        this.camera = this.entityRenderDispatcher.camera.getPosition();
        Stumps stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(this.broken));
        stumps.watch(this.broken, time);
        this.throats = ShadowPass.isDrawing() ? null : THROATS.computeIfAbsent(entity, ignored -> new Throats());
        if (this.throats != null) {
            this.throats.time = time;
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.throats = null;
        this.cut = null;
        stumps.smoke(entity, (QueenModel) this.getGeoModel(), time);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, QueenEntity animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (this.broken != 0) {
            for (QueenHead head : QueenHead.values()) {
                if ((this.broken & head.bit()) != 0 && bone.getName().equals(head.pieceBone())) {
                    return;
                }
            }
        }
        Throats throats = this.throats;
        if (isReRender) {
            this.throats = null;
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        this.throats = throats;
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
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (this.throats != null) {
            for (QueenHead head : QueenHead.values()) {
                if (bone.getName().equals(head.headBone())) {
                    Vector3f at = poseStack.last().pose().transformPosition(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F + (float) THROAT_DOWN,
                            bone.getPivotZ() / 16.0F + (float) THROAT_AHEAD, new Vector3f());
                    RenderSystem.getInverseViewRotationMatrix().transform(at);
                    this.throats.at[head.ordinal()] = this.camera.add(at.x, at.y, at.z);
                }
            }
        }
        if (this.cut != null) {
            Vector3f pivot = poseStack.last().pose().transformPosition(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F, new Vector3f());
            RenderSystem.getInverseViewRotationMatrix().transform(pivot);
            if (this.cut.hides(this.camera.add(pivot.x, pivot.y, pivot.z))) {
                return;
            }
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private static final class Stumps {
        private final double[] brokeAt = new double[QueenHead.values().length];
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
                }
            }
            this.known = broken;
        }

        private void smoke(QueenEntity queen, QueenModel model, double time) {
            long tick = Mth.floor(time);
            if (tick <= this.smoked) {
                return;
            }
            this.smoked = tick;
            Level level = queen.level();
            RandomSource random = queen.getRandom();
            double up = queen.upsideDown() ? -1.0D : 1.0D;
            for (QueenHead head : QueenHead.values()) {
                double age = time - this.brokeAt[head.ordinal()];
                if (age < 0.0D || age > STUMP_SMOKE_TICKS) {
                    continue;
                }
                Vec3 end = tornEnd(model, head);
                if (end == null) {
                    continue;
                }
                for (int i = 0; i < 2; i++) {
                    level.addParticle(ParticleTypes.LARGE_SMOKE, end.x + random.nextGaussian() * 0.5D, end.y, end.z + random.nextGaussian() * 0.5D,
                            random.nextGaussian() * 0.02D, up * (0.08D + random.nextDouble() * 0.06D), random.nextGaussian() * 0.02D);
                }
                if (age < STUMP_SPARK_TICKS || random.nextInt(6) == 0) {
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(ParticleTypes.CRIT, end.x, end.y, end.z,
                                random.nextGaussian() * 0.35D, up * random.nextDouble() * 0.45D, random.nextGaussian() * 0.35D);
                    }
                }
            }
        }

        @Nullable
        private static Vec3 tornEnd(QueenModel model, QueenHead head) {
            GeoBone stump = model.getBone(head.stumpBone()).orElse(null);
            GeoBone piece = model.getBone(head.pieceBone()).orElse(null);
            if (stump == null || piece == null || !stump.isTrackingMatrices()) {
                return null;
            }
            Vector3f end = stump.getWorldSpaceMatrix().transformPosition((piece.getPivotX() - stump.getPivotX()) / 16.0F,
                    (piece.getPivotY() - stump.getPivotY()) / 16.0F, (piece.getPivotZ() - stump.getPivotZ()) / 16.0F, new Vector3f());
            return new Vec3(end.x, end.y, end.z);
        }
    }

    private static final class Emissive extends GeoRenderLayer<QueenEntity> {
        private Emissive(QueenRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, QueenEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable)) {
                return;
            }
            RenderType glow = RenderType.eyes(QueenModel.EMISSIVE_TEXTURE);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static final class Afterimage extends GeoRenderLayer<QueenEntity> {
        private Afterimage(QueenRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, QueenEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            boolean contracted = RoyalEffectHooks.contractedHolder() != null && animatable.hasEffect(RoyalEffectHooks.contractedHolder());
            if (!contracted && !animatable.hasted()) {
                return;
            }
            Vec3 movement = new Vec3(animatable.getX() - animatable.xo, animatable.getY() - animatable.yo, animatable.getZ() - animatable.zo);
            if (movement.lengthSqr() < 1.0E-5D) {
                movement = animatable.getDeltaMovement();
            }
            if (movement.lengthSqr() < 1.0E-5D) {
                return;
            }
            RenderType fading = RenderType.entityTranslucent(this.getRenderer().getTextureLocation(animatable));
            VertexConsumer faded = bufferSource.getBuffer(fading);
            for (int i = AFTERIMAGE_COLOURS.length - 1; i >= 0; i--) {
                poseStack.pushPose();
                Vec3 offset = movement.scale(-(i + 1) * 3.0D / (QueenModel.RENDER_SCALE * animatable.cageScale()));
                poseStack.translate(offset.x, offset.y, offset.z);
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, fading, faded, partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.red(AFTERIMAGE_COLOURS[i]) / 255.0F,
                        FastColor.ARGB32.green(AFTERIMAGE_COLOURS[i]) / 255.0F, FastColor.ARGB32.blue(AFTERIMAGE_COLOURS[i]) / 255.0F,
                        FastColor.ARGB32.alpha(AFTERIMAGE_COLOURS[i]) / 255.0F);
                poseStack.popPose();
            }
        }
    }
}
