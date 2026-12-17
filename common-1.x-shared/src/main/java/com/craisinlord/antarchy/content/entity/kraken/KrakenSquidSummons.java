package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class KrakenSquidSummons {
    private static final double FIGHT_RANGE = 128.0D;
    private static final int MASS_COUNT = 10;
    private static final int AREA_CAP = 4;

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

        int count = 0;
        if (AntarchySettings.krakenSquidSpawnEnabled()) {
            int chanceDenominator = requireBadOmen ? Math.max(1, 100 / badOmenLevel) : 100;
            if (serverLevel.random.nextInt(chanceDenominator) == 0) {
                count += 1;
            }
        }
        if (AntarchySettings.krakenMassSpawnEnabled() && serverLevel.random.nextInt(500) == 0) {
            count += MASS_COUNT;
        }
        if (count == 0 || !serverLevel.getEntitiesOfClass(KrakenEntity.class, entity.getBoundingBox().inflate(FIGHT_RANGE), KrakenEntity::isAlive).isEmpty()) {
            return;
        }
        spawnKrakens(serverLevel, entity.blockPosition(), Math.min(count, AREA_CAP));
    }

    private static int badOmenLevel(Player player) {
        MobEffectInstance effect = player.getEffect(MobEffects.BAD_OMEN);
        return effect != null ? effect.getAmplifier() + 1 : 0;
    }

    public static void spawnKrakens(ServerLevel level, BlockPos origin, int count) {
        for (int i = 0; i < count; i++) {
            KrakenEntity.summon(level, findKrakenSpawnPos(level, origin), 0, null, false);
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
