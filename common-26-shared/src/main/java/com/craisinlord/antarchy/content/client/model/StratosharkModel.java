package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.stratoshark.StratosharkEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class StratosharkModel extends GeoModel<StratosharkEntity> {
    public static final Identifier BASE_TEXTURE =
            Antarchy.id("textures/entity/stratoshark/stratoshark.png");
    public static final Identifier EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/stratoshark/stratoshark_emissive.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("stratoshark");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return BASE_TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(StratosharkEntity animatable) {
        return Antarchy.id("stratoshark");
    }
}
