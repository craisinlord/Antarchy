package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity.AttackType;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity.HardenPhase;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class EmperorScorpionEncounter {
    private static final double ENCOUNTER_LEASH_RADIUS = 96.0D;
    private static final double HOME_REACHED_RADIUS = 9.0D;
    private static final double IDLE_HOME_DRIFT_RADIUS = 16.0D;
    private static final double RESET_PARTICIPANT_RADIUS = 32.0D;
    private static final int RESET_DELAY_TICKS = 240;
    private static final double HOME_RETURN_SPEED = 1.0D;
    private static final int HOME_REPATH_INTERVAL_TICKS = 20;
    private final EmperorScorpionEntity emperor;
    private int homeRepathCooldown;

    EmperorScorpionEncounter(EmperorScorpionEntity emperor) {
        this.emperor = emperor;
    }

    void tickEncounterState() {
        if (this.emperor.encounterHome == null) {
            this.emperor.encounterHome = this.emperor.blockPosition();
        }

        LivingEntity target = this.emperor.getTarget();
        if (this.emperor.leashReturning || !this.isValidEncounterTarget(target)) {
            if (target != null) {
                this.emperor.setTarget(null);
            }
            target = null;
        }

        if (target != null) {
            this.emperor.encounterActive = true;
            this.emperor.disengageTicks = 0;
            this.homeRepathCooldown = 0;
            if (this.isOutsideLeashRadius() && !this.emperor.isAttackLocked() && !this.emperor.isActionBlocked()) {
                this.emperor.leashReturning = true;
                this.emperor.setTarget(null);
                this.emperor.getNavigation().stop();
                this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.5F, 0.8F);
            }
            return;
        }

        if (this.emperor.isAttackLocked() || this.emperor.isActionBlocked()) {
            return;
        }

        if (!this.emperor.encounterActive) {
            this.emperor.disengageTicks = 0;
            if (this.emperor.distanceToSqr(Vec3.atCenterOf(this.emperor.encounterHome)) > IDLE_HOME_DRIFT_RADIUS * IDLE_HOME_DRIFT_RADIUS) {
                this.navigateHome();
            }
            return;
        }

        boolean atHome = this.isAtEncounterHome();
        if (!atHome) {
            this.navigateHome();
        }
        if (!this.emperor.leashReturning && this.hasResetBlockingPlayerNearby()) {
            this.emperor.disengageTicks = 0;
            return;
        }
        this.emperor.disengageTicks++;
        if (this.emperor.disengageTicks >= RESET_DELAY_TICKS || (this.emperor.leashReturning && atHome)) {
            this.resetEncounter(true);
        }
    }

    private boolean hasResetBlockingPlayerNearby() {
        double rangeSqr = RESET_PARTICIPANT_RADIUS * RESET_PARTICIPANT_RADIUS;
        for (Player player : this.emperor.level().players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceToSqr(this.emperor) <= rangeSqr) {
                return true;
            }
        }
        return false;
    }

    boolean isValidEncounterTarget(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || !target.level().equals(this.emperor.level())) {
            return false;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (this.emperor.encounterHome == null) {
            return true;
        }
        return target.distanceToSqr(Vec3.atCenterOf(this.emperor.encounterHome)) <= ENCOUNTER_LEASH_RADIUS * ENCOUNTER_LEASH_RADIUS;
    }

    private boolean isAtEncounterHome() {
        if (this.emperor.encounterHome == null) {
            return true;
        }
        return this.emperor.distanceToSqr(Vec3.atCenterOf(this.emperor.encounterHome)) <= HOME_REACHED_RADIUS;
    }

    private boolean isOutsideLeashRadius() {
        if (this.emperor.encounterHome == null) {
            return false;
        }
        return this.emperor.distanceToSqr(Vec3.atCenterOf(this.emperor.encounterHome)) > ENCOUNTER_LEASH_RADIUS * ENCOUNTER_LEASH_RADIUS;
    }

    private void navigateHome() {
        if (this.emperor.encounterHome == null) {
            return;
        }
        Vec3 homeCenter = Vec3.atCenterOf(this.emperor.encounterHome);
        if (this.homeRepathCooldown > 0) {
            this.homeRepathCooldown--;
            return;
        }
        this.homeRepathCooldown = HOME_REPATH_INTERVAL_TICKS;
        this.emperor.getNavigation().moveTo(homeCenter.x, homeCenter.y, homeCenter.z, HOME_RETURN_SPEED);
    }

    private void resetEncounter(boolean restoreHealth) {
        this.emperor.resetAttackState();
        this.emperor.getNavigation().stop();
        this.emperor.setTarget(null);
        this.emperor.setAggressive(false);
        this.emperor.setHardenPhase(HardenPhase.NONE);
        this.emperor.hardenCastTicks = 0;
        this.emperor.hardenCastTotalTicks = 0;
        this.emperor.hardenCastSpawnTicks = 0;
        this.emperor.hardenStateTicks = 0;
        this.emperor.hardenDurationTicks = 0;
        this.emperor.hardenHealTicks = 0;
        this.emperor.hardenSummonedScorpions = 0;
        this.emperor.disengageTicks = 0;
        this.emperor.previousAttack = AttackType.NONE;
        this.emperor.phaseTwo = false;
        this.emperor.phaseTransitionTicks = 0;
        this.emperor.attackRecoveryTicks = 0;
        this.emperor.venomCooldownTicks = 0;
        this.emperor.venomPressureTicks = 0;
        this.emperor.encounterActive = false;
        this.emperor.leashReturning = false;
        this.emperor.hasTakenDamage = false;
        this.emperor.hardenCooldownTicks = this.emperor.hardenCooldown();
        this.playReturnEffects();
        if (restoreHealth) {
            this.emperor.setHealth(this.emperor.getMaxHealth());
        }
        this.discardOwnedScorpions();
        if (this.emperor.encounterHome != null && !this.isAtEncounterHome()) {
            Vec3 homeCenter = Vec3.atCenterOf(this.emperor.encounterHome);
            this.emperor.moveTo(homeCenter.x, homeCenter.y, homeCenter.z, this.emperor.getYRot(), this.emperor.getXRot());
            this.emperor.setDeltaMovement(Vec3.ZERO);
            this.playReturnEffects();
        }
    }

    private void playReturnEffects() {
        if (this.emperor.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this.emperor, ParticleTypes.HAPPY_VILLAGER), this.emperor.getX(), this.emperor.getY() + this.emperor.getBbHeight() * 0.5D, this.emperor.getZ(),
                    30, this.emperor.getBbWidth() * 0.4D, this.emperor.getBbHeight() * 0.4D, this.emperor.getBbWidth() * 0.4D, 0.02D);
            serverLevel.sendParticles(GlimmerEchoes.particle(this.emperor, ParticleTypes.POOF), this.emperor.getX(), this.emperor.getY() + 0.5D, this.emperor.getZ(),
                    30, this.emperor.getBbWidth() * 0.4D, 0.3D, this.emperor.getBbWidth() * 0.4D, 0.03D);
        }
        this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.5F, 0.6F);
    }

    void discardOwnedScorpions() {
        if (!(this.emperor.level() instanceof ServerLevel serverLevel)) {
            this.emperor.summonedScorpionIds.clear();
            return;
        }
        UUID ownerId = this.emperor.getUUID();
        for (UUID scorpionId : Set.copyOf(this.emperor.summonedScorpionIds)) {
            Entity entity = serverLevel.getEntity(scorpionId);
            if (entity instanceof ScorpionEntity scorpion && scorpion.isAlive() && scorpion.isSummonedFor(ownerId)) {
                scorpion.remove(Entity.RemovalReason.DISCARDED);
            }
        }
        this.emperor.level().getEntitiesOfClass(
                ScorpionEntity.class,
                this.emperor.getBoundingBox().inflate(EmperorScorpionEntity.NEARBY_SCORPION_CHECK_RADIUS * 2.0D),
                scorpion -> scorpion.isAlive() && scorpion.isSummonedFor(ownerId)
        ).forEach(scorpion -> scorpion.remove(Entity.RemovalReason.DISCARDED));
        this.emperor.summonedScorpionIds.clear();
    }
}
