package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Pounce extends AlphaAttack {
    private static final double TOO_CLOSE = 6.5D;
    private static final double HOP_DISTANCE = 8.6D;
    private static final double STALK_DISTANCE = 7.6D;
    private static final double FAR = 12.0D;
    private static final double FARTHEST = 26.0D;
    private static final double RADIUS = 2.9D;
    private static final double LEAP_HEIGHT = 5.0D;
    private static final double BODY_HEIGHT = 5.0D;
    private static final double CREEP_SPEED = 3.4D;
    private static final double CATCH_UP_SPEED = 7.0D;
    private static final float TURN = 16.0F;
    private static final int HOP_TICKS = 12;
    private static final int FOLLOW_TICKS = 26;
    private static final int TELL = 24;
    private static final int LEAP_TICKS = 8;
    private static final int LAND_LEAD = 10;

    private final double side;
    @Nullable
    private GroundMark aim;

    Pounce(AlphaFight fight) {
        super(fight);
        this.side = fight.random().nextBoolean() ? 1.0D : -1.0D;
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || !this.boss.hasLineOfSight(foe)) {
            return false;
        }
        double distance = AlphaFight.flatDistance(foe.position(), this.boss.position());
        if (distance > FARTHEST) {
            return false;
        }
        boolean hops = distance < TOO_CLOSE;
        int start = hops ? HOP_TICKS : 0;
        int lock = start + FOLLOW_TICKS;
        this.act(0, MantisAction.CROUCH);
        if (hops) {
            this.at(0, () -> this.hopAway(foe));
        }
        this.act(start + 8, MantisAction.CREEP);
        this.at(start + 2, () -> {
            this.aim = GroundMark.aimCircle(foe.getId(), RADIUS, this.time(start + 2), this.time(lock));
            this.fight.draw(this.aim);
        });
        this.each(0, lock, tick -> this.fight.faceFoe(TURN));
        this.each(start + 6, lock, tick -> {
            if (tick % 3 == 0) {
                this.circleRound();
            }
        });
        this.at(lock, this::lock);
        return true;
    }

    private void hopAway(LivingEntity foe) {
        Vec3 from = this.boss.position();
        double away = AlphaFight.angleTo(foe.position(), from);
        Vec3 to = this.fight.stepToward(from, away, HOP_DISTANCE - AlphaFight.flatDistance(foe.position(), from));
        Vec3 ground = this.fight.floor().onGround(to.x, to.z);
        this.fight.glide(MotionPath.from(this.fight.now(), from).arc(10.0D, ground, MotionPath.Ease.OUT, 1.0D).build());
        this.at(this.tick() + 10, this.boss::stay);
        this.boss.sound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 1.4F, 1.2F);
    }

    private void circleRound() {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return;
        }
        Vec3 at = this.boss.position();
        double distance = AlphaFight.flatDistance(at, foe.position());
        double round = AlphaFight.angleTo(foe.position(), at) + this.side * 0.4D;
        this.fight.walkTo(AlphaFight.off(foe.position(), round, STALK_DISTANCE, 0.0D), distance > FAR ? CATCH_UP_SPEED : CREEP_SPEED);
    }

    private void lock() {
        this.fight.erase(this.aim);
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            this.endAt(this.tick());
            return;
        }
        this.fight.lookAgain();
        Vec3 center = this.fight.footing(foe);
        int tell = this.fight.fairTell(TELL, ticks -> new GroundMark[]{
                GroundMark.circle(center, RADIUS, this.fight.now(), this.fight.now() + ticks)});
        if (tell < 0) {
            this.endAt(this.tick() + 2);
            return;
        }
        int strike = this.tick() + tell;
        this.fight.circle(center, RADIUS, this.fight.now(), this.time(strike), this.fight.damage(1.0D), 0.9D);
        this.fight.effects().lock(center);
        this.each(this.tick() + 1, strike - LEAP_TICKS, tick -> this.fight.face(AlphaFight.angleTo(this.boss.position(), center), TURN));
        this.act(strike - LAND_LEAD, MantisAction.POUNCE_LAND);
        this.at(strike - LEAP_TICKS, () -> this.leap(center));
        this.at(strike, () -> {
            this.boss.stay();
            this.fight.effects().boom(center, 2.4D);
            this.fight.shake(center, 0.6F, 14);
            this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.8F, 0.8F);
        });
        this.at(strike + 2, () -> {
            LivingEntity near = this.fight.foe();
            if (near != null && AlphaFight.flatDistance(near.position(), this.boss.position()) < XCut.RANGE) {
                this.turnInto(new XCut(this.fight, XCut.Kind.QUICK));
            }
        });
        this.endAt(strike + 14);
    }

    private void leap(Vec3 center) {
        Vec3 from = this.boss.position();
        double angle = AlphaFight.angleTo(from, center);
        Vec3 land = this.fight.floor().open(center.x, center.z) ? this.fight.stepToward(center, angle, -RADIUS) : center;
        double arc = Mth.clamp(Math.min(this.fight.headroom(from, 14.0D), this.fight.headroom(center, 14.0D)) - BODY_HEIGHT, 0.6D, LEAP_HEIGHT);
        this.fight.glide(MotionPath.from(this.fight.now(), from)
                .arc(LEAP_TICKS, new Vec3(land.x, center.y, land.z), MotionPath.Ease.LINEAR, arc).build());
        this.boss.sound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 1.8F, 1.0F);
        this.fight.effects().dust(from, 1.6D);
    }
}
