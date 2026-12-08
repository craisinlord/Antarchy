package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.CheepEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class CheepModel extends GeoModel<CheepEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("cheep");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/cheep/cheep_magenta.png");
    }

    @Override
    public Identifier getAnimationResource(CheepEntity animatable) {
        return Antarchy.id("cheep");
    }
}
