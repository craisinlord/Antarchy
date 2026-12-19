package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class JerryModel extends GeoModel<JerryEntity> {
    @Override
    public ResourceLocation getModelResource(JerryEntity animatable) {
        return Antarchy.id("geo/" + stageName(animatable) + "_jerry.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(JerryEntity animatable) {
        return Antarchy.id("textures/entity/jerry/" + stageName(animatable) + "_jerry.png");
    }

    @Override
    public ResourceLocation getAnimationResource(JerryEntity animatable) {
        return Antarchy.id("animations/" + stageName(animatable) + "_jerry.animation.json");
    }

    @Override
    public void setCustomAnimations(JerryEntity animatable, long instanceId, AnimationState<JerryEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        if (animatable.getStage() == JerryEntity.Stage.GAMMA && !animatable.isDeadOrDying()) {
            JerryLegs.apply(this, animatable, state.getPartialTick());
        }
    }

    private static String stageName(JerryEntity animatable) {
        return animatable.getStage().getSerializedName();
    }
}
