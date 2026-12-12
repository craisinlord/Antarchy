package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SnapAttack extends EmperorAttack {
    private static final double[] HITS = {1.75D, 3.0D, 4.25D};
    private static final double[] WINDUPS = {1.3D, 1.2D, 1.2D};
    private static final double COMMIT_SECONDS = 0.4D;
    private static final double FASTER = 1.3D;
    private static final double HALF = 1.75D;
    private static final double LENGTH = 6.6D;
    private static final double REACH = 4.6D;
    private static final double LONGEST_STEP = 5.0D;
    private static final double LAST_STEP = 2.5D;

    private final boolean reply;
    @Nullable
    private final LivingEntity victim;

    SnapAttack(EmperorFight fight) {
        this(fight, false, null);
    }

    private SnapAttack(EmperorFight fight, boolean reply, @Nullable LivingEntity victim) {
        super(fight);
        this.reply = reply;
        this.victim = victim;
    }

    static SnapAttack reply(EmperorFight fight, LivingEntity victim) {
        return new SnapAttack(fight, true, victim);
    }

    @Override
    protected EmperorAction action() {
        return this.reply ? EmperorAction.REPLY_SNAP : EmperorAction.SNAP;
    }

    @Override
    protected double speed() {
        return super.speed() * FASTER;
    }

    @Override
    @Nullable
    protected LivingEntity quarry() {
        return this.victim != null && this.boss.canTargetEntity(this.victim) ? this.victim : super.quarry();
    }

    @Override
    protected void script() {
        for (int i = 0; i < (this.reply ? 1 : HITS.length); i++) {
            double hit = HITS[i];
            int side = i == 1 ? -1 : 1;
            float pitch = 1.05F - i * 0.1F;
            this.at(hit - WINDUPS[i], () -> this.windUp(hit, pitch));
            this.at(this.commit(hit, COMMIT_SECONDS), () -> this.swing(hit, side, pitch));
        }
    }

    private void windUp(double hit, float pitch) {
        this.track();
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 1.0F, pitch + 0.25F);
        Vec3 from = this.ground();
        long now = this.fight.now();
        this.boss.followPath(MotionPath.from(now, from)
                .to(Math.max(1L, this.tick(this.commit(hit, COMMIT_SECONDS)) - now), this.closer(from, this.aim(from), LONGEST_STEP), MotionPath.Ease.SMOOTH).build());
    }

    private Vec3 closer(Vec3 from, double angle, double longest) {
        LivingEntity quarry = this.quarry();
        double gap = quarry == null ? 0.0D : quarry.position().subtract(from).horizontalDistance() - REACH;
        return this.fight.advance(from, angle, Math.min(longest, Math.max(0.0D, gap)));
    }

    private void swing(double hit, int side, float pitch) {
        Vec3 from = this.ground();
        double angle = this.aim(from);
        Vec3 near = this.closer(from, angle, LAST_STEP);
        Vec3 end = this.fight.advance(near, angle, 0.7D);
        long now = this.fight.now();
        this.face(angle);
        this.boss.followPath(MotionPath.from(now, from)
                .to(Math.max(1L, this.tick(hit - 0.1D) - now), near, MotionPath.Ease.SMOOTH)
                .to(Math.max(2L, this.tick(hit) - now), end, MotionPath.Ease.IN).build());
        Vec3 corner = EmperorFight.beside(EmperorFight.off(near, angle, 0.4D), angle, HALF * side);
        GroundMark mark = this.lane(corner, angle, HALF, LENGTH, this.commit(hit, COMMIT_SECONDS), hit, 0.0D);
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.CLAW, () -> {
            this.fight.effects().slamAlong(corner, angle, LENGTH);
            this.boss.shake(0.4F, 6);
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.5F, pitch);
        }).unmarked());
    }
}
