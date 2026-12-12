package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ReturnFire extends QueenHeadAttack {
    private static final double FIRE = 0.9D;
    private static final double LOCK = 0.35D;
    private static final double SPEED = 18.0D;
    private static final double PAST = 10.0D;
    private static final double FLICKER = 0.9D;
    private static final double CHEST = 1.0D;
    private static final double BALL_RADIUS = 0.8D;
    private static final float SIZE = 1.4F;

    @Nullable
    private QueenFireballEntity ball;
    @Nullable
    private QueenStrike strike;

    ReturnFire(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return FIRE - LOCK;
    }

    @Override
    protected void script() {
        this.shoot(FIRE - QueenMove.WHIP);
        this.at(FIRE - LOCK, () -> {
            Vec3 aim = this.aim();
            Vec3 mouth = this.mouth(this.head);
            Vec3 toward = QueenFight.flat(mouth, aim);
            double reach = Math.max(PAST, this.fight.floor().reach(aim, QueenFight.angleTo(mouth, aim), PAST));
            Vec3 stop = this.ground(aim.add(toward.scale(reach))).add(0.0D, CHEST * this.up(), 0.0D);
            double out = stop.distanceTo(mouth) / SPEED;
            double turn = FIRE + out;
            double back = turn + FLICKER;
            long start = this.tick(FIRE);
            MotionPath path = MotionPath.from(start, mouth)
                    .to(this.tick(turn) - start, stop, MotionPath.Ease.LINEAR)
                    .to(this.tick(back) - start, stop, MotionPath.Ease.LINEAR)
                    .to(this.tick(back + out) - start, mouth, MotionPath.Ease.LINEAR)
                    .build();
            this.at(FIRE, () -> {
                QueenFireballEntity ball = this.prop(QueenFireballEntity.launch(this.fight.level(), this.boss, path, SIZE));
                this.ball = ball;
                ball.setDeflectable(true);
                ball.flicker(this.tick(turn), this.tick(back));
                this.strike = this.strike(this.lane(mouth, stop, BALL_RADIUS, FIRE, FIRE, back + out - FIRE), QueenHit.FIREBALL, null)
                        .rolling(ball::center, BALL_RADIUS);
                this.sound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), mouth, 2.0F, 1.4F);
                this.at(back, () -> this.sound(SoundEvents.BLAZE_SHOOT, stop, 2.0F, 0.8F));
            });
            this.until(back + out + 0.2D);
        });
        this.until(FIRE + 6.0D);
    }

    @Override
    protected void everyTick(long now) {
        QueenFireballEntity ball = this.ball;
        if (ball != null && ball.deflected()) {
            QueenStrike flying = this.strike;
            this.fight.withdrawLive(strike -> strike == flying);
            this.release(ball);
            this.ball = null;
        }
    }
}
