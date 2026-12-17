package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenFireballEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class QueenFireballRenderer extends GeoEntityRenderer<QueenFireballEntity> {
    private static final ResourceLocation GEOMETRY = Antarchy.id("geo/fire_ball.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/queen/dream_fire_ball.png");
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("queen_dream_fire_ball");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/fire_ball.animation.json");
    private static final float MODEL_SCALE = 0.72F;
    private static final double FLICKER_SPEED = 2.0D;
    private static final double FLICKER_GAP = 0.2D;

    public QueenFireballRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(QueenFireballEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        if (entity.flickering(time) && Math.sin(time * FLICKER_SPEED) > FLICKER_GAP) {
            return;
        }
        Vec3 place = entity.placeAt(time);
        Vec3 origin = entity.getPosition(partialTick);
        poseStack.pushPose();
        if (place != null) {
            poseStack.translate(place.x - origin.x, place.y - origin.y, place.z - origin.z);
        } else {
            poseStack.translate(0.0D, QueenFireballEntity.HALF_HEIGHT, 0.0D);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }

    @Override
    public void preRender(PoseStack poseStack, QueenFireballEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            float scale = MODEL_SCALE * animatable.size();
            poseStack.scale(scale, scale, scale);
        }
    }

    @Override
    protected void applyRotations(QueenFireballEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        Vec3 travel = travel(animatable, partialTick);
        if (travel.lengthSqr() > 1.0E-6D) {
            float yaw = (float) (Mth.atan2(travel.z, travel.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) (Mth.atan2(travel.horizontalDistance(), travel.y) * Mth.RAD_TO_DEG) - 90.0F;
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        }
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
    }

    private static Vec3 travel(QueenFireballEntity fireball, float partialTick) {
        double time = BossClock.renderTime(partialTick);
        Vec3 now = fireball.placeAt(time);
        Vec3 before = fireball.placeAt(time - 1.0D);
        if (now != null && before != null) {
            return now.subtract(before);
        }
        return new Vec3(fireball.getX() - fireball.xo, fireball.getY() - fireball.yo, fireball.getZ() - fireball.zo);
    }

    @Override
    public RenderType getRenderType(QueenFireballEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    private static final class Model extends GeoModel<QueenFireballEntity> {
        @Override
        public ResourceLocation getModelResource(QueenFireballEntity animatable) {
            return GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(QueenFireballEntity animatable) {
            return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, TEXTURE);
        }

        @Override
        public ResourceLocation getAnimationResource(QueenFireballEntity animatable) {
            return ANIMATIONS;
        }
    }
}
