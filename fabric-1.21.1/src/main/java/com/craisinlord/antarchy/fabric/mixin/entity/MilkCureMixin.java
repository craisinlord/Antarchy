package com.craisinlord.antarchy.fabric.mixin.entity;

import com.craisinlord.antarchy.fabric.util.EffectCure;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MilkBucketItem.class)
public abstract class MilkCureMixin {
    @WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean antarchy$cureWithMilk(LivingEntity drinker, Operation<Boolean> original) {
        return EffectCure.cure(drinker, () -> original.call(drinker));
    }
}
