package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class AntzillaCarcassModel extends GeoModel<AntzillaCarcassEntity> {
    public static final DataTicket<Integer> MINED = DataTicket.create("antarchy_antzilla_carcass_mined", Integer.class);
    public static final Identifier TEXTURE = Antarchy.id("textures/entity/antzilla/antzilla_dead.png");
    public static final Identifier EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_dead_emissive.png");

    @Override
    public void addAdditionalStateData(AntzillaCarcassEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        int mined = 0;
        for (AntzillaCarcassEntity.Piece piece : AntzillaCarcassEntity.Piece.values()) {
            if (animatable.mined(piece)) {
                mined |= 1 << piece.ordinal();
            }
        }
        renderState.addGeckolibData(MINED, mined);
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return AntzillaModel.GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(AntzillaCarcassEntity animatable) {
        return AntzillaModel.ANIMATIONS;
    }
}
