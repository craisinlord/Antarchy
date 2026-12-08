package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.effect.RoyalEffectEligibility;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class KingBodyAttacks {
    private static final int STOMP_COOLDOWN_TICKS = 220;
    private static final int STOMP_IMPACT_CUE_TICKS = 6;
    private static final double STOMP_VERTICAL_REACH = 5.0D;
    private static final double STOMP_TERRAIN_RADIUS = 7.5D;
    private static final int WING_GUST_COOLDOWN_TICKS = 320;
    private static final float WING_GUST_DAMAGE_SCALE = 0.3F;
    private final KingEntity king;

    KingBodyAttacks(KingEntity king) {
        this.king = king;
    }

    int stompCooldownForPhase(boolean skyIsMine) {
        double scale = switch (this.king.phase()) {
            case ONE -> 1.0D;
            case TWO -> 0.88D;
            case THREE -> 0.72D;
        };
        return Mth.floor(STOMP_COOLDOWN_TICKS * scale);
    }

    int wingGustCooldownForPhase() {
        double scale = switch (this.king.phase()) {
            case ONE -> 1.0D;
            case TWO -> 0.88D;
            case THREE -> 0.72D;
        };
        return Mth.floor(WING_GUST_COOLDOWN_TICKS * scale);
    }

    List<Mob> findRoyalMusterTargets(ServerLevel level) {
        double radius = AntarchySettings.kingRoyalMusterRadius();
        return level.getEntitiesOfClass(Mob.class, this.king.getBoundingBox().inflate(radius), mob ->
                mob.isAlive() && mob != this.king
                        && (mob.getType().getCategory() == MobCategory.MONSTER || mob instanceof Enemy)
                        && !(mob instanceof RoyalBossEntity)
                        && RoyalEffectEligibility.canApplyCommanded(mob));
    }

    void performRoyalMuster(ServerLevel level) {
        var commanded = RoyalEffectHooks.commandedHolder();
        if (commanded == null) {
            return;
        }
        int applied = 0;
        for (Mob mob : this.findRoyalMusterTargets(level)) {
            if (applied >= AntarchySettings.kingRoyalMusterCap()) {
                break;
            }
            if (mob.addEffect(new MobEffectInstance(commanded, AntarchySettings.kingRoyalMusterDurationTicks()), this.king)) {
                applied++;
                level.sendParticles(this.king.royalParticle(ParticleTypes.HAPPY_VILLAGER),
                        mob.getX(), mob.getY() + mob.getBbHeight() + 0.3D, mob.getZ(),
                        5, 0.3D, 0.2D, 0.3D, 0.02D);
            }
        }
        if (applied > 0) {
            this.king.playRoyalSound(AntarchySoundEvents.KING_DECREE_CAST.get(), 0.34F, 0.95F);
        }
    }

    void tickStompWindup(ServerLevel level, int elapsedTicks, int remainingTicks) {
        boolean imminent = remainingTicks <= STOMP_IMPACT_CUE_TICKS;
        if (remainingTicks == STOMP_IMPACT_CUE_TICKS) {
            this.king.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 1.3F);
        }
        if (imminent || elapsedTicks % 2 == 0) {
            this.sendStompRing(level, imminent);
        }
    }

    private double stompGroundY() {
        return GravityApi.isGravityInverted(this.king)
                ? this.king.getY()
                : this.king.groundYBelow(this.king.getX(), this.king.getZ());
    }

    double stompRadius() {
        return Math.max(4.0D, AntarchySettings.kingStompRadius());
    }

    int stompWindupTicks() {
        return Math.max(1, AntarchySettings.kingStompWindupTicks());
    }

    private void sendStompRing(ServerLevel level, boolean imminent) {
        double y = this.stompGroundY() + 0.2D;
        for (int index = 0; index < 48; index++) {
            double angle = Mth.TWO_PI * index / 48.0D;
            level.sendParticles(this.king.royalParticle(imminent ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK),
                    this.king.getX() + Math.cos(angle) * this.stompRadius(), y, this.king.getZ() + Math.sin(angle) * this.stompRadius(),
                    1, 0.0D, 0.02D, 0.0D, 0.0D);
        }
    }

    void performStomp(ServerLevel level, LivingEntity target) {
        DamageSource source = this.king.damageSources().mobAttack(this.king);
        float base = this.king.royalAttackDamage() * 1.4F;
        double groundY = this.stompGroundY();
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                this.king.getBoundingBox().inflate(this.stompRadius()),
                e -> e.isAlive() && e instanceof Player && this.king.canDamageWithRoyalAttack(e)
                        && !((Player) e).isCreative() && !e.isSpectator())) {
            if (living.position().subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D).lengthSqr() > this.stompRadius() * this.stompRadius()
                    || !living.onGround() || Math.abs(living.getY() - groundY) > STOMP_VERTICAL_REACH) {
                continue;
            }
            double distance = Math.max(1.0D, living.distanceTo(this.king));
            float falloff = (float) Math.max(0.2D, 1.0D - distance / (this.stompRadius() + 6.0D));
            living.hurt(source, base * falloff);
            Vec3 push = living.position().subtract(this.king.position()).normalize().scale(2.4D * falloff);
            Vec3 vertical = GravityRotationUtil.vecPlayerToWorld(
                    0.0D, 0.85D, 0.0D, GravityApi.getGravityDirection(living));
            this.king.addGravityAwareImpulse(living, new Vec3(push.x, 0.0D, push.z).add(vertical));
            living.hasImpulse = true;
            living.hurtMarked = true;
            this.king.royalDecrees.markDecreeDisplaced(living);
        }
        if (!this.king.isGlimmerEcho()) {
            RoyalBlockDestruction.destroySphere(level, this.king,
                    new Vec3(this.king.getX(), this.king.getY(), this.king.getZ()), STOMP_TERRAIN_RADIUS, 96, 80.0D, 0.15F);
        }
        level.sendParticles(this.king.royalParticle(ParticleTypes.EXPLOSION_EMITTER), this.king.getX(), this.king.getY(), this.king.getZ(), 6, 4.0D, 0.5D, 4.0D, 0.0D);
        this.king.playRoyalSound(AntarchySoundEvents.KING_STOMP.get(), 0.8F);
    }

    void performWingGust(ServerLevel level, LivingEntity target) {
        Vec3 flat = this.king.getForward().multiply(1.0D, 0.0D, 1.0D);
        Vec3 forward = flat.lengthSqr() < 1.0E-4D
                ? target.position().subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D).normalize()
                : flat.normalize();
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                this.king.getBoundingBox().inflate(KingEntity.WING_GUST_RADIUS),
                e -> e.isAlive() && e instanceof Player && this.king.canDamageWithRoyalAttack(e)
                        && !((Player) e).isCreative() && !e.isSpectator())) {
            Vec3 toTarget = living.position().subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D);
            if (toTarget.lengthSqr() < 1.0E-4D || toTarget.lengthSqr() > KingEntity.WING_GUST_RADIUS * KingEntity.WING_GUST_RADIUS
                    || forward.dot(toTarget.normalize()) < 0.1D) {
                continue;
            }
            Vec3 push = toTarget.normalize().scale(3.2D);
            living.setDeltaMovement(living.getDeltaMovement().add(push.x, 0.5D, push.z));
            living.hasImpulse = true;
            living.hurtMarked = true;
            this.king.royalDecrees.markDecreeDisplaced(living);
            living.hurt(this.king.damageSources().mobAttack(this.king), this.king.royalAttackDamage() * WING_GUST_DAMAGE_SCALE);
        }
        this.spawnKingWingPressure(level, forward);
        level.sendParticles(this.king.royalParticle(ParticleTypes.SWEEP_ATTACK), this.king.getX() + forward.x * 6.0D, this.king.getY() + 4.0D, this.king.getZ() + forward.z * 6.0D, 12, 4.0D, 2.0D, 4.0D, 0.0D);
    }

    void spawnKingWingPressure(ServerLevel level, Vec3 forward) {
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 origin = this.king.position().add(0.0D, this.king.getBbHeight() * 0.55D, 0.0D);
        for (int band = 1; band <= 5; band++) {
            double distance = band * 3.0D;
            double width = 1.2D + band * 1.05D;
            for (int sample = -3; sample <= 3; sample++) {
                Vec3 point = origin.add(forward.scale(distance)).add(side.scale(width * sample / 3.0D));
                Vec3 velocity = forward.scale(0.18D + band * 0.015D).add(0.0D, 0.025D, 0.0D);
                level.sendParticles(this.king.royalParticle(sample % 2 == 0 ? KingEntity.KING_WHITE_DUST : ParticleTypes.CLOUD),
                        point.x, point.y, point.z, 0, velocity.x, velocity.y, velocity.z, 1.0D);
            }
        }
    }
}
