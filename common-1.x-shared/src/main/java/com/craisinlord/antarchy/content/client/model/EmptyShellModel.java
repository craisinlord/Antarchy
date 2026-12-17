package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class EmptyShellModel extends GeoModel<EmptyShellEntity> {
    @Override
    public ResourceLocation getModelResource(EmptyShellEntity animatable) {
        return EmperorScorpionModel.GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(EmptyShellEntity animatable) {
        return EmperorScorpionModel.texture(animatable.struck() < 2 ? EmperorSkin.CRACKED_2 : EmperorSkin.CRACKED_3);
    }

    @Override
    public ResourceLocation getAnimationResource(EmptyShellEntity animatable) {
        return EmperorScorpionModel.ANIMATIONS;
    }
}
