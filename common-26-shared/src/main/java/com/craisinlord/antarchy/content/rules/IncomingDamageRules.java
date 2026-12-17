package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordAbilities;
import com.craisinlord.antarchy.content.item.ultimate.UltimateGearHelper;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class IncomingDamageRules {
    private IncomingDamageRules() {
    }

    public static float adjust(LivingEntity victim, DamageSource source, float amount) {
        if (isUltimateBowHeal(victim, source)) {
            victim.clearFire();
            victim.heal((float) AntarchySettings.ultimateBowPlayerHeal());
            amount = 0.0F;
        }
        return capBossMagicBurst(victim, source, rollDoubleDamage(victim, source, amount));
    }

    public static boolean isUltimateBowHeal(LivingEntity victim, DamageSource source) {
        return victim instanceof Player && UltimateGearHelper.isUltimateBowArrow(source.getDirectEntity());
    }

    private static float rollDoubleDamage(LivingEntity victim, DamageSource source, float amount) {
        if (RoyalGuardianSwordAbilities.isApplyingSecondaryDamage()) {
            return amount;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker)
                || !attacker.getAttributes().hasAttribute(AntarchyObjects.DOUBLE_DAMAGE_CHANCE.get())) {
            return amount;
        }
        double chance = attacker.getAttributeValue(AntarchyObjects.DOUBLE_DAMAGE_CHANCE.get());
        if (chance <= 0.0D || attacker.getRandom().nextDouble() >= chance) {
            return amount;
        }
        if (victim.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, victim.blockPosition(),
                    AntarchySoundEvents.NIGHTMARE_BITE.get(),
                    SoundSource.PLAYERS, 0.9F, 0.85F + victim.getRandom().nextFloat() * 0.3F);
            serverLevel.sendParticles(
                    new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.55F, 0.0F, 0.05F), 1.4F),
                    victim.getX(), victim.getY() + victim.getBbHeight() * 0.5D, victim.getZ(),
                    30, 0.4D, 0.5D, 0.4D, 0.15D);
        }
        return amount * 2.0F;
    }

    private static float capBossMagicBurst(LivingEntity boss, DamageSource source, float amount) {
        if (!boss.is(AntarchyTags.Entities.SPELL_RESISTANT_BOSS) || !BossCombatUtil.isMagicBurstSource(source)) {
            return amount;
        }

        float maxHealth = boss.getMaxHealth();
        float capped = Math.min(amount, maxHealth * (float) AntarchySettings.bossMagicPerHitCapFraction());
        float windowCap = maxHealth * (float) AntarchySettings.bossMagicWindowCapFraction();
        float remainingBudget = BossCombatUtil.remainingWindowBudget(boss, windowCap);
        boolean breachedWindow = capped > remainingBudget;
        if (breachedWindow) {
            capped = Math.max(0.0F, remainingBudget);
        }

        BossCombatUtil.trackMagicBurstWindow(boss, capped, AntarchySettings.bossMagicWindowTicks());

        if (breachedWindow
                && BossCombatUtil.recordMagicWindowBreach(boss) >= AntarchySettings.bossMagicWardTriggerBreaches()) {
            BossCombatUtil.triggerMagicWard(boss, AntarchySettings.bossMagicWardDurationTicks());
        }
        return capped;
    }
}
