package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.enchantment.AntarchyEnchantments;
import com.craisinlord.antarchy.content.enchantment.Implant;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class ImplantArrowMixin {
    @Inject(method = "doPostHurtEffects", at = @At("HEAD"))
    private void antarchy$plantEgg(LivingEntity target, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (arrow.getPersistentData().getBoolean(AntarchyEnchantments.IMPLANT_ARROW)) {
            Implant.plant(arrow.getOwner(), target);
        }
    }
}
