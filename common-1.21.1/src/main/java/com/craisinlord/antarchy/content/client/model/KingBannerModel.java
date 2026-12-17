package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class KingBannerModel extends GeoModel<KingBannerEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/king_banner.geo.json");
    private static final ResourceLocation POLE = Antarchy.id("textures/entity/king/banner/pole.png");
    private static final ResourceLocation ANIMATION = Antarchy.id("animations/king_banner.animation.json");

    @Override
    public ResourceLocation getModelResource(KingBannerEntity banner) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(KingBannerEntity banner) {
        return POLE;
    }

    @Override
    public ResourceLocation getAnimationResource(KingBannerEntity banner) {
        return ANIMATION;
    }
}
