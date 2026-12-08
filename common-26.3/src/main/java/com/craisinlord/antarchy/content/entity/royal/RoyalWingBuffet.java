package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.entity.royal.RoyalBossEntity.Phase;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RoyalWingBuffet {
    private static final String WING_BUFFET_ID = "royal_wing_buffet";
    private static final int WING_BUFFET_WINDUP_TICKS = 16;
    private static final double WING_BUFFET_EXTRA_RADIUS = 5.0D;
    private static final double WING_BUFFET_BELOW = 14.0D;
    private static final double WING_BUFFET_ABOVE = 6.0D;
    private static final double WING_BUFFET_DAMAGE_SCALE = 0.85D;
    private static final double WING_BUFFET_PUSH = 2.6D;
    private static final double WING_BUFFET_LIFT = 0.75D;
    private final RoyalBossEntity boss;

    RoyalWingBuffet(RoyalBossEntity boss) {
        this.boss = boss;
    }

    private double royalDeadZoneRadius() {
        return this.boss.getBbWidth() * 0.5D + WING_BUFFET_EXTRA_RADIUS;
    }

    private boolean isInRoyalDeadZone(LivingEntity living) {
        Vec3 local = GravityRotationUtil.vecWorldToPlayer(living.position().subtract(this.boss.position()),
                GravityApi.getGravityDirection(this.boss));
        double radius = this.royalDeadZoneRadius();
        if (local.x * local.x + local.z * local.z > radius * radius
                || local.y < -WING_BUFFET_BELOW
                || local.y > this.boss.getBbHeight() + WING_BUFFET_ABOVE) {
            return false;
        }
        for (RoyalHead head : this.boss.heads) {
            if (this.boss.headWithinBiteReach(head, living)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasRoyalDeadZoneIntruder(ServerLevel level, LivingEntity primaryTarget) {
        if (!(primaryTarget instanceof Player) && this.isInRoyalDeadZone(primaryTarget)) {
            return true;
        }
        AABB area = this.boss.getBoundingBox().inflate(WING_BUFFET_EXTRA_RADIUS + 1.0D, WING_BUFFET_BELOW,
                WING_BUFFET_EXTRA_RADIUS + 1.0D);
        for (Player player : level.getEntitiesOfClass(Player.class, area,
                candidate -> candidate.isAlive() && !candidate.isSpectator() && !candidate.isCreative())) {
            if (this.boss.canDamageWithRoyalAttack(player) && this.isInRoyalDeadZone(player)) {
                return true;
            }
        }
        return false;
    }

    void tickRoyalCloseRangeAnswer(LivingEntity primaryTarget) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        boolean intruder = this.hasRoyalDeadZoneIntruder(level, primaryTarget);
        this.boss.royalDeadZoneTicks = intruder ? this.boss.royalDeadZoneTicks + 1 : Math.max(0, this.boss.royalDeadZoneTicks - 2);
        Phase phase = this.boss.phase();
        if (this.boss.royalDeadZoneTicks < this.boss.royalDeadZoneTriggerTicks(phase)
                || this.boss.recoveryWindowTicks > 0
                || !this.boss.attackScheduler.ready(WING_BUFFET_ID, RoyalAttackLane.BODY)) {
            return;
        }
        if (this.boss.beginRoyalAttack(WING_BUFFET_ID, RoyalAttackLane.BODY, this.boss.royalWingBuffetCooldownTicks(phase),
                WING_BUFFET_WINDUP_TICKS, 1, this.boss.animationRecovery(55, WING_BUFFET_WINDUP_TICKS, 1, 12),
                new RoyalAttackScheduler.Action() {
                    @Override
                    public void onStart() {
                        RoyalWingBuffet.this.boss.triggerAnim("wing_action", "wing_gust");
                        RoyalWingBuffet.this.boss.playRoyalSound(RoyalWingBuffet.this.boss.royalWingBuffetSound(), 0.75F);
                    }

                    @Override
                    public void onWindup(int elapsedTicks, int remainingTicks) {
                        RoyalWingBuffet.this.sendRoyalWingBuffetTelegraph(level, elapsedTicks);
                    }

                    @Override
                    public void onActive(int elapsedTicks) {
                        RoyalWingBuffet.this.performRoyalWingBuffet(level);
                    }
                })) {
            this.boss.royalDeadZoneTicks = 0;
        }
    }

    private void sendRoyalWingBuffetTelegraph(ServerLevel level, int elapsedTicks) {
        if (elapsedTicks % 2 != 0) {
            return;
        }
        double progress = Math.min(1.0D, elapsedTicks / (double) WING_BUFFET_WINDUP_TICKS);
        double radius = Mth.lerp(progress, this.boss.getBbWidth() * 0.3D, this.royalDeadZoneRadius());
        var gravity = GravityApi.getGravityDirection(this.boss);
        for (int index = 0; index < 40; index++) {
            double angle = Mth.TWO_PI * index / 40.0D;
            Vec3 point = this.boss.position().add(GravityRotationUtil.vecPlayerToWorld(
                    Math.cos(angle) * radius, 0.3D, Math.sin(angle) * radius, gravity));
            level.sendParticles(this.boss.royalParticle(ParticleTypes.CLOUD), point.x, point.y, point.z, 1, 0.0D, 0.02D, 0.0D, 0.0D);
        }
    }

    private void performRoyalWingBuffet(ServerLevel level) {
        float damage = (float) (this.boss.royalAttackDamage() * WING_BUFFET_DAMAGE_SCALE);
        DamageSource source = this.boss.damageSources().mobAttack(this.boss);
        var gravity = GravityApi.getGravityDirection(this.boss);
        double radius = this.royalDeadZoneRadius() + 2.0D;
        AABB area = this.boss.getBoundingBox().inflate(WING_BUFFET_EXTRA_RADIUS + 3.0D, WING_BUFFET_BELOW + 2.0D,
                WING_BUFFET_EXTRA_RADIUS + 3.0D);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && entity != this.boss && this.boss.canDamageWithRoyalAttack(entity))) {
            if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            Vec3 local = GravityRotationUtil.vecWorldToPlayer(living.position().subtract(this.boss.position()), gravity);
            double horizontalSqr = local.x * local.x + local.z * local.z;
            if (horizontalSqr > radius * radius
                    || local.y < -WING_BUFFET_BELOW - 2.0D
                    || local.y > this.boss.getBbHeight() + WING_BUFFET_ABOVE + 2.0D) {
                continue;
            }
            living.hurtServer(level, source, damage);
            if (living instanceof RoyalBossEntity) {
                continue;
            }
            Vec3 outwardLocal = horizontalSqr > 1.0E-4D
                    ? new Vec3(local.x, 0.0D, local.z).normalize()
                    : new Vec3(1.0D, 0.0D, 0.0D);
            Vec3 outward = GravityRotationUtil.vecPlayerToWorld(outwardLocal, gravity);
            Vec3 lift = GravityRotationUtil.vecPlayerToWorld(0.0D, WING_BUFFET_LIFT, 0.0D,
                    GravityApi.getGravityDirection(living));
            this.boss.addGravityAwareImpulse(living, outward.scale(WING_BUFFET_PUSH).add(lift));
            living.needsSync = true;
            living.syncVelocity = true;
            this.boss.onRoyalKnockedBack(living);
        }
        for (int ring = 1; ring <= 3; ring++) {
            double ringRadius = this.boss.getBbWidth() * 0.22D * ring;
            int samples = 16 + ring * 8;
            for (int sample = 0; sample < samples; sample++) {
                double angle = Mth.TWO_PI * sample / samples;
                Vec3 point = this.boss.position().add(GravityRotationUtil.vecPlayerToWorld(
                        Math.cos(angle) * ringRadius, 1.0D, Math.sin(angle) * ringRadius, gravity));
                Vec3 velocity = GravityRotationUtil.vecPlayerToWorld(
                        Math.cos(angle) * 0.45D, 0.04D, Math.sin(angle) * 0.45D, gravity);
                level.sendParticles(this.boss.royalParticle(ParticleTypes.CLOUD), point.x, point.y, point.z,
                        0, velocity.x, velocity.y, velocity.z, 1.0D);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, this.boss.getX(), this.boss.getY() + 2.0D, this.boss.getZ(),
                16, this.boss.getBbWidth() * 0.3D, 1.0D, this.boss.getBbWidth() * 0.3D, 0.0D);
        this.boss.playRoyalSound(this.boss.royalWingBuffetSound(), 0.6F);
    }
}
