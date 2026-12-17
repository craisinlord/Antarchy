package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.Locale;
import net.minecraft.resources.Identifier;

public class EmperorScorpionModel extends GeoModel<EmperorScorpionEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_emperor_scorpion_glimmer_echo", Boolean.class);
    public static final DataTicket<EmperorSkin> SKIN = DataTicket.create("antarchy_emperor_scorpion_skin", EmperorSkin.class);
    public static final Identifier GEOMETRY = Antarchy.id("emperor_scorpion");
    public static final Identifier ANIMATIONS = Antarchy.id("emperor_scorpion_fight");
    public static final Identifier EMISSIVE_TEXTURE = Antarchy.id("textures/entity/emperor_scorpion/emperor_scorpion_emissive.png");
    private static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("emperor_scorpion");
    private static final Identifier GLIMMER_HARDEN_TEXTURE = GlimmerEchoRendering.texture("emperor_scorpion_harden");
    private static final Identifier[] SKINS = new Identifier[EmperorSkin.values().length];

    static {
        for (EmperorSkin skin : EmperorSkin.values()) {
            SKINS[skin.ordinal()] = Antarchy.id("textures/entity/emperor_scorpion/fight/" + skin.name().toLowerCase(Locale.ROOT) + ".png");
        }
    }

    public static Identifier texture(EmperorSkin skin) {
        return SKINS[skin.ordinal()];
    }

    public static Identifier texture(EmperorSkin skin, boolean glimmer) {
        if (glimmer) {
            return skin.stone() ? GLIMMER_HARDEN_TEXTURE : GLIMMER_TEXTURE;
        }
        return texture(skin);
    }

    @Override
    public void addAdditionalStateData(EmperorScorpionEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
        renderState.addGeckolibData(SKIN, animatable.skin());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return texture(renderState.getOrDefaultGeckolibData(SKIN, EmperorSkin.NORMAL), renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false));
    }

    @Override
    public Identifier getAnimationResource(EmperorScorpionEntity animatable) {
        return ANIMATIONS;
    }
}
