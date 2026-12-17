package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class AntzillaMissileModel extends GeoModel<AntzillaMissileEntity> {
    public static final DataTicket<AntzillaMissileEntity.Kind> KIND = DataTicket.create("antarchy_antzilla_missile_kind", AntzillaMissileEntity.Kind.class);

    @Override
    public void addAdditionalStateData(AntzillaMissileEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(KIND, animatable.kind());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id(switch (renderState.getOrDefaultGeckolibData(KIND, AntzillaMissileEntity.Kind.DUD)) {
            case SHOT, BIG_SHOT -> "antzilla_pincer_shot";
            case METEOR -> "antzilla_meteor";
            case DUD -> "antzilla_dud_meteor";
        });
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return texture(renderState.getOrDefaultGeckolibData(KIND, AntzillaMissileEntity.Kind.DUD), "");
    }

    @Override
    public Identifier getAnimationResource(AntzillaMissileEntity animatable) {
        return AntzillaModel.ANIMATIONS;
    }

    public static Identifier texture(AntzillaMissileEntity.Kind kind, String suffix) {
        String name = switch (kind) {
            case SHOT, BIG_SHOT -> "pincer_shot";
            case METEOR -> "meteor";
            case DUD -> "dud_meteor";
        };
        return Antarchy.id("textures/entity/antzilla/" + name + suffix + ".png");
    }
}
