package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaLegs;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaPart;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class AntzillaModel extends GeoModel<AntzillaEntity> {
    public static final ResourceLocation GEOMETRY = Antarchy.id("geo/antzilla.geo.json");
    public static final ResourceLocation ANIMATIONS = Antarchy.id("animations/antzilla.animation.json");
    public static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/antzilla/antzilla.png");
    public static final ResourceLocation EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_emissive.png");
    public static final ResourceLocation HOT_EMISSIVE = Antarchy.id("textures/entity/antzilla/antzilla_hot_emissive.png");
    private static final String[] SPIKES = {"spikes_front", "spikes_back"};
    public static final String MOUTH = "toungue3";
    private static final AntzillaPart[] SNAPS_OFF = {AntzillaPart.RIGHT_CLAW, AntzillaPart.LEFT_CLAW, AntzillaPart.RIGHT_LEG, AntzillaPart.LEFT_LEG};
    public static final String GRAB_ANCHOR = "grab_anchor";
    private static final String NECK = "neck";
    private static final GeoLegRig LEGS = new GeoLegRig("body", List.of(
            new GeoLegRig.Chain("right_front_leg", "right_front_leg2", "IK_front_right"),
            new GeoLegRig.Chain("right_leg", "right_leg2", "IK_right"),
            new GeoLegRig.Chain("right_leg_back", "right_leg_back2", "IK_back_right"),
            new GeoLegRig.Chain("left_front_leg", "left_front_leg2", "IK_front_left"),
            new GeoLegRig.Chain("left_leg", "left_leg2", "IK_left"),
            new GeoLegRig.Chain("left_leg_back", "left_leg_back2", "IK_back_left")));

    @Override
    public ResourceLocation getModelResource(AntzillaEntity animatable) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getTextureResource(AntzillaEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(AntzillaEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(AntzillaEntity animatable, long instanceId, AnimationState<AntzillaEntity> state) {
        showWhole(this);
        for (AntzillaPart part : SNAPS_OFF) {
            this.hide(part.breaksBone(), animatable.partBroken(part));
        }
        boolean spikesBroken = animatable.partBroken(AntzillaPart.SPIKES);
        for (String spike : SPIKES) {
            this.hide(spike, spikesBroken);
            this.hide(spike + "_stump", !spikesBroken);
        }
        LEGS.apply(this, this.legPose(animatable, state.getPartialTick()), 1.0F);
        this.getBone(MOUTH).ifPresent(mouth -> mouth.setTrackingMatrices(true));
        this.getBone(GRAB_ANCHOR).ifPresent(anchor -> anchor.setTrackingMatrices(true));
        this.sweepNeck(animatable, state.getPartialTick());
    }

    private void sweepNeck(AntzillaEntity antzilla, float partialTick) {
        if (antzilla.beam() == null) {
            return;
        }
        float turn = Mth.wrapDegrees((antzilla.beamAngle(partialTick) - (float) antzilla.facingAngle()) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        this.getBone(NECK).ifPresent(neck -> neck.setRotY(neck.getRotY() + turn));
    }

    private LegPose legPose(AntzillaEntity antzilla, float partialTick) {
        if (!antzilla.legsPlanted()) {
            return LegPose.rest(AntzillaLegs.RIG);
        }
        float bodyYaw = Mth.rotLerp(partialTick, antzilla.yBodyRotO, antzilla.yBodyRot);
        return antzilla.legs().pose(antzilla, bodyYaw, partialTick);
    }

    private void hide(String bone, boolean hidden) {
        this.getBone(bone).ifPresent(found -> found.setHidden(hidden));
    }

    static void showWhole(GeoModel<?> model) {
        for (AntzillaCarcassEntity.Piece piece : AntzillaCarcassEntity.Piece.values()) {
            for (String bone : piece.bones()) {
                model.getBone(bone).ifPresent(found -> found.setHidden(false));
            }
        }
        for (AntzillaPart part : SNAPS_OFF) {
            model.getBone(part.breaksBone()).ifPresent(found -> found.setHidden(false));
        }
        for (String spike : SPIKES) {
            model.getBone(spike).ifPresent(found -> found.setHidden(false));
            model.getBone(spike + "_stump").ifPresent(found -> found.setHidden(true));
        }
    }
}
