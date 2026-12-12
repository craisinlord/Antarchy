package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AntzillaMissileModel extends GeoModel<AntzillaMissileEntity> {
    @Override
    public ResourceLocation getModelResource(AntzillaMissileEntity animatable) {
        return Antarchy.id("geo/" + switch (animatable.kind()) {
            case SHOT, BIG_SHOT -> "antzilla_pincer_shot";
            case METEOR -> "antzilla_meteor";
            case DUD -> "antzilla_dud_meteor";
        } + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AntzillaMissileEntity animatable) {
        return texture(animatable.kind(), "");
    }

    @Override
    public ResourceLocation getAnimationResource(AntzillaMissileEntity animatable) {
        return AntzillaModel.ANIMATIONS;
    }

    public static ResourceLocation texture(AntzillaMissileEntity.Kind kind, String suffix) {
        String name = switch (kind) {
            case SHOT, BIG_SHOT -> "pincer_shot";
            case METEOR -> "meteor";
            case DUD -> "dud_meteor";
        };
        return Antarchy.id("textures/entity/antzilla/" + name + suffix + ".png");
    }
}
