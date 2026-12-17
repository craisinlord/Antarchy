package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class BroodWombModel extends GeoModel<BroodWombBlockEntity> {
    private static final Identifier ORDINARY = Antarchy.id("brood_womb");
    private static final Identifier RED = Antarchy.id("textures/block/brood_womb_empty.png");
    private static final Identifier GREEN = Antarchy.id("textures/block/brood_womb_green_empty.png");

    public static final com.geckolib.constant.dataticket.DataTicket<Boolean> HOSTILE =
            com.geckolib.constant.dataticket.DataTicket.create("antarchy_womb_hostile", Boolean.class);

    @Override
    public void addAdditionalStateData(BroodWombBlockEntity womb, Object related, GeoRenderState state) {
        super.addAdditionalStateData(womb, related, state);
        state.addGeckolibData(HOSTILE, womb.hostile());
    }

    @Override
    public Identifier getModelResource(GeoRenderState state) {
        return ORDINARY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState state) {
        return state.getOrDefaultGeckolibData(HOSTILE, false) ? RED : GREEN;
    }

    @Override
    public Identifier getAnimationResource(BroodWombBlockEntity womb) {
        return ORDINARY;
    }
}
