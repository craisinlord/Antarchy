package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.model.KingBannerModel;
import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import com.craisinlord.antarchy.content.entity.king.KingDecree;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.util.RenderUtils;

public class KingBannerRenderer extends GeoEntityRenderer<KingBannerEntity> {
    private static final String WOOD_BONE = "wood";
    private static final String CLOTH_BONE = "cloth";
    private static final String CROWN_BONE = "crown";
    private static final float ARC = 5.0F;
    private static final float LEANS_IN_FLIGHT = 65.0F;
    private static final float HELD_SIZE = 1.0F;
    private static final float HELD_ASIDE = 0.36F;
    private static final float HELD_UP = 0.65F;
    private static final float HELD_AHEAD = 0.55F;
    private static final float HELD_LEANS = 6.0F;
    private static final float OWN_SIZE = 0.2F;
    private static final float OWN_ASIDE = 0.92F;
    private static final float OWN_DOWN = 0.95F;
    private static final float OWN_AHEAD = 1.0F;
    private static final float OWN_TURNS = 20.0F;
    private static final float OWN_LEANS = 5.0F;
    private static final Color GLIMMER = Color.ofRGB(0.6F, 0.85F, 1.0F);

    public KingBannerRenderer(EntityRendererProvider.Context context) {
        super(context, new KingBannerModel());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new Cloth(this));
        this.addRenderLayer(new Crown(this));
    }

    @Override
    public boolean shouldRender(KingBannerEntity banner, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(banner.getBoundingBoxForCulling().inflate(ARC));
    }

    @Override
    public void preRender(PoseStack poseStack, KingBannerEntity banner, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        model.getBone(WOOD_BONE).ifPresent(wood -> wood.setHidden(isReRender));
        model.getBone(CLOTH_BONE).ifPresent(cloth -> cloth.setHidden(!isReRender));
        super.preRender(poseStack, banner, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    protected void applyRotations(KingBannerEntity banner, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        float flight = banner.flight(BossClock.renderTime(partialTick));
        Player carrier = banner.carrier();
        if (carrier != null) {
            float side = carrier.getMainArm() == HumanoidArm.RIGHT ? -1.0F : 1.0F;
            if (carrier == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
                Vec3 eye = camera.getPosition().subtract(banner.getPosition(partialTick));
                poseStack.translate(eye.x, eye.y, eye.z);
                poseStack.mulPose(camera.rotation());
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                poseStack.translate(side * OWN_ASIDE, -OWN_DOWN, -OWN_AHEAD);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-side * OWN_LEANS));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - side * OWN_TURNS));
                poseStack.scale(OWN_SIZE, OWN_SIZE, OWN_SIZE);
                return;
            }
            float yaw = Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot);
            Vec3 at = carrier.getPosition(partialTick).subtract(banner.getPosition(partialTick));
            poseStack.translate(at.x, at.y, at.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.translate(side * HELD_ASIDE, HELD_UP, -HELD_AHEAD);
            poseStack.mulPose(Axis.XP.rotationDegrees(-HELD_LEANS));
            poseStack.scale(HELD_SIZE, HELD_SIZE, HELD_SIZE);
            return;
        }
        if (flight < 1.0F) {
            Vec3 from = banner.thrownFrom().subtract(banner.position()).scale(1.0D - flight);
            poseStack.translate(from.x, from.y + ARC * Mth.sin(flight * Mth.PI), from.z);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - banner.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees((1.0F - flight) * LEANS_IN_FLIGHT));
    }

    @Override
    public RenderType getRenderType(KingBannerEntity banner, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entitySolid(texture);
    }

    @Override
    public Color getRenderColor(KingBannerEntity banner, float partialTick, int packedLight) {
        return banner.glimmer() ? GLIMMER : Color.WHITE;
    }

    private static final class Cloth extends GeoRenderLayer<KingBannerEntity> {
        private static final ResourceLocation[] TEXTURES = Arrays.stream(KingDecree.values())
                .map(decree -> Antarchy.id("textures/entity/king/banner/" + decree.id() + ".png")).toArray(ResourceLocation[]::new);

        private Cloth(KingBannerRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, KingBannerEntity banner, BakedGeoModel model, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            Color colour = this.getRenderer().getRenderColor(banner, partialTick, packedLight);
            RenderType cloth = RenderType.entityCutoutNoCull(TEXTURES[banner.decree().ordinal()]);
            this.getRenderer().reRender(model, poseStack, bufferSource, banner, cloth, bufferSource.getBuffer(cloth), partialTick, packedLight,
                    packedOverlay, colour.getRedFloat(), colour.getGreenFloat(), colour.getBlueFloat(), colour.getAlphaFloat());
        }
    }

    private static final class Crown extends GeoRenderLayer<KingBannerEntity> {
        private static final float SIZE = 1.5F;

        private Crown(KingBannerRenderer renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack poseStack, KingBannerEntity banner, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!bone.getName().equals(CROWN_BONE)) {
                return;
            }
            poseStack.pushPose();
            RenderUtils.translateToPivotPoint(poseStack, bone);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.translate(-SIZE * 0.5F, 0.0F, -SIZE * 0.5F);
            poseStack.scale(SIZE, SIZE, SIZE);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), poseStack,
                    bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }
}
