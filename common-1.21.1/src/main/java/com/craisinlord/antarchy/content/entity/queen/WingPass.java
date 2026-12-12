package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.List;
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
        double length = Math.max(RISE, this.fight.floor().reach(start, angle, CROSS));
        Vec3 end = this.ground(start.add(QueenFight.heading(angle).scale(length)));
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
        this.at(this.crossUntil + LAND, () -> {
            this.boss.setFlying(false);
            this.fight.effects().crash(end, 6.0D);
            this.fight.effects().shake(0.8F, 10);
        });
        this.until(this.crossUntil + LAND + 0.3D);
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
        if (!this.fight.canWarnAt(now) || !this.fight.staysFair(List.of(mark))) {
            return;
        }
        Vec3 belly = this.boss.position().add(0.0D, 4.0D * this.up(), 0.0D);
        FireballRain.lob(this, belly, mark);
    }
}
