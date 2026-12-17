package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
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
import software.bernie.geckolib.core.object.Color;

public class KingRenderer extends GeoEntityRenderer<KingEntity> {
    private static final float SHADOW_RADIUS = 3.0F * KingModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final KingHead[] NO_HEADS = {};

    private final Map<KingEntity, Stumps> stumps = new WeakHashMap<>();
    private int broken;

    public KingRenderer(EntityRendererProvider.Context context) {
        super(context, new KingModel());
        this.shadowRadius = SHADOW_RADIUS;
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, KingModel.GLIMMER_EMISSIVE_TEXTURE));
        this.addRenderLayer(new KingOpeningLayer(this));
    }

    @Override
    public int getPackedOverlay(KingEntity animatable, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0 && !animatable.isDeadOrDying()));
    }

    @Override
    public ResourceLocation getTextureLocation(KingEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, KingModel.GLIMMER_TEXTURE, KingModel.TEXTURE);
    }

    @Override
    public RenderType getRenderType(KingEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, RenderType.entityCutoutNoCull(texture));
    }

    @Override
    public Color getRenderColor(KingEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    @Override
    protected float getDeathMaxRotation(KingEntity animatable) {
        return 0.0F;
    }

    @Override
    public void preRender(PoseStack poseStack, KingEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            poseStack.scale(KingModel.RENDER_SCALE, KingModel.RENDER_SCALE, KingModel.RENDER_SCALE);
        }
    }

    @Override
    public void render(KingEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        this.broken = entity.brokenHeads();
        Stumps stumps = this.stumps.computeIfAbsent(entity, ignored -> new Stumps(this.broken));
        stumps.watch(this.broken, time);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        stumps.smoke(entity, (KingModel) this.getGeoModel(), time);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, KingEntity animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        for (KingHead head : this.broken == 0 ? NO_HEADS : KingHead.values()) {
            if ((this.broken & head.bit()) != 0 && bone.getName().equals(head.pieceBone())) {
                return;
            }
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private static final class Stumps {
        private final double[] brokeAt = new double[KingHead.values().length];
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
                }
            }
            this.known = broken;
        }

        private void smoke(KingEntity king, KingModel model, double time) {
            long tick = Mth.floor(time);
            if (tick <= this.smoked) {
                return;
            }
            this.smoked = tick;
            Level level = king.level();
            RandomSource random = king.getRandom();
            for (KingHead head : KingHead.values()) {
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
                            random.nextGaussian() * 0.02D, 0.08D + random.nextDouble() * 0.06D, random.nextGaussian() * 0.02D);
                }
                if (age < STUMP_SPARK_TICKS || random.nextInt(6) == 0) {
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(ParticleTypes.CRIT, end.x, end.y, end.z,
                                random.nextGaussian() * 0.35D, random.nextDouble() * 0.45D, random.nextGaussian() * 0.35D);
                    }
                }
            }
        }

        @Nullable
        private static Vec3 tornEnd(KingModel model, KingHead head) {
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
}
