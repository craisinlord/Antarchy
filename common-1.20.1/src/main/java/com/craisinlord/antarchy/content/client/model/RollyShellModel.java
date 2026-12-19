package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.craisinlord.antarchy.content.entity.rolly.RollySpin;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public abstract class RollyShellModel extends GeoModel<RollyPollyEntity> {
    @Override
    public void setCustomAnimations(RollyPollyEntity animatable, long instanceId, AnimationState<RollyPollyEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        RollySpin spin = animatable.roll().spin();
        GeoBone shell = (GeoBone) this.getAnimationProcessor().getBone(RollySpin.BONE);
        if (shell == null) {
            return;
        }
        if (spin.hidesShell()) {
            shell.updateScale(0.0F, 0.0F, 0.0F);
            return;
        }
        if (!spin.shows()) {
            return;
        }
        float partialTick = state.getPartialTick();
        shell.updateRotation(spin.turn(partialTick), 0.0F, 0.0F);
        shell.updatePosition(spin.sway(partialTick), spin.height(partialTick), 0.0F);
        shell.resetStateChanges();
    }
}
