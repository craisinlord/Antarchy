package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WingCharge extends BrutalflyAttack {
    static final double REACH = 48.0D;
    private static final double LOCK_OUT = 30.0D;
    private static final double LOCK_HEIGHT = 9.0D;
    private static final double COME_SPEED = 14.0D;
    private static final double DIVE_SPEED = 18.0D;
    private static final double STOP_SPEED = 3.0D;
    private static final double DROP_OUT = 20.0D;
    private static final double DROP_HEIGHT = 4.5D;
    private static final double SKIM_OUT = 10.0D;
    private static final double SKIM = 1.0D;
    private static final double PAST = 10.0D;
    private static final double RAM_RADIUS = 2.6D;
    private static final double RAM_HEIGHT = 3.0D;
    private static final double SKIM_LOW = 3.5D;
    private static final double SLAM_AT = 0.75D;
    private static final double SLAM_RADIUS = 5.0D;
    private static final double SLAM_HOLD = 0.2D;
    private static final double SLAM_LENGTH = 1.8D;
    private static final double OPENING = 1.6D;
    private static final double SETTLE = 0.1D;
    private static final double PULL_UP = 0.15D;
    private static final double[][] COME_ROUND = {{19.0D, 0.0D, 4.0D}, {29.0D, 6.0D, 8.0D}, {33.0D, 15.0D, 9.0D}, {26.0D, 19.0D, 9.0D}};

    private final Set<UUID> rammed = new HashSet<>();
    private boolean comesBack;
    private long skimFrom = Long.MAX_VALUE;
    private long skimTo = Long.MIN_VALUE;

    WingCharge(BrutalflyFight fight) {
        this(fight, false);
    }

    WingCharge(BrutalflyFight fight, boolean comesBack) {
        super(fight);
        this.comesBack = comesBack;
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double from = BossGeometry.angleTo(target, this.boss.position());
        BrutalflyFlight come = this.fly(List.of(this.inSky(BossGeometry.off(target, from, LOCK_OUT), LOCK_HEIGHT)), COME_SPEED, COME_SPEED);
        double lock = this.seconds(come.end());
        this.at(lock, () -> this.dive(lock));
        this.until(lock + SETTLE);
    }

    private void dive(double lock) {
        Vec3 target = this.quarrySpot();
        double line = BossGeometry.angleTo(this.boss.position(), target);
        Vec3 end = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(target, line, PAST)));
        this.show(BrutalflyAction.CHARGE, lock);
        this.sound(BrutalflySounds.WHOOSH, 3.0F, 0.8F);
        this.rammed.clear();
        if (this.comesBack) {
            this.comesBack = false;
            this.diveThrough(target, line, end);
            return;
        }
        BrutalflyFlight dive = this.fly(List.of(
                this.air(BossGeometry.off(target, line, -DROP_OUT), DROP_HEIGHT),
                this.air(BossGeometry.off(target, line, -SKIM_OUT), SKIM),
                this.air(end, SKIM),
                end), DIVE_SPEED, STOP_SPEED);
        this.skimFrom = this.fight.now();
        this.skimTo = dive.end();
        double stop = this.seconds(dive.end());
        this.at(stop, () -> this.slam(stop, end));
        this.until(stop + SETTLE);
    }

    private void diveThrough(Vec3 target, double line, Vec3 past) {
        double side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        List<Vec3> points = new ArrayList<>();
        points.add(this.air(BossGeometry.off(target, line, -DROP_OUT), DROP_HEIGHT));
        points.add(this.air(BossGeometry.off(target, line, -SKIM_OUT), SKIM));
        points.add(this.air(past, SKIM));
        for (double[] turn : COME_ROUND) {
            points.add(this.inSky(BossGeometry.off(target, line, turn[0], turn[1] * side), turn[2]));
        }
        BrutalflyFlight flight = this.fly(points, DIVE_SPEED, COME_SPEED);
        this.skimFrom = this.fight.now();
        this.skimTo = flight.passing(past);
        this.showAt(this.seconds(this.skimTo) + PULL_UP, BrutalflyAction.FLY);
        double lock = this.seconds(flight.end());
        this.at(lock, () -> this.dive(lock));
        this.until(lock + SETTLE);
    }

    private void slam(double stop, Vec3 at) {
        this.show(BrutalflyAction.WING_SLAM, stop);
        this.hold();
        double slam = stop + SLAM_AT;
        GroundMark ring = this.circle(at, SLAM_RADIUS, stop, slam, SLAM_HOLD);
        this.fight.strike(new BrutalflyStrike(ring, BrutalflyStrike.Kind.WING, () -> {
            this.sound(BrutalflySounds.SLAM, 3.0F, 0.6F);
            this.sound(BrutalflySounds.THUMP, 3.0F, 0.5F);
            this.fight.effects().wingDust(at, SLAM_RADIUS);
            this.fight.effects().thump(at);
        }));
        double rest = stop + SLAM_LENGTH;
        this.showAt(rest, BrutalflyAction.REST);
        this.at(rest, this::track);
        double up = rest + OPENING;
        this.at(up, () -> this.until(Landings.climb(this, up)));
        this.until(up + SETTLE);
    }

    @Override
    protected void everyTick(long now) {
        if (now < this.skimFrom || now > this.skimTo) {
            return;
        }
        Vec3 here = this.boss.position();
        if (here.y - this.fight.floorHeight(here) > SKIM_LOW) {
            return;
        }
        double reach = RAM_RADIUS + 1.0D;
        AABB area = new AABB(here.x - reach, here.y - 1.0D, here.z - reach, here.x + reach, here.y + RAM_HEIGHT, here.z + reach);
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.boss::canTargetEntity)) {
            double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
            double dx = victim.getX() - here.x;
            double dz = victim.getZ() - here.z;
            double r = RAM_RADIUS + padding;
            if (dx * dx + dz * dz <= r * r && this.rammed.add(victim.getUUID())) {
                this.fight.hit(victim, BrutalflyStrike.Kind.RAM, here.subtract(this.boss.facing()));
            }
        }
    }
}
