package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity.AlphaAction;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AlphaMantisEncounter {
    private static final double ENCOUNTER_HOME_RADIUS = 40.0D;
    private static final double ENCOUNTER_LEASH_RADIUS = 96.0D;
    private static final double FORCED_RETURN_RADIUS = 144.0D;
    private static final int RESET_DELAY_TICKS = 300;
    private static final int RETURN_TIMEOUT_TICKS = 300;
    private static final double PARTICIPANT_RANGE = 48.0D;
    private static final double HOME_RETURN_SPEED = 1.05D;
    private static final int HOME_REPATH_INTERVAL_TICKS = 20;
    private final AlphaMantisEntity alpha;
    private int homeRepathCooldown;
    private int returnTicks;

    AlphaMantisEncounter(AlphaMantisEntity alpha) {
        this.alpha = alpha;
    }

    void tickEncounterState() {
        if (this.alpha.encounterHome == null) {
            this.alpha.encounterHome = this.alpha.blockPosition();
        }

        LivingEntity target = this.alpha.getTarget();
        if (!this.isValidEncounterTarget(target)) {
            if (target != null) {
                this.alpha.setTarget(null);
            }
            target = null;
        }

        if (this.alpha.returningHome && this.isAtEncounterHome()) {
            this.alpha.returningHome = false;
        }

        if (target != null) {
            this.alpha.encounterActive = true;
            this.alpha.disengageTicks = 0;
            this.homeRepathCooldown = 0;
            if (!this.isOutsideLeashRadius() || this.alpha.action != AlphaAction.NONE || this.alpha.isAttackLocked()) {
                return;
            }
            this.alpha.setTarget(null);
            this.alpha.returningHome = true;
            this.returnTicks = 0;
            this.announceReturn();
        }

        if (this.alpha.isAttackLocked() || this.alpha.phaseTransitionTicks > 0 || this.alpha.action != AlphaAction.NONE) {
            return;
        }

        boolean participantNearby = this.hasParticipantNearby();

        if (this.alpha.returningHome) {
            this.navigateHome();
            if (++this.returnTicks < RETURN_TIMEOUT_TICKS) {
                return;
            }
            this.returnTicks = 0;
            this.alpha.returningHome = false;
            if (participantNearby || this.alpha.isGlimmerEcho()) {
                this.alpha.disengageTicks = 0;
                return;
            }
            this.resetEncounter();
            return;
        }

        if (this.alpha.encounterActive && participantNearby) {
            this.alpha.disengageTicks = 0;
            return;
        }

        if (!this.isAtEncounterHome()) {
            this.navigateHome();
        }

        if (!this.alpha.encounterActive) {
            this.alpha.disengageTicks = 0;
            return;
        }

        if (++this.alpha.disengageTicks < RESET_DELAY_TICKS) {
            return;
        }

        this.alpha.disengageTicks = 0;
        if (!this.alpha.isGlimmerEcho()) {
            this.resetEncounter();
        }
    }

    private boolean hasParticipantNearby() {
        double rangeSqr = PARTICIPANT_RANGE * PARTICIPANT_RANGE;
        for (Player player : this.alpha.level().players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator() && player.distanceToSqr(this.alpha) <= rangeSqr) {
                return true;
            }
        }
        return false;
    }

    private void announceReturn() {
        this.alpha.playSound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 2.0F, 0.8F);
        if (this.alpha.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this.alpha, ParticleTypes.POOF), this.alpha.getX(), this.alpha.getY() + this.alpha.getBbHeight() * 0.5D, this.alpha.getZ(),
                    24, this.alpha.getBbWidth() * 0.4D, this.alpha.getBbHeight() * 0.3D, this.alpha.getBbWidth() * 0.4D, 0.03D);
        }
    }

    private boolean isValidEncounterTarget(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || !target.level().equals(this.alpha.level())) {
            return false;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (this.alpha.encounterHome == null) {
            return true;
        }
        return target.distanceToSqr(Vec3.atCenterOf(this.alpha.encounterHome)) <= ENCOUNTER_LEASH_RADIUS * ENCOUNTER_LEASH_RADIUS;
    }

    private boolean isAtEncounterHome() {
        if (this.alpha.encounterHome == null) {
            return true;
        }
        return this.alpha.distanceToSqr(Vec3.atCenterOf(this.alpha.encounterHome)) <= ENCOUNTER_HOME_RADIUS * ENCOUNTER_HOME_RADIUS;
    }

    private boolean isOutsideLeashRadius() {
        if (this.alpha.encounterHome == null) {
            return false;
        }
        return this.alpha.distanceToSqr(Vec3.atCenterOf(this.alpha.encounterHome)) > ENCOUNTER_LEASH_RADIUS * ENCOUNTER_LEASH_RADIUS;
    }

    private void navigateHome() {
        if (this.alpha.encounterHome == null) {
            return;
        }
        Vec3 homeCenter = Vec3.atCenterOf(this.alpha.encounterHome);
        if (this.homeRepathCooldown > 0) {
            this.homeRepathCooldown--;
            return;
        }
        this.homeRepathCooldown = HOME_REPATH_INTERVAL_TICKS;
        if (this.alpha.distanceToSqr(homeCenter) > FORCED_RETURN_RADIUS * FORCED_RETURN_RADIUS) {
            this.announceReturn();
            this.alpha.moveTo(homeCenter.x, this.alpha.encounterHome.getY(), homeCenter.z, this.alpha.getYRot(), this.alpha.getXRot());
            this.alpha.setDeltaMovement(Vec3.ZERO);
            this.alpha.hasImpulse = true;
            this.announceReturn();
            return;
        }
        this.alpha.getNavigation().moveTo(homeCenter.x, this.alpha.encounterHome.getY(), homeCenter.z, HOME_RETURN_SPEED);
    }

    private void resetEncounter() {
        this.announceReturn();
        this.alpha.clearAction();
        this.alpha.finishCommittedAttack();
        this.alpha.stopFlightBurst();
        this.alpha.getNavigation().stop();
        this.alpha.returningHome = false;
        this.alpha.encounterActive = false;
        this.alpha.setTarget(null);
        this.alpha.setAggressive(false);
        this.alpha.phaseTransitionTicks = 0;
        this.alpha.disengageTicks = 0;
        this.alpha.summonCooldownTicks = Math.max(1, this.alpha.summonIntervalTicks() / 2);
        this.alpha.halfHealthTransitionComplete = false;
        this.alpha.strikeCooldownTicks = 0;
        this.alpha.feintCooldownTicks = 0;
        this.alpha.pounceCooldownTicks = 0;
        this.alpha.catchCooldownTicks = 0;
        this.alpha.stalkTicks = 0;
        this.alpha.pillarTicks = 0;
        this.alpha.shieldTicks = 0;
        this.alpha.catchReady = false;
        this.alpha.previousAttack = AlphaAction.NONE;
        this.alpha.minionTokenHolder = null;
        for (MantisEntity minion : this.alpha.colonyCall.ownedMinions()) {
            minion.dismissFromAlpha();
        }
        this.alpha.setHealth(this.alpha.getMaxHealth());
        if (this.alpha.encounterHome != null) {
            Vec3 homeCenter = Vec3.atCenterOf(this.alpha.encounterHome);
            this.alpha.moveTo(homeCenter.x, this.alpha.encounterHome.getY(), homeCenter.z, this.alpha.getYRot(), this.alpha.getXRot());
            this.alpha.setDeltaMovement(Vec3.ZERO);
        }
        this.announceReturn();
    }
}
