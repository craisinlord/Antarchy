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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;
import software.bernie.geckolib.util.RenderUtil;

public class KingBannerRenderer extends GeoEntityRenderer<KingBannerEntity> {
    private static final String WOOD_BONE = "wood";
    private static final String CLOTH_BONE = "cloth";
    private static final String CROWN_BONE = "crown";
    private static final float ARC = 5.0F;
    private static final float LEANS_IN_FLIGHT = 65.0F;
    private static final float LIES = 77.0F;
    private static final float HELD_SIZE = 0.8F;
    private static final float HELD_RIGHT = 0.7F;
    private static final float HELD_UP = 0.35F;
    private static final float HELD_AHEAD = 0.75F;
    private static final float HELD_LEANS = 6.0F;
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
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        model.getBone(WOOD_BONE).ifPresent(wood -> wood.setHidden(isReRender));
        model.getBone(CLOTH_BONE).ifPresent(cloth -> cloth.setHidden(!isReRender));
        super.preRender(poseStack, banner, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    protected void applyRotations(KingBannerEntity banner, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        float flight = banner.flight(BossClock.renderTime(partialTick));
        Player carrier = banner.carrier();
        if (carrier != null) {
            // Held in the right hand, a little ahead, so its cloth stays above what you look at.
            float yaw = Mth.rotLerp(partialTick, carrier.yRotO, carrier.getYRot());
            Vec3 at = carrier.getPosition(partialTick).subtract(banner.getPosition(partialTick));
            poseStack.translate(at.x, at.y, at.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.translate(HELD_RIGHT, HELD_UP, -HELD_AHEAD);
            poseStack.mulPose(Axis.XP.rotationDegrees(-HELD_LEANS));
            poseStack.scale(HELD_SIZE, HELD_SIZE, HELD_SIZE);
            return;
        }
        if (flight < 1.0F) {
            Vec3 from = banner.thrownFrom().subtract(banner.position()).scale(1.0D - flight);
            poseStack.translate(from.x, from.y + ARC * Mth.sin(flight * Mth.PI), from.z);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - banner.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(banner.lies() ? LIES : (1.0F - flight) * LEANS_IN_FLIGHT));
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
        private static final String[] TEARS = {"whole", "torn", "rags"};
        private static final ResourceLocation[][] TEXTURES = textures();

        private Cloth(KingBannerRenderer renderer) {
            super(renderer);
        }

        private static ResourceLocation[][] textures() {
            KingDecree[] decrees = KingDecree.values();
            ResourceLocation[][] textures = new ResourceLocation[decrees.length][TEARS.length];
            for (KingDecree decree : decrees) {
                for (int tear = 0; tear < TEARS.length; tear++) {
                    textures[decree.ordinal()][tear] = Antarchy.id("textures/entity/king/banner/" + decree.id() + "_" + TEARS[tear] + ".png");
                }
            }
            return textures;
        }

        @Override
        public void render(PoseStack poseStack, KingBannerEntity banner, BakedGeoModel model, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            RenderType cloth = RenderType.entityCutoutNoCull(TEXTURES[banner.decree().ordinal()][banner.tear()]);
            this.getRenderer().reRender(model, poseStack, bufferSource, banner, cloth, bufferSource.getBuffer(cloth), partialTick, packedLight,
                    packedOverlay, this.getRenderer().getRenderColor(banner, partialTick, packedLight).argbInt());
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
            RenderUtil.translateToPivotPoint(poseStack, bone);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.translate(-SIZE * 0.5F, 0.0F, -SIZE * 0.5F);
            poseStack.scale(SIZE, SIZE, SIZE);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), poseStack,
                    bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }
}
