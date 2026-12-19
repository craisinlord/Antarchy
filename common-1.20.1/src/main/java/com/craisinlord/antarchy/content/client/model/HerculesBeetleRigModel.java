package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import java.util.List;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.AnimationState;

public class HerculesBeetleRigModel extends HerculesBeetleModel {
    private static final GeoLegRig LEGS = new GeoLegRig("body", List.of(
            new GeoLegRig.Chain("right_front_leg", "right_front_leg2", "front_right_IK"),
            new GeoLegRig.Chain("right_leg", "right_leg2", "right_IK"),
            new GeoLegRig.Chain("right_back_leg", "right_back_leg2", "back_right_IK"),
            new GeoLegRig.Chain("left_front_leg", "left_front_leg2", "front_left_IK"),
            new GeoLegRig.Chain("left_leg", "left_leg2", "left_IK"),
            new GeoLegRig.Chain("left_back_leg", "left_back_leg2", "back_left_IK")));

    @Override
    public void setCustomAnimations(HerculesBeetleEntity animatable, long instanceId, AnimationState<HerculesBeetleEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        float weight = animatable.legWeight(state.getPartialTick());
        if (weight <= 0.0F) {
            return;
        }
        LEGS.apply(this, this.legPose(animatable, state.getPartialTick()), weight);
    }

    private LegPose legPose(HerculesBeetleEntity beetle, float partialTick) {
        float bodyYaw = Mth.rotLerp(partialTick, beetle.yBodyRotO, beetle.yBodyRot);
        return beetle.legs().pose(beetle, bodyYaw, partialTick);
    }
}
