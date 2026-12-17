package com.craisinlord.antarchy.fabric.mixin;

import com.craisinlord.antarchy.content.rules.AntiwaterRules;
import com.craisinlord.antarchy.content.rules.IncomingDamageRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 900)
public abstract class IncomingDamageMixin {
    @ModifyVariable(method = "hurtServer", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"))
    private float antarchy$adjustIncomingDamage(float amount, ServerLevel level, DamageSource source) {
        return IncomingDamageRules.adjust((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void antarchy$skipCooldownAfterBowHeal(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (IncomingDamageRules.isUltimateBowHeal(self, source)) {
            self.damageCooldownTime = 0;
        }
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void antarchy$cancelFallInAntiwater(double fallDistance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (AntiwaterRules.cancelsFall((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
