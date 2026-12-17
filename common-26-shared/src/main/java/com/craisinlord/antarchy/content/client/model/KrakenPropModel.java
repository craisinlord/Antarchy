package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.kraken.KrakenProp;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class KrakenPropModel<T extends KrakenProp> extends GeoModel<T> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_kraken_prop_glimmer_echo", Boolean.class);

    private final Identifier model;
    private final Identifier texture;
    private final Identifier animation;
    private final Identifier glimmerTexture;

    public KrakenPropModel(String model, String texture, String animation, @Nullable String glimmer) {
        this.model = Antarchy.id(model);
        this.texture = Antarchy.id("textures/entity/" + texture + ".png");
        this.animation = Antarchy.id(animation);
        this.glimmerTexture = glimmer == null ? this.texture : GlimmerEchoRendering.texture(glimmer);
    }

    @Override
    public void addAdditionalStateData(T animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return this.model;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false) ? this.glimmerTexture : this.texture;
    }

    @Override
    public Identifier getAnimationResource(T animatable) {
        return this.animation;
    }
}
