package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class BrutalflyModel extends GeoModel<BrutalflyEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_brutalfly_glimmer_echo", Boolean.class);
    public static final DataTicket<Boolean> COCOONED = DataTicket.create("antarchy_brutalfly_cocooned", Boolean.class);
    public static final DataTicket<Boolean> MOLTED = DataTicket.create("antarchy_brutalfly_molted", Boolean.class);
    public static final DataTicket<Boolean> SHUT = DataTicket.create("antarchy_brutalfly_shut", Boolean.class);
    public static final DataTicket<Float> FLIGHT_PITCH = DataTicket.create("antarchy_brutalfly_flight_pitch", Float.class);
    public static final DataTicket<Float> FLIGHT_ROLL = DataTicket.create("antarchy_brutalfly_flight_roll", Float.class);
    public static final Identifier MOLTED_GLOW_TEXTURE = Antarchy.id("textures/entity/brutalfly/brutalfly_molted_glow.png");

    @Override
    public void addAdditionalStateData(BrutalflyEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
        renderState.addGeckolibData(COCOONED, animatable.inCocoon());
        renderState.addGeckolibData(MOLTED, animatable.molted());
        renderState.addGeckolibData(SHUT, animatable.shut());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(COCOONED, false)
                ? Antarchy.id("brutalfly/cocoon")
                : Antarchy.id("brutalfly/brutalfly");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        String glimmer = renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false) ? "_glimmer" : "";
        return Antarchy.id("textures/entity/brutalfly/" + skin(renderState) + glimmer + ".png");
    }

    public static Identifier glimmerEmissive(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/brutalfly/" + skin(renderState) + "_glimmer_emissive.png");
    }

    private static String skin(GeoRenderState renderState) {
        if (!renderState.getOrDefaultGeckolibData(MOLTED, false)) {
            return "brutalfly";
        }
        return renderState.getOrDefaultGeckolibData(COCOONED, false) ? "cocoon_molted" : "brutalfly_molted";
    }

    @Override
    public Identifier getAnimationResource(BrutalflyEntity animatable) {
        return animatable.inCocoon() ? Antarchy.id("brutalfly/cocoon") : Antarchy.id("brutalfly/brutalfly");
    }
}
