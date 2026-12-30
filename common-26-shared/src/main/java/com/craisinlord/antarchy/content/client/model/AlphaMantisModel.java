package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class AlphaMantisModel extends GeoModel<AlphaMantisEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_alpha_mantis_glimmer_echo", Boolean.class);
    public static final DataTicket<Boolean> TORN = DataTicket.create("antarchy_alpha_mantis_torn", Boolean.class);
    private static final Identifier ID = Antarchy.id("alpha_mantis");
    private static final Identifier TEXTURE = skin("alpha_mantis");
    private static final Identifier TORN_TEXTURE = skin("alpha_mantis_torn");
    private static final Identifier GLIMMER_TEXTURE = skin("alpha_mantis_glimmer");
    private static final Identifier TORN_GLIMMER_TEXTURE = skin("alpha_mantis_torn_glimmer");
    private static final Identifier EMISSIVE_TEXTURE = skin("alpha_mantis_emissive");
    private static final Identifier GLIMMER_EMISSIVE_TEXTURE = skin("alpha_mantis_glimmer_emissive");
    private static final Identifier TORN_GLIMMER_EMISSIVE_TEXTURE = skin("alpha_mantis_torn_glimmer_emissive");

    private static Identifier skin(String name) {
        return Antarchy.id("textures/entity/alpha_mantis/" + name + ".png");
    }

    public static Identifier emissiveTexture(GeoRenderState renderState) {
        if (!renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false)) {
            return EMISSIVE_TEXTURE;
        }
        return renderState.getOrDefaultGeckolibData(TORN, false) ? TORN_GLIMMER_EMISSIVE_TEXTURE : GLIMMER_EMISSIVE_TEXTURE;
    }

    @Override
    public void addAdditionalStateData(AlphaMantisEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
        renderState.addGeckolibData(TORN, animatable.isTorn());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return ID;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        boolean torn = renderState.getOrDefaultGeckolibData(TORN, false);
        if (renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false)) {
            return torn ? TORN_GLIMMER_TEXTURE : GLIMMER_TEXTURE;
        }
        return torn ? TORN_TEXTURE : TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(AlphaMantisEntity animatable) {
        return ID;
    }
}
