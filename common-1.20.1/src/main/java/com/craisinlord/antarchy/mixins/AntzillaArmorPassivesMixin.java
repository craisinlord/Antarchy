package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class AntzillaArmorPassivesMixin {
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void antarchy$colonyImmunities(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if ((effect.getEffect() == MobEffects.POISON || effect.getEffect() == AntarchyObjects.IRRADIATED_EFFECT.get()) && AntSwarms.fullSet((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"))
    private void antarchy$colonyPassives(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide) {
            return;
        }
        if (source.getDirectEntity() instanceof LivingEntity attacker && attacker == source.getEntity() && attacker != self) {
            AntSwarms.onHit(attacker, self);
        }
        AntSwarms.rally(source, self);
    }
}
