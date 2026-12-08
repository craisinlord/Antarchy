package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;

public final class KrakenSquidSummons {
    private KrakenSquidSummons() {
    }

    public static void onSquidDeath(LivingEntity entity) {
        if (entity instanceof MissileSquidEntity missileSquid) {
            if (missileSquid.isSpawnedByKraken()) {
                return;
            }
        } else if (entity.getType() != EntityType.SQUID) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity.getKillCredit() instanceof Player killer)) {
            return;
        }

        boolean requireBadOmen = AntarchySettings.krakenRequireBadOmenToSummon();
        int badOmenLevel = badOmenLevel(killer);
        if (requireBadOmen && badOmenLevel <= 0) {
            return;
        }

        BlockPos deathPos = entity.blockPosition();
        if (AntarchySettings.krakenSquidSpawnEnabled()) {
            int chanceDenominator = requireBadOmen ? Math.max(1, 100 / badOmenLevel) : 100;
            if (serverLevel.random.nextInt(chanceDenominator) == 0) {
                spawnKrakens(serverLevel, deathPos, 1);
            }
        }
        if (AntarchySettings.krakenMassSpawnEnabled() && serverLevel.random.nextInt(500) == 0) {
            spawnKrakens(serverLevel, deathPos, 10);
        }
    }

    private static int badOmenLevel(Player player) {
        MobEffectInstance effect = player.getEffect(MobEffects.BAD_OMEN);
        return effect != null ? effect.getAmplifier() + 1 : 0;
    }

    public static void spawnKrakens(ServerLevel level, BlockPos origin, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos spawnPos = findKrakenSpawnPos(level, origin);
            KrakenEntity kraken = AntarchyObjects.KRAKEN.get().create(level);
            if (kraken == null) {
                continue;
            }
            kraken.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY() + 1.0D, spawnPos.getZ() + 0.5D,
                    level.random.nextFloat() * 360.0F, 0.0F);
            kraken.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(kraken);
        }
    }

    public static BlockPos findKrakenSpawnPos(ServerLevel level, BlockPos origin) {
        for (int attempt = 0; attempt < 20; attempt++) {
            BlockPos candidate = origin.offset(
                    level.random.nextInt(33) - 16,
                    level.random.nextInt(9) - 4,
                    level.random.nextInt(33) - 16
            );
            if (level.getFluidState(candidate).is(FluidTags.WATER)) {
                return candidate;
            }
        }
        return origin.above(3);
    }
}
