package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KrakenPropModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenProp;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

abstract class KrakenPropRenderer<T extends KrakenProp> extends GeoEntityRenderer<T, EntityRenderState> {
    KrakenPropRenderer(EntityRendererProvider.Context context, String model, String texture, String animation, @Nullable String glimmer) {
        super(context, new KrakenPropModel<>(model, texture, animation, glimmer));
        this.shadowRadius = 0.0F;
        if (glimmer != null) {
            this.withRenderLayer(new GlimmerLayer<>(this, RenderTypes.eyes(GlimmerEchoRendering.emissiveTexture(glimmer))));
        }
    }

    @Override
    protected boolean affectedByCulling(T entity) {
        return false;
    }

    @Override
    public RenderType getRenderType(EntityRenderState state, Identifier texture) {
        RenderType normal = super.getRenderType(state, texture);
        return normal != null && state.getOrDefaultGeckolibData(KrakenPropModel.GLIMMER_ECHO, false) ? RenderTypes.entityTranslucent(texture) : normal;
    }

    @Override
    public int getRenderColor(T animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    private static final class GlimmerLayer<T extends KrakenProp> extends GeoRenderLayer<T, Void, EntityRenderState> {
        private final RenderType type;

        private GlimmerLayer(GeoRenderer<T, Void, EntityRenderState> renderer, RenderType type) {
            super(renderer);
            this.type = type;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
            if (pass.willRender() && pass.getOrDefaultGeckolibData(KrakenPropModel.GLIMMER_ECHO, false)) {
                BoneSubmits.model(pass, collector, this.type, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.emissiveColor());
            }
        }
    }
}
