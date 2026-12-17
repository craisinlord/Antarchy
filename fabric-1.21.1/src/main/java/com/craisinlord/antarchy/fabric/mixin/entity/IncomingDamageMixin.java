package com.craisinlord.antarchy.fabric.mixin.entity;

import com.craisinlord.antarchy.content.rules.AntiwaterRules;
import com.craisinlord.antarchy.content.rules.IncomingDamageRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 900)
public abstract class IncomingDamageMixin {
    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", ordinal = 0), cancellable = true)
    private void antarchy$cancelFallIntoAntiwater(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (AntiwaterRules.cancelsDamage((LivingEntity) (Object) this, source)) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", ordinal = 0), argsOnly = true, ordinal = 0)
    private float antarchy$adjustDamage(float amount, DamageSource source) {
        return IncomingDamageRules.adjust((LivingEntity) (Object) this, source, amount);
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "CONSTANT", args = "intValue=20"))
    private int antarchy$noCooldownFromUltimateBow(int ticks, DamageSource source) {
        return IncomingDamageRules.isUltimateBowHeal((LivingEntity) (Object) this, source) ? 0 : ticks;
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void antarchy$landInAntiwater(float fallDistance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (AntiwaterRules.cancelsFall((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
