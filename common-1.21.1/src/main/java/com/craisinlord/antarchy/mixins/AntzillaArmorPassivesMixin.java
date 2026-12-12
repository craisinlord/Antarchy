package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class AntzillaArmorPassivesMixin {
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void antarchy$colonyImmunities(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if ((effect.is(MobEffects.POISON) || effect.is(MobEffects.WITHER)) && AntSwarms.fullSet((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float antarchy$colonyPassives(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide) {
            return amount;
        }
        if (source.getDirectEntity() instanceof LivingEntity attacker && attacker == source.getEntity() && attacker != self) {
            AntSwarms.onHit(attacker, self);
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION) && AntSwarms.fullSet(self)) {
            return amount * AntSwarms.BLAST_TAKEN;
        }
        return amount;
    }
}
