package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class KingModel extends GeoModel<KingEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/king.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/king.animation.json");
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/king/king.png");
    public static final ResourceLocation EMISSIVE_TEXTURE = Antarchy.id("textures/entity/king/king_emissive.png");
    public static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king");
    public static final ResourceLocation GLIMMER_EMISSIVE_TEXTURE = GlimmerEchoRendering.emissiveTexture("king");
    public static final float RENDER_SCALE = 2.0F;

    private final Map<KingEntity, KingPose> poses = new WeakHashMap<>();

    @Override
    public ResourceLocation getModelResource(KingEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(KingEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(KingEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(KingEntity animatable, long instanceId, AnimationState<KingEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        this.poses.computeIfAbsent(animatable, ignored -> new KingPose()).apply(animatable, this, (float) state.getPartialTick());
    }
}
