package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.item.NightmareSwordItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class NightmareSwordDamageMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float antarchy$applyNightmareSwordDamage(float amount, ServerLevel serverLevel, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) {
            return amount;
        }

        if (!(source.getEntity() instanceof Player attacker) || source.getDirectEntity() != attacker) {
            return amount;
        }

        if (!(attacker.getMainHandItem().getItem() instanceof NightmareSwordItem)) {
            return amount;
        }

        float baseDamage = (float) AntarchySettings.nightmareSwordBaseDamage();
        if (baseDamage <= 0.0F) {
            return amount;
        }
        return amount * NightmareSwordItem.calculateDamage(attacker) / baseDamage;
    }
}
