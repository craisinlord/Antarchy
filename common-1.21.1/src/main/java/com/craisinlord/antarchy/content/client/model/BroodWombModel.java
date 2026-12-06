package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class BroodWombModel extends GeoModel<BroodWombBlockEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "geo/brood_womb.geo.json");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "animations/brood_womb.animation.json");
    private static final ResourceLocation EMPTY = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/brood_womb_empty.png");
    private static final ResourceLocation GROWING = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/brood_womb_growing.png");
    private static final ResourceLocation READY = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/brood_womb_ready.png");

    @Override
    public ResourceLocation getModelResource(BroodWombBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BroodWombBlockEntity animatable) {
        return switch (animatable.phase()) {
            case EMPTY -> EMPTY;
            case GROWING -> GROWING;
            case READY -> READY;
        };
    }

    @Override
    public ResourceLocation getAnimationResource(BroodWombBlockEntity animatable) {
        return ANIMATION;
    }
}
