package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class BedBugModel extends GeoModel<BedBugEntity> {
    public static final Identifier EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/bed_bug_emissive.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("bed_bug");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/bed_bug.png");
    }

    @Override
    public Identifier getAnimationResource(BedBugEntity animatable) {
        return Antarchy.id("bed_bug");
    }
}
