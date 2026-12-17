package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.effect.CommandedEntityAccess;
import com.craisinlord.antarchy.content.effect.KneelFlag;
import com.craisinlord.antarchy.content.effect.RoyalGuardianWard;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class RoyalGuardianCombatMixin {
    @Unique
    private static final int ANTARCHY_HIT_COOLDOWN = 20;

    @Shadow
    protected float lastHurt;

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float antarchy$reduceInvestedDamage(float amount, ServerLevel level, DamageSource source) {
        if (RoyalGuardianSwordAbilities.isApplyingSecondaryDamage()) {
            return amount;
        }
        if (this instanceof CommandedEntityAccess access && access.antarchy$isRoyalInvested()) {
            double reduction = Math.max(0.0D, Math.min(1.0D, AntarchySettings.royalGuardianMusterDamageReduction()));
            amount *= (float) (1.0D - reduction);
        }
        return amount;
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void antarchy$stopHit(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (source.getEntity() instanceof KneelFlag attacker && source.getEntity() != target && attacker.antarchy$isKneeling()) {
            cir.setReturnValue(false);
            return;
        }
        if (amount <= 0.0F || !(target instanceof Player player) || target.isDeadOrDying()
                || target.isInvulnerableTo(level, source)) {
            return;
        }
        if (EntityMotionSync.invulnerableTime(target) > 10 && amount <= this.lastHurt && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            return;
        }
        if (RoyalGuardianWard.stops(player, source)) {
            EntityMotionSync.invulnerableTime(target, ANTARCHY_HIT_COOLDOWN);
            this.lastHurt = amount;
            RoyalGuardianWard.show(level, player);
            cir.setReturnValue(false);
        }
    }
}
