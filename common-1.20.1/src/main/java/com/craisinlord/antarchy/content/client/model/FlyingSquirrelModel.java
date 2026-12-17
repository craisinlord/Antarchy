package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class FlyingSquirrelModel extends GeoModel<FlyingSquirrelEntity> {
    private static final ResourceLocation REGULAR_TEXTURE = Antarchy.id("textures/entity/flying_squirrel/flying_squirrel.png");
    private static final ResourceLocation BROWN_TEXTURE = Antarchy.id("textures/entity/flying_squirrel/flying_squirrel_brown.png");
    private static final ResourceLocation ALBINO_TEXTURE = Antarchy.id("textures/entity/flying_squirrel/flying_squirrel_albino.png");

    @Override
    public ResourceLocation getModelResource(FlyingSquirrelEntity animatable) {
        return Antarchy.id("geo/flying_squirrel.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(FlyingSquirrelEntity animatable) {
        return switch (animatable.getTextureVariantName()) {
            case "brown" -> BROWN_TEXTURE;
            case "albino" -> ALBINO_TEXTURE;
            default -> REGULAR_TEXTURE;
        };
    }

    @Override
    public ResourceLocation getAnimationResource(FlyingSquirrelEntity animatable) {
        return Antarchy.id("animations/flying_squirrel.animation.json");
    }

    @Override
    public void setCustomAnimations(FlyingSquirrelEntity animatable, long instanceId, AnimationState<FlyingSquirrelEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        this.getBone("squirrel").ifPresent(root -> root.setScaleX(animatable.shouldMirrorIdleAnimation() ? -1.0F : 1.0F));
    }
}
