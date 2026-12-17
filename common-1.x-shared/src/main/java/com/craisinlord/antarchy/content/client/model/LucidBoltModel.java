package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.lucid.LucidBoltEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class LucidBoltModel extends GeoModel<LucidBoltEntity> {
    @Override
    public ResourceLocation getModelResource(LucidBoltEntity animatable) {
        return Antarchy.id("geo/lucid_bolt.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(LucidBoltEntity animatable) {
        return Antarchy.id("textures/vfx/lucid_bolt.png");
    }

    @Override
    public ResourceLocation getAnimationResource(LucidBoltEntity animatable) {
        return Antarchy.id("animations/lucid_bolt.animation.json");
    }
}
