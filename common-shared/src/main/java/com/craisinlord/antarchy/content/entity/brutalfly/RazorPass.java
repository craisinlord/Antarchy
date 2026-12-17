package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RazorPass extends BrutalflyAttack {
    static final double REACH = 64.0D;
    private static final double EDGE = 1.35D;
    private static final double BLADE = 2.8D;
    private static final double BLADE_RADIUS = 2.0D;
    private static final double BLADE_REACH_UP = 3.0D;
    private static final double SPEED = 20.0D;
    private static final double SWING_SPEED = 15.0D;
    private static final double ROLL = 0.55D;
    private static final double ENTRY = 48.0D;
    private static final double SWING = 0.7D;
    private static final double[] LINE = {-22.0D, -10.0D, 0.0D, 12.0D, 20.0D};
    private static final double[] LINE_HEIGHTS = {9.6D, 9.0D, 8.8D, 9.2D, 10.4D};
    private static final double CUT_FROM = -10.0D;
    private static final double CUT_TO = 11.0D;
    private static final double LEVEL_OUT = 14.0D;
    private static final int DUST_TICKS = 3;
    private static final int HISS_TICKS = 6;
    private static final double SETTLE = 0.1D;

    private final Set<UUID> cut = new HashSet<>();
    private double line;
    private long cutFrom = Long.MAX_VALUE;
    private long cutTo = Long.MIN_VALUE;

    RazorPass(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.DASH;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double from = BossGeometry.angleTo(target, this.boss.position());
        double way = this.way(target);
        double out = this.nearerHome(target, from + way * SWING, from - way * SWING);
        double side = out == from + way * SWING ? -way : way;
        Vec3 entry = BossGeometry.off(target, out, ENTRY);
        BrutalflyFlight swing = this.fly(List.of(
                this.inSky(BossGeometry.off(target, out, 26.0D, side * 14.0D), 11.0D),
                this.inSky(BossGeometry.off(target, out, 50.0D, side * 16.0D), 12.0D),
                this.inSky(BossGeometry.off(target, out, 62.0D, side * 6.0D), 12.0D),
                this.inSky(entry, 10.9D)), SWING_SPEED, SPEED);
        double rollAt = this.seconds(swing.end());
        this.at(rollAt, () -> this.line(rollAt));
        this.until(rollAt + SETTLE);
    }

    private double nearerHome(Vec3 target, double first, double second) {
        Vec3 home = this.boss.home();
        double a = BossGeometry.off(target, first, ENTRY).distanceToSqr(home);
        double b = BossGeometry.off(target, second, ENTRY).distanceToSqr(home);
        return a <= b ? first : second;
    }

    private void line(double rollAt) {
        Vec3 target = this.quarrySpot();
        Vec3 here = this.boss.position();
        double angle = BossGeometry.angleTo(here, target);
        Vec3 aim = BossGeometry.off(target, angle, 0.0D, -BLADE);
        this.line = BossGeometry.angleTo(here, aim);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < LINE.length; i++) {
            points.add(this.inSky(BossGeometry.off(aim, this.line, LINE[i]), LINE_HEIGHTS[i]));
        }
        points.add(this.inSky(BossGeometry.off(aim, this.line, 28.0D, -6.0D), 12.0D));
        points.add(this.inSky(BossGeometry.off(aim, this.line, 30.0D, -16.0D), 12.0D));
        BrutalflyFlight flight = this.fly(points, SPEED, SPEED);
        this.boss.lean(EDGE);
        this.sound(BrutalflySounds.WHOOSH, 3.0F, 0.8F);
        this.cutFrom = flight.passing(BossGeometry.off(aim, this.line, CUT_FROM));
        this.cutTo = flight.passing(BossGeometry.off(aim, this.line, CUT_TO));
        double level = this.seconds(flight.passing(BossGeometry.off(aim, this.line, LEVEL_OUT)));
        this.at(Math.max(level, rollAt + ROLL), () -> this.boss.lean(0.0D));
        this.until(this.seconds(flight.end()));
    }

    @Override
    protected void everyTick(long now) {
        boolean cutting = now >= this.cutFrom && now <= this.cutTo;
        this.boss.setSlicing(cutting);
        if (!cutting) {
            return;
        }
        Vec3 tip = this.fight.onFloor(BossGeometry.off(this.boss.position(), this.line, 0.0D, BLADE));
        if ((now - this.cutFrom) % DUST_TICKS == 0) {
            this.fight.effects().blade(tip);
        }
        if ((now - this.cutFrom) % HISS_TICKS == 0) {
            this.fight.level().playSound(null, tip.x, tip.y, tip.z, BrutalflySounds.HISS, this.boss.getSoundSource(), 2.0F, 0.6F);
        }
        AABB area = new AABB(tip.x - BLADE_RADIUS, tip.y - 1.0D, tip.z - BLADE_RADIUS, tip.x + BLADE_RADIUS, tip.y + BLADE_REACH_UP, tip.z + BLADE_RADIUS);
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.boss::canTargetEntity)) {
            double dx = victim.getX() - tip.x;
            double dz = victim.getZ() - tip.z;
            if (dx * dx + dz * dz <= BLADE_RADIUS * BLADE_RADIUS && this.cut.add(victim.getUUID())) {
                this.fight.hit(victim, BrutalflyStrike.Kind.BLADE, tip);
            }
        }
    }

    @Override
    protected void stop() {
        this.boss.lean(0.0D);
        this.boss.setSlicing(false);
    }
}
