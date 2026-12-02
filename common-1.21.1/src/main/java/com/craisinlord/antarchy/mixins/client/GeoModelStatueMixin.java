package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.StatueGeckoPoses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationProcessor;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

@Mixin(value = GeoModel.class, remap = false)
public abstract class GeoModelStatueMixin {
    @Shadow
    public abstract AnimationProcessor<?> getAnimationProcessor();

    @Inject(method = "handleAnimations", require = 0, at = @At("RETURN"))
    private void antarchy$applyStatuePose(GeoAnimatable animatable, long instanceId, AnimationState<?> animationState, float partialTick, CallbackInfo ci) {
        StatueGeckoPoses.applyIfStatue(animatable, this.getAnimationProcessor());
    }
}
