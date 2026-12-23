package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class RoyalTuning {
    private static final double NORMAL_VOLUME = 4.5D;
    private static final double NEAREST_RANGE = 32.0D;

    private RoyalTuning() {
    }

    public static float loud(float volume) {
        return (float) (volume * AntarchySettings.royalBossSoundVolume() / NORMAL_VOLUME);
    }

    static void join(LivingEntity boss) {
        if (boss.getHealth() < boss.getMaxHealth()) {
            return;
        }
        int extra = AntarchySettings.royalBossMultiplayerScalingEnabled() ? extraPlayers(boss) : 0;
        RoyalScaling.set(boss.getAttribute(Attributes.MAX_HEALTH), extra * AntarchySettings.royalBossHealthPerAdditionalPlayer());
        RoyalScaling.set(boss.getAttribute(Attributes.ATTACK_DAMAGE), extra * AntarchySettings.royalBossDamagePerAdditionalPlayer());
        boss.setHealth(boss.getMaxHealth());
    }

    static void configure(LivingEntity boss, double health, double damage, double armor) {
        if (boss.level().isClientSide()) {
            return;
        }
        float left = boss.getMaxHealth() > 0.0F ? boss.getHealth() / boss.getMaxHealth() : 1.0F;
        base(boss.getAttribute(Attributes.MAX_HEALTH), health);
        base(boss.getAttribute(Attributes.ATTACK_DAMAGE), damage);
        base(boss.getAttribute(Attributes.ARMOR), armor);
        boss.setHealth(boss.getMaxHealth() * left);
    }

    static boolean grow(LivingEntity boss) {
        if (!AntarchySettings.royalBossMultiplayerScalingEnabled() || boss.isDeadOrDying()) {
            return false;
        }
        AttributeInstance health = boss.getAttribute(Attributes.MAX_HEALTH);
        int extra = extraPlayers(boss);
        double wanted = extra * AntarchySettings.royalBossHealthPerAdditionalPlayer();
        if (health == null || wanted <= RoyalScaling.amount(health) + 1.0E-6D) {
            return false;
        }
        float left = boss.getHealth() / boss.getMaxHealth();
        RoyalScaling.set(health, wanted);
        AttributeInstance damage = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        double hits = extra * AntarchySettings.royalBossDamagePerAdditionalPlayer();
        if (damage != null && hits > RoyalScaling.amount(damage)) {
            RoyalScaling.set(damage, hits);
        }
        boss.setHealth(boss.getMaxHealth() * left);
        return true;
    }

    private static void base(@Nullable AttributeInstance attribute, double value) {
        if (attribute != null && attribute.getBaseValue() != value) {
            attribute.setBaseValue(value);
        }
    }

    static void undoOldScaling(LivingEntity boss, int players) {
        AttributeInstance health = boss.getAttribute(Attributes.MAX_HEALTH);
        if (players < 2 || health == null) {
            return;
        }
        health.setBaseValue(health.getBaseValue() / (1.0D + (players - 1) * AntarchySettings.royalBossHealthPerAdditionalPlayer()));
        boss.setHealth(boss.getHealth());
    }

    private static int extraPlayers(LivingEntity boss) {
        double range = Math.max(NEAREST_RANGE, boss.getAttributeValue(Attributes.FOLLOW_RANGE));
        int players = 0;
        for (Player player : boss.level().players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceToSqr(boss) <= range * range) {
                players++;
            }
        }
        return Math.max(0, Math.min(players, AntarchySettings.royalBossScalingMaxPlayers()) - 1);
    }
}
