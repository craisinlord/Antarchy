package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class AntzillaCarcassModel extends GeoModel<AntzillaCarcassEntity> {
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/antzilla/antzilla_dead.png");
    public static final ResourceLocation EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_dead_emissive.png");

    @Override
    public ResourceLocation getModelResource(AntzillaCarcassEntity animatable) {
        return AntzillaModel.GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(AntzillaCarcassEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(AntzillaCarcassEntity animatable) {
        return AntzillaModel.ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(AntzillaCarcassEntity animatable, long instanceId, AnimationState<AntzillaCarcassEntity> state) {
        AntzillaModel.showWhole(this);
        for (AntzillaCarcassEntity.Piece piece : AntzillaCarcassEntity.Piece.values()) {
            boolean mined = animatable.mined(piece);
            for (String bone : piece.bones()) {
                this.getBone(bone).ifPresent(found -> {
                    found.setHidden(mined);
                    if (!piece.takesAttachedBones()) {
                        found.setChildrenHidden(false);
                    }
                });
            }
        }
    }
}
