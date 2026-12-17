package com.craisinlord.antarchy.fabric.mixin.entity;

import com.craisinlord.antarchy.content.rules.EffectRules;
import com.craisinlord.antarchy.fabric.util.EffectCure;
import com.craisinlord.anthology.effect.AnthologyEffects;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class EffectRulesMixin {
    @ModifyExpressionValue(
            method = {
                    "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
                    "forceAddEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z")
    )
    private boolean antarchy$applyEffectRules(boolean canBeAffected, MobEffectInstance effect) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (EffectRules.blocks(self, effect)) {
            return false;
        }
        EffectRules.onInvertedStarting(self, effect);
        return canBeAffected;
    }

    @Inject(method = "onEffectRemoved", at = @At("HEAD"))
    private void antarchy$endInversion(MobEffectInstance effect, CallbackInfo ci) {
        if (effect.is(AnthologyEffects.inverted())) {
            EffectRules.onInvertedEnded((LivingEntity) (Object) this);
        }
    }

    @WrapOperation(method = "checkTotemDeathProtection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean antarchy$cureWithTotem(LivingEntity self, Operation<Boolean> original) {
        return EffectCure.cure(self, () -> original.call(self));
    }
}
