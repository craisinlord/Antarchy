package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class QueenModel extends GeoModel<QueenEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/queen.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/queen.animation.json");
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/queen/queen.png");
    public static final ResourceLocation EMISSIVE_TEXTURE = Antarchy.id("textures/entity/queen/queen_emissive.png");
    public static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("queen");
    public static final ResourceLocation GLIMMER_EMISSIVE_TEXTURE = GlimmerEchoRendering.emissiveTexture("queen");
    public static final float RENDER_SCALE = 2.0F;

    @Override
    public ResourceLocation getModelResource(QueenEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(QueenEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(QueenEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(QueenEntity animatable, long instanceId, AnimationState<QueenEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        for (QueenHead head : QueenHead.values()) {
            this.getBone(head.stumpBone()).ifPresent(bone -> bone.setTrackingMatrices(true));
        }
    }
}
