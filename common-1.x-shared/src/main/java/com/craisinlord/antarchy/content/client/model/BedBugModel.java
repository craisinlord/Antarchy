package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BedBugModel extends GeoModel<BedBugEntity> {
    public static final ResourceLocation EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/bed_bug_emissive.png");

    @Override
    public ResourceLocation getModelResource(BedBugEntity animatable) {
        return Antarchy.id("geo/bed_bug.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BedBugEntity animatable) {
        return Antarchy.id("textures/entity/bed_bug.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BedBugEntity animatable) {
        return Antarchy.id("animations/bed_bug.animation.json");
    }
}
