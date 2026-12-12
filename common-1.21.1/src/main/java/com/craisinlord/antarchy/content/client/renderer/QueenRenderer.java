package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.QueenModel;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.queen.QueenCut;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

public class QueenRenderer extends GeoEntityRenderer<QueenEntity> {
    private static final float SHADOW_RADIUS = 8.0F * QueenModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final int[] AFTERIMAGE_COLOURS = {0x66FF5F6F, 0x4DFF4D60, 0x33FF3B52, 0x1FFF2944};

    private final Map<QueenEntity, Stumps> stumps = new WeakHashMap<>();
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
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender) {
            poseStack.scale(QueenModel.RENDER_SCALE, QueenModel.RENDER_SCALE, QueenModel.RENDER_SCALE);
        }
    }

    @Override
    public void render(QueenEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        QueenCut cut = entity.cut();
        this.broken = entity.brokenHeads();
        this.cut = cut != null && cut.active(time) ? cut : null;
        this.camera = this.entityRenderDispatcher.camera.getPosition();
        Stumps stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(this.broken));
        stumps.watch(this.broken, time);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.cut = null;
        stumps.smoke(entity, (QueenModel) this.getGeoModel(), time);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, QueenEntity animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        if (this.broken != 0) {
            for (QueenHead head : QueenHead.values()) {
                if ((this.broken & head.bit()) != 0 && bone.getName().equals(head.pieceBone())) {
                    return;
                }
            }
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        if (this.cut != null) {
            Vector3f pivot = poseStack.last().pose().transformPosition(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F, new Vector3f());
            if (this.cut.hides(this.camera.add(pivot.x, pivot.y, pivot.z))) {
                return;
            }
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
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
                    0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }

    private static final class Afterimage extends GeoRenderLayer<QueenEntity> {
        private Afterimage(QueenRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, QueenEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (RoyalEffectHooks.contractedHolder() == null || !animatable.hasEffect(RoyalEffectHooks.contractedHolder())) {
                return;
            }
            Vec3 movement = animatable.getDeltaMovement();
            if (movement.lengthSqr() < 1.0E-5D) {
                return;
            }
            RenderType fading = RenderType.entityTranslucent(this.getRenderer().getTextureLocation(animatable));
            VertexConsumer faded = bufferSource.getBuffer(fading);
            for (int i = AFTERIMAGE_COLOURS.length - 1; i >= 0; i--) {
                poseStack.pushPose();
                Vec3 offset = movement.scale(-(i + 1) * 3.0D / QueenModel.RENDER_SCALE);
                poseStack.translate(offset.x, offset.y, offset.z);
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, fading, faded, partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, AFTERIMAGE_COLOURS[i]);
                poseStack.popPose();
            }
        }
    }
}
