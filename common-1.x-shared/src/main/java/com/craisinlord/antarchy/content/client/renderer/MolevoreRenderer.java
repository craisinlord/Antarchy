package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MolevoreModel;
import com.craisinlord.antarchy.content.entity.MolevoreEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MolevoreRenderer extends GeoEntityRenderer<MolevoreEntity> {
    private static final float BODY_MIDDLE = 0.9F;

    public MolevoreRenderer(EntityRendererProvider.Context context) {
        super(context, new MolevoreModel());
        this.shadowRadius = 2.0F;
    }

    @Override
    public void render(MolevoreEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        if (entity.isNoseDown()) {
            float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
            poseStack.mulPose(Axis.of(new Vector3f(Mth.cos(yaw), 0.0F, Mth.sin(yaw))).rotationDegrees(90.0F));
            poseStack.translate(0.0F, -BODY_MIDDLE, 0.0F);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
