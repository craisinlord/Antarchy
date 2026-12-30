package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AlphaMantisModel extends GeoModel<AlphaMantisEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/alpha_mantis.geo.json");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/alpha_mantis.animation.json");
    private static final ResourceLocation TEXTURE = skin("alpha_mantis");
    private static final ResourceLocation TORN_TEXTURE = skin("alpha_mantis_torn");
    private static final ResourceLocation GLIMMER_TEXTURE = skin("alpha_mantis_glimmer");
    private static final ResourceLocation TORN_GLIMMER_TEXTURE = skin("alpha_mantis_torn_glimmer");
    private static final ResourceLocation EMISSIVE_TEXTURE = skin("alpha_mantis_emissive");
    private static final ResourceLocation GLIMMER_EMISSIVE_TEXTURE = skin("alpha_mantis_glimmer_emissive");
    private static final ResourceLocation TORN_GLIMMER_EMISSIVE_TEXTURE = skin("alpha_mantis_torn_glimmer_emissive");

    private static ResourceLocation skin(String name) {
        return Antarchy.id("textures/entity/alpha_mantis/" + name + ".png");
    }

    public static ResourceLocation emissiveTexture(AlphaMantisEntity animatable) {
        if (!animatable.isGlimmerEcho()) {
            return EMISSIVE_TEXTURE;
        }
        return animatable.isTorn() ? TORN_GLIMMER_EMISSIVE_TEXTURE : GLIMMER_EMISSIVE_TEXTURE;
    }

    @Override
    public ResourceLocation getModelResource(AlphaMantisEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(AlphaMantisEntity animatable) {
        if (animatable.isGlimmerEcho()) {
            return animatable.isTorn() ? TORN_GLIMMER_TEXTURE : GLIMMER_TEXTURE;
        }
        return animatable.isTorn() ? TORN_TEXTURE : TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(AlphaMantisEntity animatable) {
        return ANIMATIONS;
    }
}
