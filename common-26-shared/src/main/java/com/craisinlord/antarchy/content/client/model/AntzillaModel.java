package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class AntzillaModel extends GeoModel<AntzillaEntity> {
    public static final Identifier GEOMETRY = Antarchy.id("antzilla");
    public static final Identifier ANIMATIONS = Antarchy.id("antzilla");
    public static final Identifier TEXTURE = Antarchy.id("textures/entity/antzilla/antzilla.png");
    public static final Identifier EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_emissive.png");
    public static final Identifier HOT_EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_hot_emissive.png");
    public static final String[] SPIKES = {"spikes_front", "spikes_back"};
    public static final String MOUTH = "toungue3";
    public static final String GRAB_ANCHOR = "grab_anchor";

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(AntzillaEntity animatable) {
        return ANIMATIONS;
    }
}
