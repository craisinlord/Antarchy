package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import net.minecraft.resources.ResourceLocation;

public class SkulkingFrightModel extends CavarynBugModel<SkulkingFrightEntity> {
    public SkulkingFrightModel() {
        super(BugLegs.SIX);
    }

    @Override
    public ResourceLocation getModelResource(SkulkingFrightEntity animatable) {
        return Antarchy.id("geo/skulking_fright.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(SkulkingFrightEntity animatable) {
        return Antarchy.id("textures/entity/skulking_fright.png");
    }

    @Override
    public ResourceLocation getAnimationResource(SkulkingFrightEntity animatable) {
        return Antarchy.id("animations/skulking_fright.animation.json");
    }
}
