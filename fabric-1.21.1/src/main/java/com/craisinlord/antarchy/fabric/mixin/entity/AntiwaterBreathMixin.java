package com.craisinlord.antarchy.fabric.mixin.entity;

import com.craisinlord.antarchy.content.rules.AntiwaterRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class AntiwaterBreathMixin {
    @Unique
    private static final int ANTARCHY_DROWNING_AIR = -20;

    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean antarchy$holdBreathInAntiwater(boolean inWater) {
        return inWater || AntiwaterRules.coversEyes((LivingEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;decreaseAirSupply(I)I"))
    private int antarchy$useMoreAirInAntiwater(int left) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!AntiwaterRules.coversEyes(self)) {
            return left;
        }
        int air = self.getAirSupply();
        return Math.max(ANTARCHY_DROWNING_AIR, air - AntiwaterRules.airUse(self, air - left));
    }
}
