package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public class ScorpionModel extends GeoModel<ScorpionEntity> {
    private static final ResourceLocation MODEL =
            Antarchy.id("geo/scorpion.geo.json");
    private static final ResourceLocation BLUE_TEXTURE =
            Antarchy.id("textures/entity/scorpion/scorpion_blue.png");
    private static final ResourceLocation GREEN_TEXTURE =
            Antarchy.id("textures/entity/scorpion/scorpion_green.png");
    private static final ResourceLocation BLUE_EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/scorpion/scorpion_blue_emissive.png");
    private static final ResourceLocation GREEN_EMISSIVE_TEXTURE =
            Antarchy.id("textures/entity/scorpion/scorpion_green_emissive.png");
    private static final ResourceLocation ANIMATION =
            Antarchy.id("animations/scorpion.animation.json");
    private static final String[] LEGS = {"r_leg", "r_leg2", "r_leg3", "l_leg", "l_leg2", "l_leg3"};
    private static final String[] TAIL = {"tail", "tail2", "tail3"};
    private static final float TUCK = 78.0F * Mth.DEG_TO_RAD;
    private static final float DROOP = 26.0F * Mth.DEG_TO_RAD;
    private static final float SLEEP_DROOP = 1.1F;
    private static final float BOW_DROOP = 1.6F;
    private static final float TUMBLE_TUCK = 0.8F;
    private static final double SETTLE_TICKS = 10.0D;

    private final List<Turned> turned = new ArrayList<>();

    @Override
    public ResourceLocation getModelResource(ScorpionEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ScorpionEntity animatable) {
        return textureFor(animatable);
    }

    @Override
    public ResourceLocation getAnimationResource(ScorpionEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void setCustomAnimations(ScorpionEntity animatable, long instanceId, AnimationState<ScorpionEntity> state) {
        this.relax();
        if (!animatable.enlisted()) {
            return;
        }
        double age = animatable.stanceAge(state.getPartialTick());
        float settled = (float) Mth.clamp(age / SETTLE_TICKS, 0.0D, 1.0D);
        float tuck = 0.0F;
        float droop = 0.0F;
        switch (animatable.stance()) {
            case SLEEP -> {
                tuck = 1.0F;
                droop = SLEEP_DROOP;
            }
            case RIDE -> tuck = 1.0F;
            case TUMBLE -> tuck = TUMBLE_TUCK * (float) (1.0D - Mth.clamp(age / Math.max(1, animatable.stanceTicks()), 0.0D, 1.0D));
            case BOW -> droop = BOW_DROOP * settled;
            default -> {
            }
        }
        if (tuck > 0.0F) {
            for (String leg : LEGS) {
                this.turn(leg, 0.0F, (leg.charAt(0) == 'r' ? TUCK : -TUCK) * tuck);
            }
        }
        if (droop > 0.0F) {
            for (String part : TAIL) {
                this.turn(part, DROOP * droop, 0.0F);
            }
        }
    }

    private void turn(String name, float aroundX, float aroundZ) {
        this.getBone(name).ifPresent(bone -> {
            this.turned.add(new Turned(bone, bone.getRotX(), bone.getRotZ()));
            bone.setRotX(bone.getRotX() + aroundX);
            bone.setRotZ(bone.getRotZ() + aroundZ);
        });
    }

    public void relax() {
        for (Turned turn : this.turned) {
            turn.bone().setRotX(turn.x());
            turn.bone().setRotZ(turn.z());
            turn.bone().resetStateChanges();
        }
        this.turned.clear();
    }

    private record Turned(GeoBone bone, float x, float z) {
    }

    public static ResourceLocation textureFor(ScorpionEntity animatable) {
        return animatable.getTextureVariant() == ScorpionEntity.GREEN_VARIANT ? GREEN_TEXTURE : BLUE_TEXTURE;
    }

    public static ResourceLocation emissiveTextureFor(ScorpionEntity animatable) {
        return animatable.getTextureVariant() == ScorpionEntity.GREEN_VARIANT ? GREEN_EMISSIVE_TEXTURE : BLUE_EMISSIVE_TEXTURE;
    }
}
