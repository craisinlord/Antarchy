package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.EmptyShellModel;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class EmptyShellRenderer extends GeoEntityRenderer<EmptyShellEntity> {
    public EmptyShellRenderer(EntityRendererProvider.Context context) {
        super(context, new EmptyShellModel());
        this.shadowRadius = 2.4F;
    }

    @Override
    protected void applyRotations(EmptyShellEntity shell, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - shell.getYRot()));
    }

    @Override
    public RenderType getRenderType(EmptyShellEntity shell, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
