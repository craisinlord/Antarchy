package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MantisFollower {
    private static final double BOW_RANGE = 7.5D;
    private static final double RISE_RANGE = 9.5D;
    private static final int SHORTEST_BOW = 30;
    private static final int SWAY_TICKS = 23;
    private static final int DASH_TICKS = 6;
    private static final int DART_REST = 22;
    private static final int KNOCK_TICKS = 15;
    private static final int LIE_TICKS = 60;
    private static final int DEATH_TICKS = 24;
    private static final double KNOCK_HEIGHT = 2.2D;

    private final MantisEntity mantis;
    private final List<Step> steps = new ArrayList<>();
    private long bowedAt;

    public MantisFollower(MantisEntity mantis) {
        this.mantis = mantis;
    }

    public void forget() {
        this.steps.clear();
        if (this.mantis.isActing()) {
            this.mantis.endAction();
        }
    }

    public boolean free() {
        return this.steps.isEmpty() && !this.mantis.isPassenger()
                && (!this.mantis.isActing() || this.mantis.action() == MantisAction.BOW);
    }

    public void tick(@Nullable AlphaMantisEntity alpha) {
        long now = this.mantis.level().getGameTime();
        for (Step step : List.copyOf(this.steps)) {
            if (now >= step.at() && this.steps.remove(step)) {
                step.action().run();
            }
        }
        if (this.mantis.isPassenger() || !this.steps.isEmpty() || !this.mantis.isAlive()) {
            return;
        }
        boolean bowing = this.mantis.action() == MantisAction.BOW;
        if (this.mantis.isActing() && !bowing) {
            this.mantis.endAction();
        }
        double distance = alpha == null ? Double.MAX_VALUE : AlphaFight.flatDistance(alpha.position(), this.mantis.position());
        boolean awed = alpha != null && alpha.awes() && distance < (bowing ? RISE_RANGE : BOW_RANGE);
        if (bowing && !awed && now - this.bowedAt > SHORTEST_BOW) {
            this.mantis.endAction();
        } else if (!bowing && awed && this.mantis.onGround()) {
            this.bow(alpha.position());
        }
    }

    private void bow(Vec3 to) {
        this.bowedAt = this.mantis.level().getGameTime();
        this.mantis.startAction(MantisAction.BOW, this.bowedAt);
        this.mantis.stay();
        this.mantis.faceNow(AlphaFight.angleTo(this.mantis.position(), to));
    }

    void flyIn(Vec3 from, Vec3 to, int ticks) {
        long now = this.begin(MantisAction.MINI_FLY);
        this.mantis.faceNow(AlphaFight.angleTo(from, to));
        Vec3 near = from.lerp(to, 0.75D).add(0.0D, 1.6D, 0.0D);
        this.mantis.follow(MantisPath.throughAir(MotionPath.from(now, from).to(ticks * 0.7D, near, MotionPath.Ease.LINEAR)
                .to(ticks, to, MotionPath.Ease.OUT).build()));
        this.later(now + ticks, this.mantis::endAction);
        this.mantis.playSound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 1.2F, 1.2F);
    }

    void dart(double angle, Vec3 to, long strike) {
        this.begin(MantisAction.MINI_SWAY);
        this.mantis.startAction(MantisAction.MINI_SWAY, strike - SWAY_TICKS);
        this.mantis.stay();
        this.mantis.turnTo(angle, 180.0F);
        this.later(strike, () -> {
            this.mantis.startAction(MantisAction.MINI_LUNGE, strike);
            this.slide(to, strike, DASH_TICKS, MotionPath.Ease.LINEAR);
            this.mantis.playSound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.0F, 1.2F);
        });
        this.later(strike + DART_REST, this.mantis::endAction);
    }

    void knock(Vec3 to, boolean dies, @Nullable Runnable death) {
        long now = this.begin(MantisAction.KNOCKED);
        Vec3 from = this.mantis.position();
        this.mantis.follow(MantisPath.throughAir(MotionPath.from(now, from).arc(KNOCK_TICKS, to, MotionPath.Ease.OUT, KNOCK_HEIGHT).build()));
        this.mantis.playSound(AntarchySoundEvents.MANTIS_HURT.get(), 1.2F, 1.3F);
        if (dies && death != null) {
            this.later(now + DEATH_TICKS, death);
        } else {
            this.later(now + LIE_TICKS, this.mantis::endAction);
        }
    }

    public void caught(double angle) {
        this.steps.clear();
        this.mantis.motion().stop();
        this.mantis.startAction(MantisAction.CAUGHT, this.mantis.level().getGameTime());
        this.mantis.faceNow(angle);
    }

    private long begin(MantisAction action) {
        long now = this.mantis.level().getGameTime();
        this.steps.clear();
        this.mantis.startAction(action, now);
        return now;
    }

    private void slide(Vec3 to, long from, int ticks, MotionPath.Ease ease) {
        Vec3 at = this.mantis.position();
        this.mantis.follow(MantisPath.overGround(MotionPath.from(from, new Vec3(at.x, 0.0D, at.z))
                .to(ticks, new Vec3(to.x, 0.0D, to.z), ease).build()));
    }

    private void later(long at, Runnable action) {
        this.steps.add(new Step(at, action));
    }

    private record Step(long at, Runnable action) {
    }
}
