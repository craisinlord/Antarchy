package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.List;
import net.minecraft.world.phys.Vec3;

class SkyfallAttack extends ToreterrorAttack {
    private static final int FALL_TICKS = 10;
    private static final int SHAKE_LEAD = 14;
    private static final int KETTLE_LEAD = 17;
    private static final int EXHAUST_TICKS = 8;

    private final List<SkyDrop> drops;
    private final double launchRadius;
    private final int launchShow;
    private MotionPath.Builder route;
    private Vec3 spot;

    SkyfallAttack(ToreterrorFight fight) {
        this(fight, 4.4D, 0, List.of(new SkyDrop(fight, 34, 80, 113, 6.3D, 70.0D, 24.0D)));
    }

    SkyfallAttack(ToreterrorFight fight, double launchRadius, int launchShow, List<SkyDrop> drops) {
        super(fight);
        this.launchRadius = launchRadius;
        this.launchShow = launchShow;
        this.drops = drops;
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.SKYFALL;
    }

    @Override
    boolean prepare() {
        return this.fight.floor().openSky(this.boss.getX(), this.boss.getZ());
    }

    @Override
    protected void step(int tick) {
        if (tick == 0) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPIN.get(), 1.2F, 0.6F);
            this.markLaunch();
        }
        for (int i = 0; i < this.drops.size(); i++) {
            this.stepDrop(tick, i);
        }
    }

    private void markLaunch() {
        this.spot = this.ground();
        Vec3 from = this.spot;
        long strike = this.at(this.drops.getFirst().launch);
        this.route = MotionPath.from(this.start, from);
        this.fight.strike(new ToreterrorStrike(GroundMark.circle(from, this.launchRadius, this.at(this.launchShow), strike),
                ToreterrorStrike.Source.WATER, ToreterrorDamage.LAUNCH.amount(), 1.2D, 0.0D, null));
    }

    private void stepDrop(int tick, int index) {
        SkyDrop drop = this.drops.get(index);
        int boil = index == 0 ? drop.launch - KETTLE_LEAD : drop.launch;
        if (between(tick, boil, drop.launch)) {
            this.fight.effects().kettle(this.spot);
        }
        if (tick == drop.launch - SHAKE_LEAD && index == 0) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_RUMBLE.get(), 2.2F, 1.4F);
            this.boss.shake(0.15F, SHAKE_LEAD);
        }
        if (tick == drop.launch) {
            this.launch(drop, index);
        }
        if (between(tick, drop.launch, drop.launch + EXHAUST_TICKS)) {
            double rise = (double) (tick - drop.launch) / SkyDrop.LIFT_TICKS;
            this.fight.effects().exhaust(this.spot.add(0.0D, 0.6D + drop.height * rise * rise, 0.0D));
        }
        if (tick == drop.launch + 12) {
            drop.castShadow(this.spot, this.at(tick), this.at(drop.lock));
        }
        if (tick == drop.lock) {
            this.lock(drop);
        }
        if (between(tick, drop.lock, drop.land)) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.spot, this.fight.lookSpot()) + Math.PI, 20.0F);
        }
    }

    private void launch(SkyDrop drop, int index) {
        Vec3 top = this.spot.add(0.0D, drop.height, 0.0D);
        this.route.to(drop.launch, this.spot, MotionPath.Ease.LINEAR);
        this.route.to(drop.launch + SkyDrop.LIFT_TICKS, top, MotionPath.Ease.IN);
        this.boss.followPath(this.route.build(), this.spot);
        this.fight.effects().burst(this.spot, 2.0D);
        this.fight.effects().splash(this.spot, 3.4D);
        this.boss.sound(AntarchySoundEvents.TORETERROR_JUMP_UP.get(), 2.5F, 0.8F + index * 0.15F);
        this.boss.sound(AntarchySoundEvents.TORETERROR_CRASH.get(), 1.8F, 1.1F + index * 0.1F);
        this.boss.shake(0.6F, 8);
    }

    private void lock(SkyDrop drop) {
        Vec3 from = this.spot;
        this.spot = drop.lockOn(from, this.at(drop.lock), this.at(drop.land));
        double top = from.y + drop.height;
        this.route.to(drop.lock, new Vec3(from.x, top, from.z), MotionPath.Ease.LINEAR);
        this.route.to(drop.land - FALL_TICKS, new Vec3(this.spot.x, top, this.spot.z), MotionPath.Ease.SMOOTH);
        this.route.to(drop.land, this.spot, MotionPath.Ease.LINEAR);
        this.boss.followPath(this.route.build(), this.spot);
    }
}
