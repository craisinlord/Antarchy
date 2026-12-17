package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class EmperorScorpionModel extends GeoModel<EmperorScorpionEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/emperor_scorpion.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/emperor_scorpion_fight.animation.json");
    public static final ResourceLocation EMISSIVE_TEXTURE = Antarchy.id("textures/entity/emperor_scorpion/emperor_scorpion_emissive.png");
    private static final ResourceLocation[] SKINS = new ResourceLocation[EmperorSkin.values().length];

    static {
        for (EmperorSkin skin : EmperorSkin.values()) {
            SKINS[skin.ordinal()] = Antarchy.id("textures/entity/emperor_scorpion/fight/" + skin.name().toLowerCase(Locale.ROOT) + ".png");
        }
    }

    public static ResourceLocation texture(EmperorSkin skin) {
        return SKINS[skin.ordinal()];
    }

    @Override
    public ResourceLocation getModelResource(EmperorScorpionEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(EmperorScorpionEntity animatable) {
        return texture(animatable.skin());
    }

    @Override
    public ResourceLocation getAnimationResource(EmperorScorpionEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(EmperorScorpionEntity animatable, long instanceId, AnimationState<EmperorScorpionEntity> state) {
        EmperorTailAim.bend(this, animatable.tailAim(state.getPartialTick()));
    }
}
