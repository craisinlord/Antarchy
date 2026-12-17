package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.rules.EffectRules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClearAllStatusEffectsConsumeEffect.class)
public abstract class CureKeepsEnvironmentInversionMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean antarchy$markAsCure(LivingEntity entity, Operation<Boolean> original) {
        return EffectRules.cure(entity, () -> original.call(entity));
    }
}
