package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class SpringbugModel extends GeoModel<SpringbugEntity> {
    public static final Identifier EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/springbug_emissive.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("springbug");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/springbug.png");
    }

    @Override
    public Identifier getAnimationResource(SpringbugEntity animatable) {
        return Antarchy.id("springbug");
    }
}
