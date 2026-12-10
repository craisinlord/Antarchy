package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class BroodWombModel extends GeoModel<BroodWombBlockEntity> {
    private static final Identifier ORDINARY = Antarchy.id("brood_womb");
    private static final Identifier EMPTY = Antarchy.id("textures/block/brood_womb_empty.png");

    private static final com.geckolib.constant.dataticket.DataTicket<Boolean> ELDER =
            com.geckolib.constant.dataticket.DataTicket.create("antarchy_elder_womb", Boolean.class);

    @Override
    public void addAdditionalStateData(BroodWombBlockEntity womb, Object related, GeoRenderState state) {
        super.addAdditionalStateData(womb, related, state);
        state.addGeckolibData(ELDER, com.craisinlord.antarchy.content.client.renderer.BroodWombTextures.elder(womb));
    }

    @Override
    public Identifier getModelResource(GeoRenderState state) {
        return ORDINARY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState state) {
        return state.getOrDefaultGeckolibData(ELDER, false)
                ? com.craisinlord.antarchy.content.client.renderer.BroodWombTextures.texture(false) : EMPTY;
    }

    @Override
    public Identifier getAnimationResource(BroodWombBlockEntity womb) {
        return ORDINARY;
    }
}
