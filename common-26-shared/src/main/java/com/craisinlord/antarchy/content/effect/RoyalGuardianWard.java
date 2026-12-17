package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.content.item.RoyalGuardianArmorItem;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

public final class RoyalGuardianWard {
    private static final DustParticleOptions GOLD = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 1.0F, 0.78F, 0.23F), 1.0F);
    private static final int SPARKS = 14;
    private static final double SPARK_DISTANCE = 0.75D;

    private RoyalGuardianWard() {
    }

    public static boolean stops(Player player, DamageSource source) {
        if (source.getDirectEntity() == null && source.getEntity() == null || source.getEntity() == player
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        double chance = RoyalGuardianArmorItem.noDamageChance(player);
        return chance > 0.0D && player.getRandom().nextDouble() < chance;
    }

    public static void show(ServerLevel level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 1.7F);
        for (int i = 0; i < SPARKS; i++) {
            double angle = Math.PI * 2.0D * i / SPARKS;
            level.sendParticles(GOLD, player.getX() + Math.cos(angle) * SPARK_DISTANCE, player.getY() + player.getBbHeight() * 0.45D,
                    player.getZ() + Math.sin(angle) * SPARK_DISTANCE, 1, 0.0D, 0.15D, 0.0D, 0.0D);
        }
    }
}
