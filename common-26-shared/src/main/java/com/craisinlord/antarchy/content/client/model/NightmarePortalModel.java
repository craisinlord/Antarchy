package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.nightmare.NightmarePortalEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class NightmarePortalModel extends GeoModel<NightmarePortalEntity> {
    public static final Identifier TEXTURE = Antarchy.id("textures/vfx/nightmare_portal.png");
    private static final Identifier RED_TEXTURE = Antarchy.id("textures/vfx/nightmare_portal_red.png");
    private static final DataTicket<Boolean> RED = DataTicket.create("antarchy_nightmare_portal_red", Boolean.class);

    @Override
    public void addAdditionalStateData(NightmarePortalEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(RED, animatable.usesRedTexture());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("nightmare_portal");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(RED, false) ? RED_TEXTURE : TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(NightmarePortalEntity animatable) {
        return Antarchy.id("nightmare_portal");
    }
}
