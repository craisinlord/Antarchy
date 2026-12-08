package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class RoyalExcavation {
    private static final String EXCAVATION_ID = "royal_excavation";
    private static final int EXCAVATION_TRIGGER_TICKS = 100;
    private static final int EXCAVATION_WINDUP_TICKS = 24;
    private static final int EXCAVATION_COOLDOWN_TICKS = 200;
    private static final double EXCAVATION_RANGE = 72.0D;
    private static final double EXCAVATION_RADIUS = 2.5D;
    private static final double EXCAVATION_DEPTH = 10.0D;
    private static final int EXCAVATION_MAX_BLOCKS = 20;
    private static final double EXCAVATION_CONCEALED_DAMAGE = 5.0D;
    private final RoyalBossEntity boss;

    RoyalExcavation(RoyalBossEntity boss) {
        this.boss = boss;
    }

    void tickRoyalConcealedTarget(LivingEntity target) {
        if (!(this.boss.level() instanceof ServerLevel level) || this.boss.tickCount % 10 != 0) {
            return;
        }
        if (this.boss.distanceToSqr(target) > EXCAVATION_RANGE * EXCAVATION_RANGE || this.royalCanSeeTarget(target)) {
            this.boss.royalConcealedTicks = 0;
            return;
        }
        this.boss.royalConcealedTicks += 10;
        if (this.boss.royalConcealedTicks < EXCAVATION_TRIGGER_TICKS
                || this.boss.recoveryWindowTicks > 0
                || !this.boss.attackScheduler.ready(EXCAVATION_ID, RoyalAttackLane.SUMMON)) {
            return;
        }
        RoyalHead head = this.boss.heads[RoyalHead.Slot.CENTER.ordinal()];
        LivingEntity committedTarget = target;
        if (this.boss.beginRoyalAttack(EXCAVATION_ID, RoyalAttackLane.SUMMON, EXCAVATION_COOLDOWN_TICKS,
                EXCAVATION_WINDUP_TICKS, 1, 10, new RoyalAttackScheduler.Action() {
                    @Override
                    public void onStart() {
                        if (head.readyToAttack()) {
                            RoyalExcavation.this.boss.triggerAnim(head.slot().controllerName(), "shoot");
                        }
                        RoyalExcavation.this.boss.playRoyalSound(RoyalExcavation.this.boss.royalBeamStartSound(head), 0.8F);
                    }

                    @Override
                    public void onWindup(int elapsedTicks, int remainingTicks) {
                        if (committedTarget.isAlive() && committedTarget.level() == level && elapsedTicks % 2 == 0) {
                            RoyalExcavation.this.sendRoyalExcavationTelegraph(level, committedTarget);
                        }
                    }

                    @Override
                    public void onActive(int elapsedTicks) {
                        RoyalExcavation.this.performRoyalExcavation(level, committedTarget);
                    }
                })) {
            this.boss.royalConcealedTicks = 0;
        }
    }

    private boolean royalCanSeeTarget(LivingEntity target) {
        Vec3 targetEye = target.getEyePosition();
        if (this.clearRoyalSightLine(this.boss.getEyePosition(), targetEye)) {
            return true;
        }
        for (RoyalHead head : this.boss.heads) {
            if (this.clearRoyalSightLine(this.boss.headAnchor(head), targetEye)) {
                return true;
            }
        }
        return false;
    }

    private boolean clearRoyalSightLine(Vec3 from, Vec3 to) {
        return this.boss.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss))
                .getType() == HitResult.Type.MISS;
    }

    private void sendRoyalExcavationTelegraph(ServerLevel level, LivingEntity target) {
        Vec3 origin = this.boss.headAnchor(this.boss.heads[RoyalHead.Slot.CENTER.ordinal()]);
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 line = targetCenter.subtract(origin);
        double length = line.length();
        if (length > 1.0E-3D) {
            Vec3 direction = line.scale(1.0D / length);
            for (double walked = 0.0D; walked <= length; walked += 2.0D) {
                Vec3 point = origin.add(direction.scale(walked));
                level.sendParticles(this.boss.royalParticle(ParticleTypes.ELECTRIC_SPARK), point.x, point.y, point.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
        for (int index = 0; index < 20; index++) {
            double angle = Mth.TWO_PI * index / 20.0D;
            level.sendParticles(this.boss.royalParticle(ParticleTypes.END_ROD),
                    targetCenter.x + Math.cos(angle) * EXCAVATION_RADIUS, targetCenter.y,
                    targetCenter.z + Math.sin(angle) * EXCAVATION_RADIUS,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void performRoyalExcavation(ServerLevel level, LivingEntity target) {
        if (!target.isAlive() || target.level() != level) {
            return;
        }
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 origin = this.boss.headAnchor(this.boss.heads[RoyalHead.Slot.CENTER.ordinal()]);
        Vec3 toward = origin.subtract(targetCenter);
        double length = toward.length();
        Vec3 direction = length > 1.0E-4D ? toward.scale(1.0D / length) : Vec3.ZERO;
        double depth = Math.min(length, EXCAVATION_DEPTH);
        for (double step = 1.5D; step <= depth; step += EXCAVATION_RADIUS) {
            Vec3 center = targetCenter.add(direction.scale(step));
            if (!this.boss.isGlimmerEcho()) {
                RoyalBlockDestruction.destroySphere(level, this.boss, center, EXCAVATION_RADIUS, EXCAVATION_MAX_BLOCKS,
                        RoyalBossEntity.OBSTRUCTION_CLEAR_MAX_RESISTANCE, RoyalBossEntity.OBSTRUCTION_CLEAR_DROP_CHANCE);
            }
            level.sendParticles(this.boss.royalParticle(ParticleTypes.EXPLOSION), center.x, center.y, center.z, 1, 0.4D, 0.4D, 0.4D, 0.0D);
        }
        level.playSound(null, targetCenter.x, targetCenter.y, targetCenter.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
        if (!this.royalCanSeeTarget(target)) {
            target.hurt(this.boss.damageSources().indirectMagic(this.boss, this.boss),
                    this.boss.scaleRoyalDamage(EXCAVATION_CONCEALED_DAMAGE));
        }
    }
}
