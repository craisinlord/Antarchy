package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.thoraxis.RangedArc;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Witch.class)
public abstract class WitchAimMixin {
    @ModifyExpressionValue(method = "performRangedAttack", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEyeY()D"))
    private double antarchy$aimAtBody(double eyeY, @Local(argsOnly = true) LivingEntity target) {
        return RangedArc.witchEyeY((LivingEntity) (Object) this, target, eyeY);
    }
}
