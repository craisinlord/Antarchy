package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class KingBannerModel extends GeoModel<KingBannerEntity> {
    private static final Identifier ID = Antarchy.id("king_banner");
    private static final Identifier POLE = Antarchy.id("textures/entity/king/banner/pole.png");

    @Override
    public Identifier getModelResource(GeoRenderState state) {
        return ID;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState state) {
        return POLE;
    }

    @Override
    public Identifier getAnimationResource(KingBannerEntity banner) {
        return ID;
    }
}
