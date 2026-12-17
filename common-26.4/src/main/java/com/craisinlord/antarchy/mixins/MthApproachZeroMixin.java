package com.craisinlord.antarchy.mixins;

import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Mth.class)
public abstract class MthApproachZeroMixin {
    @ModifyVariable(method = "approach(FFF)F", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static float antarchy$dropNegativeZero(float current) {
        return current + 0.0F;
    }
}
