package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SkyDrop {
    static final int LIFT_TICKS = 18;
    private static final double SHADOW_START = 2.0D;
    private static final double SHADOW_LOCKED = 2.9D;
    private static final double SHADOW_LANDED = 4.4D;
    private static final double RING_SPEED = 0.5D;
    private static final double SHIFT_STEP = 2.0D;
    private static final int SHIFT_TRIES = 5;
    private static final int GLIMMER_RING_DELAY = 15;
    private static final int SECOND_RING_DELAY = 22;
    private static final int LEAD_TICKS = 14;
    private static final int WHISTLE_LEAD = 18;

    final int launch;
    final int lock;
    final int land;
    final double radius;
    final double height;
    final double ringReach;
    private final ToreterrorFight fight;
    @Nullable
    private LivingEntity prey;
    @Nullable
    private GroundMark shadow;

    SkyDrop(ToreterrorFight fight, int launch, int lock, int land, double radius, double height, double ringReach) {
        this.fight = fight;
        this.launch = launch;
        this.lock = lock;
        this.land = land;
        this.radius = radius;
        this.height = height;
        this.ringReach = ringReach;
    }

    void castShadow(Vec3 from, long now, long lockTime) {
        this.prey = this.fight.aim();
        if (this.prey == null) {
            return;
        }
        this.shadow = GroundMark.shadow(from, SHADOW_START, SHADOW_LOCKED, now, lockTime, this.prey.getId());
        this.fight.draw(this.shadow);
    }

    Vec3 lockOn(Vec3 from, long now, long landTime) {
        if (this.shadow != null) {
            this.fight.erase(this.shadow);
        }
        Vec3 wanted = this.prey != null && this.fight.boss().canTargetEntity(this.prey) ? this.fight.leadSpot(this.prey, LEAD_TICKS) : from;
        Vec3 spot = this.fairSpot(wanted, from, now, landTime);
        this.fight.draw(GroundMark.shadow(spot, SHADOW_LOCKED, Math.min(SHADOW_LANDED, this.radius * 0.7D), now, landTime, -1));
        this.fight.strike(new ToreterrorStrike(this.circle(spot, now, landTime), ToreterrorStrike.Source.SLAM, this.damage(),
                AntarchySettings.toreterrorJumpAttackKnockback() * 0.5D, 0.0D, () -> this.crash(spot, landTime)));
        this.fight.cue(landTime - WHISTLE_LEAD, () -> this.fight.level().playSound(null, spot.x, spot.y + 2.0D, spot.z,
                AntarchySoundEvents.TORETERROR_FALL.get(), this.fight.boss().getSoundSource(), 3.0F, 1.0F));
        return spot;
    }

    private GroundMark circle(Vec3 spot, long now, long landTime) {
        return GroundMark.circle(spot, this.radius, now, landTime);
    }

    private Vec3 fairSpot(Vec3 wanted, Vec3 from, long now, long landTime) {
        FightFloor floor = this.fight.floor();
        Vec3 first = floor.nearestUnderSky(wanted.x, wanted.z);
        if (first == null) {
            return from;
        }
        Vec3 toMiddle = floor.middle().subtract(first).multiply(1.0D, 0.0D, 1.0D);
        double distance = toMiddle.length();
        for (int i = 0; i < SHIFT_TRIES; i++) {
            double shift = Math.min(distance, i * SHIFT_STEP);
            Vec3 moved = distance < 0.1D ? first : first.add(toMiddle.scale(shift / distance));
            if (!floor.open(moved.x, moved.z) || !floor.openSky(moved.x, moved.z)) {
                continue;
            }
            Vec3 spot = floor.onGround(moved.x, moved.z);
            if (this.fight.staysFair(this.circle(spot, now, landTime))) {
                return spot;
            }
        }
        return first;
    }

    private float damage() {
        return (this.radius > 7.0D ? ToreterrorDamage.BIG_SLAM : this.radius > 5.0D ? ToreterrorDamage.SLAM : ToreterrorDamage.SMALL_SLAM).amount();
    }

    private void crash(Vec3 spot, long landTime) {
        this.fight.effects().burst(spot, Mth.clamp(this.radius * 0.45D, 2.0D, 3.6D));
        this.fight.boss().sound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 2.5F, this.radius > 7.0D ? 0.6F : 0.8F);
        this.fight.boss().sound(AntarchySoundEvents.TORETERROR_CRASH.get(), 2.6F, this.radius > 5.0D ? 0.85F : 1.05F);
        this.fight.boss().shake(this.radius > 5.0D ? 1.1F : 0.6F, this.radius > 5.0D ? 14 : 8);
        this.ring(spot, landTime);
        if (this.fight.boss().isGlimmerEcho()) {
            this.fight.cue(landTime + GLIMMER_RING_DELAY, () -> {
                this.ring(spot, landTime + GLIMMER_RING_DELAY);
                this.fight.boss().sound(AntarchySoundEvents.TORETERROR_RICOCHET.get(), 2.0F, 1.6F);
                GlimmerEchoes.ring(this.fight.level(), spot, 2.0D, 48);
            });
        } else if (this.fight.boss().stage() > 1 && this.radius > 5.0D) {
            this.fight.cue(landTime + SECOND_RING_DELAY, () -> {
                this.ring(spot, landTime + SECOND_RING_DELAY);
                this.fight.boss().sound(AntarchySoundEvents.TORETERROR_SPLASH.get(), 2.0F, 0.7F);
            });
        }
    }

    private void ring(Vec3 spot, long start) {
        GroundMark ring = GroundMark.ring(spot, this.ringReach, start, RING_SPEED);
        this.fight.strike(new ToreterrorStrike(ring, ToreterrorStrike.Source.SLAM,
                ToreterrorDamage.WAVE.amount(), 0.8D, 0.0D, null));
        for (int tick = 2; tick < ring.hold(); tick += 2) {
            double radius = tick * RING_SPEED;
            this.fight.cue(start + tick, () -> this.fight.effects().wave(spot, radius));
        }
    }
}
