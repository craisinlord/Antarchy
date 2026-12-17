package com.craisinlord.antarchy.fabric.mixin;

import com.craisinlord.antarchy.content.rules.AntiwaterRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class AntiwaterBreathingMixin {
    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean antarchy$drownInAntiwater(boolean eyeInWater) {
        return eyeInWater || AntiwaterRules.areEyesIn((LivingEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;decreaseAirSupply(I)I"))
    private int antarchy$doubleAirUse(int nextSupply) {
        LivingEntity self = (LivingEntity) (Object) this;
        return AntiwaterRules.doublesAirUse(self) ? 2 * nextSupply - self.getAirSupply() : nextSupply;
    }
}
