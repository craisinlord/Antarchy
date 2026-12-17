package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.enchantment.Implant;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ImplantDeathMixin {
    @Inject(method = "die", at = @At("RETURN"))
    private void antarchy$hatchImplant(DamageSource source, CallbackInfo ci) {
        Implant.hostDied((LivingEntity) (Object) this);
    }
}
