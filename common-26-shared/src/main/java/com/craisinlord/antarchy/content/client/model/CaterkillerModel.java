package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class CaterkillerModel extends GeoModel<CaterkillerEntity> {
    private static final DataTicket<Integer> SKIN = DataTicket.create("antarchy_caterkiller_skin", Integer.class);
    private static final Identifier[] SKINS = {
            Antarchy.id("textures/entity/caterkiller/caterkiller.png"),
            Antarchy.id("textures/entity/caterkiller/caterkiller_green.png"),
            Antarchy.id("textures/entity/caterkiller/caterkiller_purple.png")
    };

    @Override
    public void addAdditionalStateData(CaterkillerEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(SKIN, animatable.skin());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("caterkiller");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return SKINS[renderState.getOrDefaultGeckolibData(SKIN, 0)];
    }

    @Override
    public Identifier getAnimationResource(CaterkillerEntity animatable) {
        return Antarchy.id("caterkiller");
    }
}
