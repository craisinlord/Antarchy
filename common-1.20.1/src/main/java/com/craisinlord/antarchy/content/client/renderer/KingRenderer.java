package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.client.vfx.ShadowPass;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.core.object.Color;

public class KingRenderer extends GeoEntityRenderer<KingEntity> {
    private static final float SHADOW_RADIUS = 3.0F * KingModel.RENDER_SCALE;
    private static final int STUMP_SMOKE_TICKS = 80;
    private static final int STUMP_SPARK_TICKS = 16;
    private static final KingHead[] NO_HEADS = {};

    private static final Map<KingEntity, Throats> THROATS = new WeakHashMap<>();
    private static final Map<String, KingHead> THROAT_BONES = Map.of("beam_anchor_left", KingHead.FIRE, "beam_anchor_center", KingHead.CROWN, "beam_anchor_right", KingHead.ICE);
    private static final double THROAT_FRESH_TICKS = 2.0D;

    private final Map<KingEntity, Stumps> stumps = new WeakHashMap<>();
    private int broken;
    @Nullable
    private Throats throats;
    private Vec3 camera = Vec3.ZERO;

    private static final class Throats {
        private final Vec3[] at = new Vec3[KingHead.values().length];
        private double time;
    }

    public KingRenderer(EntityRendererProvider.Context context) {
        super(context, new KingModel());
        this.shadowRadius = SHADOW_RADIUS;
        this.addRenderLayer(new Emissive(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, KingModel.GLIMMER_EMISSIVE_TEXTURE));
        this.addRenderLayer(new KingOpeningLayer(this));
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
        this.camera = this.entityRenderDispatcher.camera.getPosition();
        this.throats = ShadowPass.isDrawing() ? null : THROATS.computeIfAbsent(entity, ignored -> new Throats());
        if (this.throats != null) {
            this.throats.time = time;
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.throats = null;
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

    @Nullable
    public static Vec3 throat(@Nullable KingEntity king, KingHead head, double time) {
        Throats throats = king == null ? null : THROATS.get(king);
        return throats != null && Math.abs(time - throats.time) < THROAT_FRESH_TICKS ? throats.at[head.ordinal()] : null;
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        KingHead head = this.throats == null ? null : THROAT_BONES.get(bone.getName());
        if (head != null) {
            Vector3f at = poseStack.last().pose().transformPosition(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F, new Vector3f());
            RenderSystem.getInverseViewRotationMatrix().transform(at);
            this.throats.at[head.ordinal()] = this.camera.add(at.x, at.y, at.z);
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private static final class Emissive extends GeoRenderLayer<KingEntity> {
        private Emissive(KingRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, KingEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable)) {
                return;
            }
            RenderType glow = RenderType.entityTranslucentEmissive(KingModel.EMISSIVE_TEXTURE);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    0xF000F0, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }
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
