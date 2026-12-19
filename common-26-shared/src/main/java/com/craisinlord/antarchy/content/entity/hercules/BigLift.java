package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BigLift extends HerculesAttack {
    private static final double AHEAD = 9.6D;
    private static final double LIFT_RADIUS = HerculesRockShape.PLATE_RADIUS;
    private static final double DROP_RADIUS = 4.7D;
    private static final int MARK = 12;
    private static final int LIFT = 58;
    private static final int HOLD = 78;
    private static final int GIVES_UP = 178;
    private static final int DROP_TELL = 33;
    private static final int PLATE_FALL = 5;
    private static final int THROW_FLIGHT = 10;
    private static final float NEEDED_DAMAGE = 0.08F;
    private static final double HELD_HEIGHT = 9.2D;

    private HerculesRockEntity plate;
    private float healthAtHold;
    private boolean decided;

    BigLift(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        Vec3 target = this.fight.targetSpot();
        Vec3 from = this.fight.spot();
        double angle = HerculesFight.flatDistance(from, target) < 1.0D ? this.fight.facing() : HerculesFight.angleTo(from, target);
        Vec3 to = this.fight.stepToward(angle, Math.clamp(HerculesFight.flatDistance(from, target) - AHEAD, -6.0D, 7.0D));
        Vec3 wanted = HerculesFight.off(to, angle, AHEAD, 0.0D);
        if (!this.fight.floor().open(wanted.x, wanted.z) || this.fight.terrain().headroom(to.x, to.z, to.y, 11.0D) < 11.0D) {
            return false;
        }
        Vec3 center = this.fight.floor().onGround(wanted.x, wanted.z);
        this.at(0, () -> {
            this.fight.face(angle, 16.0F);
            this.fight.walk(to, this.time(0), this.time(MARK), MotionPath.Ease.SMOOTH);
            this.boss.startAction(HerculesAction.LIFT, this.time(0));
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_IDLE.get(), 2.0F, 0.5F);
        });
        this.at(MARK, () -> this.fight.circle(center, LIFT_RADIUS, this.time(MARK), this.time(LIFT), this.fight.slamDamage() * 1.2F, 0.8D, () -> this.tearOut(center, angle)));
        this.each(MARK, LIFT, tick -> {
            if (tick % 4 == 0) {
                this.fight.effects().crackRing(center, LIFT_RADIUS);
                this.boss.soundAt(center, BlockSounds.vanilla("block.rooted_dirt.break"), 1.2F, 0.5F);
                this.fight.shake(center, 0.14F, 5);
            }
        });
        this.at(HOLD, () -> this.healthAtHold = this.boss.getHealth());
        this.each(HOLD, GIVES_UP, tick -> {
            if (tick % 5 == 0 && this.boss.heldRock() != null) {
                this.fight.effects().crumbs(this.boss.position().add(0.0D, HELD_HEIGHT - 1.2D, 0.0D), this.plate.block(0), 3.0D);
            }
            if (!this.decided && (this.boss.isSpent() || this.healthAtHold - this.boss.getHealth() >= this.boss.getMaxHealth() * NEEDED_DAMAGE)) {
                this.decided = true;
                this.giveWay(tick);
            }
        });
        this.at(GIVES_UP, () -> {
            if (!this.decided) {
                this.decided = true;
                this.throwIt();
            }
        });
        return true;
    }

    private void tearOut(Vec3 center, double angle) {
        BlockState[] blocks = this.fight.terrain().plate(center);
        this.plate = this.fight.rock(HerculesRockShape.PLATE, blocks, center.add(0.0D, -0.9D, 0.0D), 0.0D);
        this.plate.hold(16);
        this.boss.hold(this.plate);
        this.fight.terrain().hole(center, LIFT_RADIUS - 0.2D);
        this.fight.effects().burst(center, 4.0D);
        this.boss.soundAt(center, BlockSounds.vanilla("block.rooted_dirt.break"), 3.0F, 0.4F);
        this.fight.shake(center, 0.9F, 14);
        this.fight.lookAgain();
    }

    private Vec3 heldAt() {
        return this.boss.position().add(0.0D, HELD_HEIGHT, 0.0D);
    }

    private void giveWay(int tick) {
        int strike = tick + DROP_TELL;
        Vec3 under = HerculesFight.off(this.boss.position(), this.fight.facing(), 0.4D, 0.0D);
        Vec3 center = this.fight.floor().onGround(under.x, under.z);
        this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_HURT.get(), 2.6F, 0.5F);
        this.fight.shake(center, 0.3F, DROP_TELL);
        this.fight.circle(center, DROP_RADIUS, this.time(tick), this.time(strike), this.fight.slamDamage() * 1.35F, 1.3D, () -> {
            this.boss.hold(null);
            this.plate.setPos(center.add(0.0D, 2.2D, 0.0D));
            this.plate.crumble();
            this.fight.effects().burst(center, 5.0D);
            this.fight.shake(center, 1.3F, 22);
        });
        this.act(strike - 8, HerculesAction.CRUSHED, 0);
        this.at(strike - PLATE_FALL, () -> {
            this.boss.hold(null);
            this.plate.fly(MotionPath.from(this.time(strike - PLATE_FALL), this.heldAt()).to(PLATE_FALL, center.add(0.0D, 2.2D, 0.0D), MotionPath.Ease.IN).build(), 0.0F);
        });
        this.at(strike + 18, () -> {
            this.boss.crush();
            this.endAt(strike + 18);
        });
    }

    private void throwIt() {
        int strike = GIVES_UP + DROP_TELL;
        Vec3 target = this.fight.targetSpot();
        this.fight.face(HerculesFight.angleTo(this.boss.position(), target), 10.0F);
        this.fight.circle(target, DROP_RADIUS, this.time(GIVES_UP), this.time(strike), this.fight.slamDamage() * 1.35F, 1.3D, () -> {
            this.plate.crumble();
            this.fight.effects().burst(target, 4.5D);
            this.fight.shake(target, 1.1F, 18);
        });
        this.act(strike - DROP_TELL, HerculesAction.THROW, 0);
        this.at(strike - THROW_FLIGHT, () -> {
            this.boss.hold(null);
            this.plate.fly(MotionPath.from(this.time(strike - THROW_FLIGHT), this.heldAt())
                    .arc(THROW_FLIGHT, target.add(0.0D, 0.4D, 0.0D), MotionPath.Ease.LINEAR, 1.5D).build(), 0.0F);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 2.0F, 0.5F);
        });
        this.at(strike + 14, () -> this.endAt(strike + 14));
    }
}
