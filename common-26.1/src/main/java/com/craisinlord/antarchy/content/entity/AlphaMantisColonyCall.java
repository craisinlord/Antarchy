package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

final class AlphaMantisColonyCall {
    private static final int GLIMMER_EXTRA_MINIONS_PER_WAVE = 1;
    private static final int GLIMMER_EXTRA_MAX_MINIONS = 2;
    private static final double MINION_PINCER_RANGE = 4.0D;
    private static final int CALL_MAX_ALIVE_MINIONS = 1;
    private static final int CALL_PHASE_ONE_CAP = 3;
    private static final int MINION_SPAWN_ATTEMPTS = 8;
    private static final double MINION_SPAWN_MIN_DISTANCE = 4.0D;
    private static final double MINION_SPAWN_RANDOM_DISTANCE = 3.0D;
    private static final double OWNED_MINION_SCAN_RANGE = 64.0D;
    private final AlphaMantisEntity alpha;

    AlphaMantisColonyCall(AlphaMantisEntity alpha) {
        this.alpha = alpha;
    }

    private int minionCap() {
        int configured = AntarchySettings.alphaMantisMaxMinions();
        int cap = this.alpha.halfHealthTransitionComplete ? configured : Math.min(CALL_PHASE_ONE_CAP, configured);
        return cap + (this.alpha.isGlimmerEcho() ? GLIMMER_EXTRA_MAX_MINIONS : 0);
    }

    List<MantisEntity> ownedMinions() {
        UUID ownerId = this.alpha.getUUID();
        return this.alpha.level().getEntitiesOfClass(MantisEntity.class, this.alpha.getBoundingBox().inflate(OWNED_MINION_SCAN_RANGE),
                mantis -> mantis.isAlive() && mantis.isOwnedBy(ownerId));
    }

    boolean canCallColony() {
        return this.minionCap() > 0 && this.ownedMinions().size() <= CALL_MAX_ALIVE_MINIONS;
    }

    boolean hasMinionNear(LivingEntity target) {
        UUID ownerId = this.alpha.getUUID();
        return !this.alpha.level().getEntitiesOfClass(MantisEntity.class, target.getBoundingBox().inflate(MINION_PINCER_RANGE),
                mantis -> mantis.isAlive() && mantis.isOwnedBy(ownerId)).isEmpty();
    }

    void summonWave(@Nullable LivingEntity target) {
        this.alpha.summonCooldownTicks = this.alpha.halfHealthTransitionComplete
                ? (int) Math.round(this.alpha.summonIntervalTicks() * AlphaMantisEntity.PHASE_TWO_TEMPO)
                : this.alpha.summonIntervalTicks();
        if (!(this.alpha.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int waveSize = 2 + this.alpha.getRandom().nextInt(2) + (this.alpha.isGlimmerEcho() ? GLIMMER_EXTRA_MINIONS_PER_WAVE : 0);
        int toSummon = Math.min(waveSize, this.minionCap() - this.ownedMinions().size());
        int summoned = 0;
        for (int i = 0; i < toSummon; i++) {
            if (this.spawnMinion(serverLevel, target)) {
                summoned++;
            }
        }
        if (summoned > 0) {
            this.alpha.playSound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 2.0F, 0.6F);
        }
    }

    private boolean spawnMinion(ServerLevel serverLevel, @Nullable LivingEntity target) {
        MantisEntity minion = AntarchyObjects.MANTIS.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
        if (minion == null) {
            return false;
        }
        for (int attempt = 0; attempt < MINION_SPAWN_ATTEMPTS; attempt++) {
            double angle = this.alpha.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = MINION_SPAWN_MIN_DISTANCE + this.alpha.getRandom().nextDouble() * MINION_SPAWN_RANDOM_DISTANCE;
            double x = this.alpha.getX() + Math.cos(angle) * distance;
            double z = this.alpha.getZ() + Math.sin(angle) * distance;
            minion.snapTo(x, this.alpha.getY() + 0.5D, z, this.alpha.getRandom().nextFloat() * 360.0F, 0.0F);
            if (!serverLevel.noCollision(minion) || serverLevel.containsAnyLiquid(minion.getBoundingBox())) {
                continue;
            }
            minion.setAlphaOwner(this.alpha);
            GlimmerEchoes.markSummon(this.alpha, minion);
            minion.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(minion.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
            minion.setTarget(target);
            serverLevel.addFreshEntity(minion);
            serverLevel.sendParticles(GlimmerEchoes.particle(this.alpha, ParticleTypes.POOF), minion.getX(), minion.getY() + 0.5D, minion.getZ(), 8, 0.5D, 0.3D, 0.5D, 0.02D);
            return true;
        }
        minion.discard();
        return false;
    }
}
