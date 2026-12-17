package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.AntarchyEffectGuard;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityEffectGuardMixin {
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void antarchy$applyEffectGuard(MobEffectInstance effect, CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof AntarchyEffectGuard guard) {
            Boolean decision = guard.antarchy$effectDecision(effect);
            if (decision != null) {
                result.setReturnValue(decision);
            }
        }
    }
}
