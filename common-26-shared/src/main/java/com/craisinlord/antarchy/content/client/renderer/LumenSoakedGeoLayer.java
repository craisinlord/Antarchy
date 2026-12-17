package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.effect.LumenSoakedHooks;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class LumenSoakedGeoLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends GeoRenderLayer<T, O, R> {
    private static final DataTicket<Boolean> SOAKED = DataTicket.create("antarchy_geo_lumen_soaked", Boolean.class);

    public LumenSoakedGeoLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    public void addRenderData(T animatable, @Nullable O relatedObject, R renderState, float partialTick) {
        renderState.addGeckolibData(SOAKED, animatable instanceof Entity entity && entity instanceof LivingEntity living
                && !living.isInvisible() && LumenSoakedHooks.isSoaked(living));
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
        if (!renderPassInfo.willRender() || !renderPassInfo.getOrDefaultGeckolibData(SOAKED, false)) {
            return;
        }

        PoseStack poseStack = renderPassInfo.poseStack();
        RenderType spotsType = RenderTypes.entityTranslucentEmissive(LumenSoakedLivingLayer.SPOTS_TEXTURE);
        renderTasks.order(1).submitCustomGeometry(poseStack, spotsType, (pose, buffer) -> {
            PoseStack renderPose = renderPassInfo.poseStack();
            renderPose.pushPose();
            renderPose.last().set(pose);
            renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer,
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF));
            renderPose.popPose();
        });
    }
}
