package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KrakenPropModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenProp;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

abstract class KrakenPropRenderer<T extends KrakenProp> extends GeoEntityRenderer<T> {
    private final ResourceLocation glimmerTexture;

    KrakenPropRenderer(EntityRendererProvider.Context context, KrakenPropModel<T> model, @Nullable String glimmer) {
        super(context, model);
        this.shadowRadius = 0.0F;
        this.glimmerTexture = glimmer == null ? null : GlimmerEchoRendering.texture(glimmer);
        if (glimmer != null) {
            this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture(glimmer)));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T animatable) {
        ResourceLocation normal = super.getTextureLocation(animatable);
        return this.glimmerTexture == null ? normal : GlimmerEchoRendering.textureLocation(animatable, this.glimmerTexture, normal);
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(T animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }
}
