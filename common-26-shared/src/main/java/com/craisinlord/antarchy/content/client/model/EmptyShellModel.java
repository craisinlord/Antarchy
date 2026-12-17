package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class EmptyShellModel extends GeoModel<EmptyShellEntity> {
    private static final DataTicket<Integer> STRUCK = DataTicket.create("antarchy_empty_shell_struck", Integer.class);

    @Override
    public void addAdditionalStateData(EmptyShellEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(STRUCK, animatable.struck());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return EmperorScorpionModel.GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return EmperorScorpionModel.texture(renderState.getOrDefaultGeckolibData(STRUCK, 0) < 2 ? EmperorSkin.CRACKED_2 : EmperorSkin.CRACKED_3);
    }

    @Override
    public Identifier getAnimationResource(EmptyShellEntity animatable) {
        return EmperorScorpionModel.ANIMATIONS;
    }
}
