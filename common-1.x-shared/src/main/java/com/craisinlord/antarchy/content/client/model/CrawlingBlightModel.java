package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.CrawlingBlightEntity;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import net.minecraft.resources.ResourceLocation;

public class CrawlingBlightModel extends CavarynBugModel<CrawlingBlightEntity> {
    public CrawlingBlightModel() {
        super(BugLegs.FOUR);
    }

    @Override
    public ResourceLocation getModelResource(CrawlingBlightEntity animatable) {
        return Antarchy.id("geo/crawling_blight.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CrawlingBlightEntity animatable) {
        return Antarchy.id("textures/entity/crawling_blight.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CrawlingBlightEntity animatable) {
        return Antarchy.id("animations/crawling_blight.animation.json");
    }
}
