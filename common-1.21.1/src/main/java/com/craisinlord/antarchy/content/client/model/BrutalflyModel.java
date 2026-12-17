package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public class BrutalflyModel extends GeoModel<BrutalflyEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/brutalfly/brutalfly.geo.json");
    private static final ResourceLocation COCOON_MODEL = Antarchy.id("geo/brutalfly/cocoon.geo.json");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/brutalfly/brutalfly.animation.json");
    private static final ResourceLocation COCOON_ANIMATIONS = Antarchy.id("animations/brutalfly/cocoon.animation.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/brutalfly/brutalfly.png");
    private static final ResourceLocation MOLTED_TEXTURE = Antarchy.id("textures/entity/brutalfly/brutalfly_molted.png");
    private static final ResourceLocation MOLTED_COCOON_TEXTURE = Antarchy.id("textures/entity/brutalfly/cocoon_molted.png");
    private static final ResourceLocation GLIMMER_TEXTURE = Antarchy.id("textures/entity/brutalfly/brutalfly_glimmer.png");
    private static final ResourceLocation GLIMMER_EMISSIVE = Antarchy.id("textures/entity/brutalfly/brutalfly_glimmer_emissive.png");
    private static final ResourceLocation MOLTED_GLIMMER_TEXTURE = Antarchy.id("textures/entity/brutalfly/brutalfly_molted_glimmer.png");
    private static final ResourceLocation MOLTED_GLIMMER_EMISSIVE = Antarchy.id("textures/entity/brutalfly/brutalfly_molted_glimmer_emissive.png");
    private static final ResourceLocation MOLTED_COCOON_GLIMMER_TEXTURE = Antarchy.id("textures/entity/brutalfly/cocoon_molted_glimmer.png");
    private static final ResourceLocation MOLTED_COCOON_GLIMMER_EMISSIVE = Antarchy.id("textures/entity/brutalfly/cocoon_molted_glimmer_emissive.png");
    public static final ResourceLocation MOLTED_GLOW = Antarchy.id("textures/entity/brutalfly/brutalfly_molted_glow.png");
    private static final List<String> POKING_THROUGH = List.of(
            "abdomen",
            "left_leg_front", "left_leg", "left_leg_back",
            "right_leg_front", "right_leg", "right_leg_back");

    @Override
    public ResourceLocation getModelResource(BrutalflyEntity animatable) {
        return animatable.inCocoon() ? COCOON_MODEL : MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BrutalflyEntity animatable) {
        boolean glimmer = animatable.isGlimmerEcho();
        if (!animatable.molted()) {
            return glimmer ? GLIMMER_TEXTURE : TEXTURE;
        }
        if (animatable.inCocoon()) {
            return glimmer ? MOLTED_COCOON_GLIMMER_TEXTURE : MOLTED_COCOON_TEXTURE;
        }
        return glimmer ? MOLTED_GLIMMER_TEXTURE : MOLTED_TEXTURE;
    }

    public static ResourceLocation glimmerEmissive(BrutalflyEntity animatable) {
        if (!animatable.molted()) {
            return GLIMMER_EMISSIVE;
        }
        return animatable.inCocoon() ? MOLTED_COCOON_GLIMMER_EMISSIVE : MOLTED_GLIMMER_EMISSIVE;
    }

    @Override
    public ResourceLocation getAnimationResource(BrutalflyEntity animatable) {
        return animatable.inCocoon() ? COCOON_ANIMATIONS : ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(BrutalflyEntity animatable, long instanceId, AnimationState<BrutalflyEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        if (!animatable.inCocoon()) {
            return;
        }
        boolean hidden = animatable.shut();
        for (String name : POKING_THROUGH) {
            GeoBone bone = this.getAnimationProcessor().getBone(name);
            if (bone != null) {
                bone.setHidden(hidden);
            }
        }
    }
}
