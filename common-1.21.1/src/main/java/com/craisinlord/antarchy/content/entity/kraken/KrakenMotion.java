package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class KrakenMotion {
    static final double SWAY_FORWARD = 0.7D;
    static final double SWAY_UP = 0.5D;
    private static final double SEA_DISTANCE = 15.0D;
    private static final double SEA_SPEED = 2.6D;
    private static final double SKY_SPEED = 2.0D;
    private static final double SKY_DRIFT = 4.0D;
    private static final double SKY_BOB = 1.5D;
    private static final double TOWARDS_FURTHEST = 0.35D;
    private static final int LEG_TICKS = 50;
    private static final float IDLE_TURN = 3.0F;
    private static final int FLYING_LOOP_TICKS = 70;

    private final KrakenFight fight;
    private long nextLeg;
    private long nextLoop;

    KrakenMotion(KrakenFight fight) {
        this.fight = fight;
    }

    void idle(long now) {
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
        Vec3 to = this.fight.aloft() ? this.skySpot(now) : this.seaSpot(from, target);
        double speed = this.fight.aloft() ? SKY_SPEED : SEA_SPEED;
        double ticks = Math.max(LEG_TICKS, from.distanceTo(to) / speed * KrakenFight.TICKS);
        boss.followPath(MotionPath.from(now, from).to(ticks, to, MotionPath.Ease.SMOOTH).build());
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
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : away.normalize();
        Vec3 spot = aim.add(away.scale(SEA_DISTANCE));
        Vec3 origin = site.origin();
        Vec3 leash = KrakenFight.flat(spot.subtract(origin));
        if (leash.length() > KrakenSky.RING * 4.0D) {
            spot = origin.add(leash.normalize().scale(KrakenSky.RING * 4.0D));
        }
        return new Vec3(spot.x, site.seaFeet(spot.x, spot.z), spot.z);
    }

    private Vec3 skySpot(long now) {
        KrakenSite site = this.fight.site();
        Vec3 center = this.fight.sky().center();
        Vec3 middle = center == null ? this.fight.boss().base() : center;
        double angle = now * 0.004D + this.fight.random().nextDouble() * 0.6D;
        double drift = this.fight.random().nextDouble() * SKY_DRIFT;
        double bob = Mth.sin((float) (now * 0.01D)) * SKY_BOB;
        return new Vec3(middle.x + Math.sin(angle) * drift, site.skyFeet() + bob, middle.z + Math.cos(angle) * drift);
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
