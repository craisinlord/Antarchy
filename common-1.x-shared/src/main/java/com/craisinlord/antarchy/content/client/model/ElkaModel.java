package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.ElkaEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ElkaModel extends GeoModel<ElkaEntity> {
    private static final ResourceLocation ADULT_GEO = Antarchy.id("geo/elka.geo.json");
    private static final ResourceLocation BABY_GEO = Antarchy.id("geo/elka_baby.geo.json");
    private static final ResourceLocation ADULT_ANIM = Antarchy.id("animations/elka.animation.json");
    private static final ResourceLocation BABY_ANIM = Antarchy.id("animations/elka_baby.animation.json");
    private static final ResourceLocation ADULT_TEXTURE = Antarchy.id("textures/entity/elka.png");
    private static final ResourceLocation BABY_TEXTURE = Antarchy.id("textures/entity/elka_baby.png");

    @Override
    public ResourceLocation getModelResource(ElkaEntity animatable) {
        return animatable.isBaby() ? BABY_GEO : ADULT_GEO;
    }

    @Override
    public ResourceLocation getAnimationResource(ElkaEntity animatable) {
        return animatable.isBaby() ? BABY_ANIM : ADULT_ANIM;
    }

    @Override
    public ResourceLocation getTextureResource(ElkaEntity animatable) {
        return animatable.isBaby() ? BABY_TEXTURE : ADULT_TEXTURE;
    }
}
