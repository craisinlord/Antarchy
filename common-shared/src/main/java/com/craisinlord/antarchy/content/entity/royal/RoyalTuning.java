package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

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
