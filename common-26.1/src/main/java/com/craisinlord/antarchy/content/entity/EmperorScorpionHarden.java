package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity.AttackType;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity.HardenPhase;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

final class EmperorScorpionHarden {
    private static final int HARDEN_CAST_WINDUP_TICKS = 20;
    private static final int HARDEN_CAST_CAPPED_TICKS = 30;
    private static final double HARDEN_CAST_MAX_RANGE = 32.0D;
    private static final double HARDEN_END_BURST_RADIUS = 7.0D;
    private static final float HARDEN_END_BURST_DAMAGE_FRACTION = 0.5F;
    private static final int HARDEN_START_TICKS = 11;
    private static final int HARDEN_END_TICKS = 20;
    private static final int HARDEN_HEAL_INTERVAL_TICKS = 20;
    private static final float HARDEN_HEAL_AMOUNT = 2.0F;
    private static final int HARDEN_MIN_DURATION_TICKS = 100;
    private static final int HARDEN_MAX_DURATION_TICKS = 200;
    private static final int GLIMMER_PULSE_INTERVAL_TICKS = 40;
    private static final int GLIMMER_PULSE_TELEGRAPH_TICKS = 15;
    private static final double GLIMMER_PULSE_RADIUS = 6.0D;
    private static final float GLIMMER_PULSE_DAMAGE_FRACTION = 0.4F;
    private final EmperorScorpionEntity emperor;
    private int glimmerPulseTicks;

    EmperorScorpionHarden(EmperorScorpionEntity emperor) {
        this.emperor = emperor;
    }

    private int maxSummonedScorpions() {
        return AntarchySettings.emperorScorpionMaxSummonedScorpions() + this.emperor.extraScorpions();
    }

    private void tickGlimmerPulse() {
        if (this.glimmerPulseTicks <= 0) {
            this.glimmerPulseTicks = GLIMMER_PULSE_INTERVAL_TICKS;
        }
        this.glimmerPulseTicks--;
        if (this.emperor.level() instanceof ServerLevel serverLevel
                && this.glimmerPulseTicks > 0
                && this.glimmerPulseTicks <= GLIMMER_PULSE_TELEGRAPH_TICKS
                && this.glimmerPulseTicks % 5 == 0) {
            double progress = 1.0D - this.glimmerPulseTicks / (double) GLIMMER_PULSE_TELEGRAPH_TICKS;
            GlimmerEchoes.ring(serverLevel, this.emperor.position(), 1.5D + GLIMMER_PULSE_RADIUS * progress, 32);
        }
        if (this.glimmerPulseTicks == 0) {
            this.applyGlimmerPulse();
        }
    }

    private void applyGlimmerPulse() {
        if (!(this.emperor.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        float damage = (float) this.emperor.getAttributeValue(Attributes.ATTACK_DAMAGE) * GLIMMER_PULSE_DAMAGE_FRACTION;
        double rangeSqr = GLIMMER_PULSE_RADIUS * GLIMMER_PULSE_RADIUS;
        for (ServerPlayer player : serverLevel.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || player.distanceToSqr(this.emperor) > rangeSqr) {
                continue;
            }
            if (player.hurtServer(serverLevel, AntarchyDamageSources.emperorScorpionSting(serverLevel, this.emperor), damage)) {
                Vec3 offset = player.position().subtract(this.emperor.position());
                Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
                if (horizontal.lengthSqr() > 1.0E-4D) {
                    horizontal = horizontal.normalize();
                    player.push(horizontal.x * 1.1D, 0.4D, horizontal.z * 1.1D);
                    player.hurtMarked = true;
                }
            }
        }
        GlimmerEchoes.ring(serverLevel, this.emperor.position(), GLIMMER_PULSE_RADIUS, 48);
        this.emperor.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.6F);
    }

    void tickHardenState() {
        if (this.emperor.phaseTransitionTicks > 0) {
            return;
        }
        if (this.emperor.getHardenPhase() == HardenPhase.NONE) {
            LivingEntity target = this.emperor.getTarget();
            if (target == null || !target.isAlive()) {
                return;
            }
            if (this.emperor.hardenCooldownTicks > 0) {
                this.emperor.hardenCooldownTicks--;
                return;
            }
            if (!this.emperor.isAttackLocked() && this.emperor.distanceToSqr(target) <= HARDEN_CAST_MAX_RANGE * HARDEN_CAST_MAX_RANGE) {
                this.beginHardenCast();
            }
            return;
        }

        this.emperor.getNavigation().stop();
        this.emperor.setSpeed(0.0F);
        this.emperor.setZza(0.0F);

        switch (this.emperor.getHardenPhase()) {
            case CASTING -> {
                int elapsed = this.emperor.hardenCastTotalTicks - this.emperor.hardenCastTicks;
                boolean atCap = this.emperor.summons.countOwnedNearbyScorpionMinions() >= this.emperor.maxNearbyScorpions();
                if (atCap && elapsed >= HARDEN_CAST_CAPPED_TICKS) {
                    this.beginHardening();
                    return;
                }
                if (elapsed >= HARDEN_CAST_WINDUP_TICKS
                        && (elapsed - HARDEN_CAST_WINDUP_TICKS) % this.emperor.hardenCastSpawnTicks == 0
                        && this.emperor.hardenSummonedScorpions < this.maxSummonedScorpions()
                        && !atCap) {
                    if (this.emperor.summons.summonScorpionMinion()) {
                        this.emperor.hardenSummonedScorpions++;
                    }
                    if (this.emperor.hardenSummonedScorpions >= this.maxSummonedScorpions()) {
                        this.beginHardening();
                        return;
                    }
                }
                if (--this.emperor.hardenCastTicks <= 0) {
                    this.beginHardening();
                }
            }
            case START -> {
                if (--this.emperor.hardenStateTicks <= 0) {
                    this.beginHardened();
                }
            }
            case ACTIVE -> {
                GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
                Vec3 motion = GravityRotationUtil.vecWorldToPlayer(this.emperor.getDeltaMovement(), direction);
                this.emperor.setDeltaMovement(GravityRotationUtil.vecPlayerToWorld(0.0D, motion.y, 0.0D, direction));
                if (--this.emperor.hardenDurationTicks <= 0) {
                    this.beginHardeningEnd();
                    return;
                }
                if (--this.emperor.hardenHealTicks <= 0) {
                    this.emperor.hardenHealTicks = HARDEN_HEAL_INTERVAL_TICKS;
                    this.emperor.heal(HARDEN_HEAL_AMOUNT);
                }
                if (this.emperor.isGlimmerEcho()) {
                    this.tickGlimmerPulse();
                }
            }
            case END -> {
                GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
                Vec3 motion = GravityRotationUtil.vecWorldToPlayer(this.emperor.getDeltaMovement(), direction);
                this.emperor.setDeltaMovement(GravityRotationUtil.vecPlayerToWorld(0.0D, motion.y, 0.0D, direction));
                this.tickHardenEndBurst();
                if (--this.emperor.hardenStateTicks <= 0) {
                    this.emperor.setHardenPhase(HardenPhase.NONE);
                    this.emperor.hardenCooldownTicks = this.emperor.hardenCooldown();
                }
            }
        }
    }

    private void tickHardenEndBurst() {
        if (!this.emperor.phaseTwo || !(this.emperor.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.emperor.hardenStateTicks > 1 && this.emperor.hardenStateTicks % 5 == 0) {
            double progress = 1.0D - this.emperor.hardenStateTicks / (double) HARDEN_END_TICKS;
            this.emperor.sendRing(serverLevel, ParticleTypes.CRIT, 1.5D + (HARDEN_END_BURST_RADIUS - 1.5D) * progress);
        }
        if (this.emperor.hardenStateTicks != 1) {
            return;
        }
        float damage = (float) this.emperor.getAttributeValue(Attributes.ATTACK_DAMAGE) * HARDEN_END_BURST_DAMAGE_FRACTION;
        double rangeSqr = HARDEN_END_BURST_RADIUS * HARDEN_END_BURST_RADIUS;
        for (ServerPlayer player : serverLevel.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()
                    || player.distanceToSqr(this.emperor) > rangeSqr || !this.emperor.hasLineOfSight(player)) {
                continue;
            }
            if (player.hurtServer(serverLevel, AntarchyDamageSources.emperorScorpionSting(serverLevel, this.emperor), damage)) {
                this.emperor.pushAway(player, 1.1D, 0.4D);
            }
        }
        this.emperor.sendRing(serverLevel, ParticleTypes.CRIT, HARDEN_END_BURST_RADIUS);
        this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.6F, 0.6F);
    }

    private void beginHardenCast() {
        this.emperor.setHardenPhase(HardenPhase.CASTING);
        this.emperor.hardenCastTotalTicks = Math.max(HARDEN_CAST_WINDUP_TICKS + 1, AntarchySettings.emperorScorpionSummonIntervalTicks());
        this.emperor.hardenCastTicks = this.emperor.hardenCastTotalTicks;
        this.emperor.hardenCastSpawnTicks = Math.max(1, (this.emperor.hardenCastTotalTicks - HARDEN_CAST_WINDUP_TICKS) / Math.max(1, this.maxSummonedScorpions()));
        this.emperor.hardenStateTicks = 0;
        this.emperor.hardenDurationTicks = 0;
        this.emperor.hardenHealTicks = 0;
        this.emperor.hardenSummonedScorpions = 0;
        this.emperor.resetAttackState();
        this.emperor.previousAttack = AttackType.NONE;
        this.emperor.getNavigation().stop();
        this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.5F, 0.75F);
    }

    private void beginHardening() {
        this.emperor.setHardenPhase(HardenPhase.START);
        this.emperor.hardenStateTicks = HARDEN_START_TICKS;
        this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.0F, 0.95F + this.emperor.getRandom().nextFloat() * 0.05F);
        this.emperor.setAggressive(false);
    }

    private void beginHardened() {
        this.emperor.setHardenPhase(HardenPhase.ACTIVE);
        this.emperor.hardenDurationTicks = HARDEN_MIN_DURATION_TICKS + this.emperor.getRandom().nextInt(HARDEN_MAX_DURATION_TICKS - HARDEN_MIN_DURATION_TICKS + 1);
        this.emperor.hardenHealTicks = HARDEN_HEAL_INTERVAL_TICKS;
        this.glimmerPulseTicks = GLIMMER_PULSE_INTERVAL_TICKS;
    }

    private void beginHardeningEnd() {
        this.emperor.setHardenPhase(HardenPhase.END);
        this.emperor.hardenStateTicks = HARDEN_END_TICKS;
        this.emperor.setAggressive(false);
    }
}
