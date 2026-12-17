package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class KingModel extends GeoModel<KingEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_king_glimmer_echo", Boolean.class);
    public static final Identifier GEOMETRY = Antarchy.id("king");
    public static final Identifier ANIMATIONS = Antarchy.id("king");
    public static final Identifier TEXTURE = Antarchy.id("textures/entity/king/king.png");
    public static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king");
    public static final float RENDER_SCALE = 2.0F;

    @Override
    public void addAdditionalStateData(KingEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false) ? GLIMMER_TEXTURE : TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(KingEntity animatable) {
        return ANIMATIONS;
    }
}
