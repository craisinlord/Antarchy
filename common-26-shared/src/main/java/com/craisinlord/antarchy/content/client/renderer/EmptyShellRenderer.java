package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.EmptyShellModel;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class EmptyShellRenderer extends GeoEntityRenderer<EmptyShellEntity, EntityRenderState> {
    private static final DataTicket<Float> YAW = DataTicket.create("antarchy_empty_shell_yaw", Float.class);

    public EmptyShellRenderer(EntityRendererProvider.Context context) {
        super(context, new EmptyShellModel());
        this.shadowRadius = 2.4F;
    }

    @Override
    public void addRenderData(EmptyShellEntity shell, Void relatedObject, EntityRenderState state, float partialTick) {
        super.addRenderData(shell, relatedObject, state, partialTick);
        state.addGeckolibData(YAW, shell.getYRot());
    }

    @Override
    protected boolean affectedByCulling(EmptyShellEntity shell) {
        return false;
    }

    @Override
    protected void applyRotations(RenderPassInfo<EntityRenderState> pass, PoseStack poseStack, float nativeScale) {
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - pass.getOrDefaultGeckolibData(YAW, 0.0F)));
    }

    @Override
    public RenderType getRenderType(EntityRenderState state, Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }
}
