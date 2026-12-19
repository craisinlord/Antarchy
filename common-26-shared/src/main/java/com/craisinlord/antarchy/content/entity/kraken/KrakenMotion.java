package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class KrakenMotion {
    static final double SWAY_FORWARD = 0.7D;
    static final double SWAY_UP = 0.5D;
    private static final double SEA_NEAREST = 8.0D;
    private static final double SEA_DISTANCE = 12.0D;
    private static final double SEA_SPEED = 2.6D;
    private static final double SKY_BOB = 0.75D;
    private static final double TOWARDS_FURTHEST = 0.35D;
    private static final int LEG_TICKS = 50;
    private static final float IDLE_TURN = 3.0F;
    private static final int FLYING_LOOP_TICKS = 70;
    private static final double ORBIT = KrakenSky.RING + 12.0D;
    private static final double ORBIT_SPEED = 10.0D;
    private static final double JOIN_TICKS = 30.0D;
    private static final double JOIN_TICKS_A_BLOCK = 1.4D;
    private static final int ORBIT_LEG_TICKS = 15;
    private static final int ORBIT_AHEAD_TICKS = 30;
    private static final int ORBIT_KEY_TICKS = 3;
    private static final float ORBIT_TURN = 4.0F;
    private static final long NEVER = Long.MIN_VALUE / 2L;

    private final KrakenFight fight;
    private long nextLeg;
    private long nextLoop;
    private long lastIdle = NEVER;
    private long orbitFrom;
    private double orbitAngle;
    private double orbitDirection = 1.0D;
    private Vec3 orbitStart = Vec3.ZERO;
    private double joinTicks = JOIN_TICKS;

    KrakenMotion(KrakenFight fight) {
        this.fight = fight;
    }

    void idle(long now) {
        if (this.fight.aloft() && this.fight.stage().fighting()) {
            this.orbit(now);
            return;
        }
        this.lastIdle = NEVER;
        KrakenEntity boss = this.fight.boss();
        LivingEntity target = this.fight.target();
        if (target != null) {
            boss.turnTo(KrakenFight.yawTo(boss.base(), target.position()), IDLE_TURN);
        }
        if (now < this.nextLeg || !this.fight.stage().fighting()) {
            return;
        }
        this.nextLeg = now + LEG_TICKS;
        Vec3 from = boss.base();
        Vec3 to = this.seaSpot(from, target);
        double ticks = Math.max(LEG_TICKS, from.distanceTo(to) / SEA_SPEED * KrakenFight.TICKS);
        boss.followPath(MotionPath.from(now, from).to(ticks, to, MotionPath.Ease.SMOOTH).build());
    }

    private void orbit(long now) {
        KrakenEntity boss = this.fight.boss();
        Vec3 middle = this.middle();
        boolean fresh = now - this.lastIdle > 2L;
        this.lastIdle = now;
        if (fresh) {
            Vec3 from = boss.base();
            this.orbitStart = from;
            this.orbitFrom = now;
            this.orbitAngle = Math.atan2(from.x - middle.x, from.z - middle.z);
            LivingEntity target = this.fight.target();
            if (target != null) {
                double toward = Math.atan2(target.getX() - middle.x, target.getZ() - middle.z);
                this.orbitDirection = Mth.wrapDegrees(Math.toDegrees(toward - this.orbitAngle)) >= 0.0D ? 1.0D : -1.0D;
            }
            this.joinTicks = 1.0D;
            this.joinTicks = Math.max(JOIN_TICKS, from.distanceTo(this.orbitAt(now + 1L, middle)) * JOIN_TICKS_A_BLOCK);
            this.nextLeg = now;
        }
        boss.turnTo(KrakenFight.yawTo(boss.base(), middle), ORBIT_TURN);
        if (now < this.nextLeg) {
            return;
        }
        this.nextLeg = now + ORBIT_LEG_TICKS;
        MotionPath.Builder path = MotionPath.from(now, boss.base());
        for (int k = ORBIT_KEY_TICKS; k <= ORBIT_AHEAD_TICKS; k += ORBIT_KEY_TICKS) {
            path.to(k, this.orbitAt(now + k, middle), MotionPath.Ease.LINEAR);
        }
        boss.followPath(path.build());
    }

    private Vec3 orbitAt(long tick, Vec3 middle) {
        double angle = this.orbitAngle + this.orbitDirection * ORBIT_SPEED / ORBIT * (tick - this.orbitFrom) / KrakenFight.TICKS;
        double bob = (1.0D + Mth.sin((float) (tick * 0.01D))) * SKY_BOB;
        Vec3 on = new Vec3(middle.x + Math.sin(angle) * ORBIT, this.fight.site().skyFeet() + bob, middle.z + Math.cos(angle) * ORBIT);
        double join = Math.clamp((tick - this.orbitFrom) / this.joinTicks, 0.0D, 1.0D);
        return this.orbitStart.lerp(on, join * join * (3.0D - 2.0D * join));
    }

    private Vec3 middle() {
        Vec3 center = this.fight.sky().center();
        return center == null ? this.fight.site().origin() : center;
    }

    private Vec3 seaSpot(Vec3 from, LivingEntity target) {
        KrakenSite site = this.fight.site();
        if (target == null) {
            return new Vec3(from.x, site.seaFeet(from.x, from.z), from.z);
        }
        Vec3 aim = target.position();
        Player furthest = this.fight.furthest();
        if (furthest != null && furthest != target) {
            aim = aim.lerp(furthest.position(), TOWARDS_FURTHEST);
        }
        Vec3 away = KrakenFight.flat(from.subtract(aim));
        double distance = Math.max(SEA_NEAREST, Math.min(SEA_DISTANCE, away.length()));
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : away.normalize();
        Vec3 spot = aim.add(away.scale(distance));
        Vec3 origin = site.origin();
        Vec3 leash = KrakenFight.flat(spot.subtract(origin));
        if (leash.length() > KrakenSky.RING * 4.0D) {
            spot = origin.add(leash.normalize().scale(KrakenSky.RING * 4.0D));
        }
        return new Vec3(spot.x, site.seaFeet(spot.x, spot.z), spot.z);
    }

    void sounds(long now) {
        if (!this.fight.aloft() || now < this.nextLoop) {
            return;
        }
        this.nextLoop = now + FLYING_LOOP_TICKS;
        this.fight.boss().sound(AntarchySoundEvents.KRAKEN_FLYING_SIDEWAYS_LOOP.get(), 1.6F, 0.9F + this.fight.random().nextFloat() * 0.1F);
    }

    static Vec3 sway(long now, float yaw) {
        double seconds = now / KrakenFight.TICKS;
        Vec3 ahead = KrakenFight.ahead(yaw);
        double forward = SWAY_FORWARD * Math.sin(seconds * 0.9D);
        return new Vec3(ahead.x * forward, SWAY_UP * Math.sin(seconds * 1.3D + 1.0D), ahead.z * forward);
    }
}
