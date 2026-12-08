package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.lucid.LucidEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class LucidModel extends GeoModel<LucidEntity> {

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("lucid");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/lucid.png");
    }

    @Override
    public Identifier getAnimationResource(LucidEntity animatable) {
        return Antarchy.id("lucid");
    }
}
