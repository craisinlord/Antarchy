package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class WingPass extends QueenBodyAttack {
    private static final double RISE = 12.0D;
    private static final double LIFT = 1.2D;
    private static final double CROSS = 60.0D;
    private static final double CROSS_SPEED = 11.0D;
    private static final double LAND = 1.2D;
    private static final double DROP_EVERY = 0.6D;

    private double crossUntil;
    private double nextDrop;

    WingPass(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
    }

    @Override
    double warning() {
        return LIFT + DROP_EVERY;
    }

    @Override
    protected void script() {
        Vec3 start = this.boss.position();
        Vec3 up = new Vec3(0.0D, RISE * this.up(), 0.0D);
        Vec3 aim = this.aim();
        double angle = QueenFight.angleTo(start, aim);
        double reach = Math.max(RISE, this.floor().reach(start, angle, CROSS));
        Vec3 far = this.fight.awayFromWall(this.fight.inside(start.add(QueenFight.heading(angle).scale(reach))));
        Vec3 end = this.fight.cage() == null ? this.fight.landing(far) : this.ground(far);
        double length = Math.max(RISE, end.subtract(start).horizontalDistance());
        this.boss.setFlying(true);
        this.play(QueenTrack.BODY, QueenMove.GUST, 0.0D);
        this.sound(AntarchySoundEvents.QUEEN_FLY_LOOP.get(), start, 4.0F, 1.0F);
        this.fight.face(aim);
        this.crossUntil = LIFT + length / CROSS_SPEED;
        this.nextDrop = LIFT + DROP_EVERY;
        long now = this.fight.now();
        this.boss.followPath(MotionPath.from(now, start)
                .to(this.tick(LIFT) - now, start.add(up), MotionPath.Ease.OUT)
                .to(this.tick(this.crossUntil) - now, end.add(up), MotionPath.Ease.LINEAR)
                .to(this.tick(this.crossUntil + LAND) - now, end, MotionPath.Ease.IN)
                .build());
        this.touchDown(this.crossUntil + LAND);
        this.at(this.crossUntil + LAND, () -> {
            this.fight.effects().crash(end, 6.0D);
            this.fight.effects().shake(0.8F, 10);
        });
        this.until(this.crossUntil + LAND + QueenMove.LAND.length() - QueenMove.SLAM);
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (time < this.nextDrop || time > this.crossUntil) {
            return;
        }
        this.nextDrop += DROP_EVERY;
        LivingEntity below = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity foe : this.fight.foes()) {
            if (this.fight.upOf(foe) != this.up()) {
                continue;
            }
            double distance = foe.distanceToSqr(this.boss);
            if (distance < best) {
                best = distance;
                below = foe;
            }
        }
        if (below == null) {
            return;
        }
        GroundMark mark = this.circle(below.position(), FireballRain.RADIUS, time, time + FireballRain.FLIGHT, 0.1D);
        if (!this.fight.canWarnAt(now) || !this.fair(mark)) {
            return;
        }
        Vec3 belly = this.boss.position().add(0.0D, 4.0D * this.up(), 0.0D);
        FireballRain.lob(this, belly, mark, false);
    }
}
