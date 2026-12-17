package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.compat.alexscaves.AlexsCavesIntegration;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class IrradiatedHealingMixin {
    @Unique
    private static final float ANTARCHY$IRRADIATED_HEALING = 0.5F;

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float antarchy$weakenIrradiatedHealing(float amount) {
        LivingEntity self = (LivingEntity) (Object) this;
        return self instanceof Player && !AlexsCavesIntegration.replacesIrradiated() && self.hasEffect(AntarchyObjects.IRRADIATED_EFFECT.get()) ? amount * ANTARCHY$IRRADIATED_HEALING : amount;
    }
}
