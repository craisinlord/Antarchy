package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QueenStride {
    private static final double WALK_SPEED = 3.4D;
    private static final double CLOSE_ENOUGH = 15.0D;
    private static final double STEP_SECONDS = 1.0D;
    private static final float TURN_DEGREES = 6.0F;
    private static final double AIRBORNE = 1.5D;

    private final QueenFight fight;
    private long stepEnds;
    private boolean walking;

    QueenStride(QueenFight fight) {
        this.fight = fight;
    }

    void tick(long now) {
        QueenEntity boss = this.fight.boss();
        LivingEntity target = this.fight.target();
        if (target == null || boss.isDeadOrDying()) {
            this.halt();
            return;
        }
        boss.turnTo(QueenFight.angleTo(boss.position(), target.position()), TURN_DEGREES);
        if (now < this.stepEnds) {
            return;
        }
        Vec3 from = boss.position();
        if (Math.abs(from.y - this.fight.ground(from).y) > AIRBORNE) {
            this.halt();
            return;
        }
        Vec3 toward = QueenFight.flat(from, target.position());
        double gap = target.position().subtract(from).horizontalDistance() - CLOSE_ENOUGH;
        if (gap <= 0.5D) {
            this.halt();
            return;
        }
        double speed = this.fight.speed();
        double reach = Math.min(gap, WALK_SPEED * speed * STEP_SECONDS);
        Vec3 next = from.add(toward.scale(reach));
        if (!this.fight.onFloor(next)) {
            this.halt();
            return;
        }
        Vec3 end = this.fight.ground(next);
        long ticks = Math.max(1L, Math.round(reach / (WALK_SPEED * speed) * QueenFight.TICKS));
        boss.followPath(MotionPath.from(now, from).to(ticks, end, MotionPath.Ease.LINEAR).build());
        this.stepEnds = now + ticks;
        this.walking = true;
        boss.setStriding(true);
    }

    void halt() {
        this.stepEnds = 0L;
        if (this.walking) {
            this.walking = false;
            this.fight.boss().setStriding(false);
            this.fight.boss().stopPath();
        }
    }
}
