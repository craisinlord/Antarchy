package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.lucid.LucidBoltEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class LucidBoltModel extends GeoModel<LucidBoltEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("lucid_bolt");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/vfx/lucid_bolt.png");
    }

    @Override
    public Identifier getAnimationResource(LucidBoltEntity animatable) {
        return Antarchy.id("lucid_bolt");
    }
}
