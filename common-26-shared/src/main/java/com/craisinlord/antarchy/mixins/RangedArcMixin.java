package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.thoraxis.RangedArc;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Drowned;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({AbstractSkeleton.class, Drowned.class, Illusioner.class, SnowGolem.class})
public abstract class RangedArcMixin {
    @ModifyExpressionValue(method = "performRangedAttack", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D", remap = false))
    private double antarchy$arcWithGravity(double distance, @Local(argsOnly = true) LivingEntity target) {
        return distance * RangedArc.lift((LivingEntity) (Object) this, target);
    }

    // snow golems aim from the eyes, thats in SnowGolemAimMixin
    @ModifyExpressionValue(method = "performRangedAttack", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getY(D)D"))
    private double antarchy$aimAtBody(double y, @Local(argsOnly = true) LivingEntity target) {
        return RangedArc.bodyY((LivingEntity) (Object) this, target, y);
    }
}
