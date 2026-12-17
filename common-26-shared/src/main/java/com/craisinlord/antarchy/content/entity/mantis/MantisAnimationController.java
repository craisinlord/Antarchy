package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class MantisAnimationController {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final MantisAction.Cut STAND = MantisAction.Cut.loop("idle", 40.0D);
    private static final MantisAction.Cut WALK = MantisAction.Cut.stride("walk", 40.0D);
    private static final MantisAction.Cut SMALL_WALK = MantisAction.Cut.stride("walk", 20.0D);
    private static final MantisAction.Cut FALL_DEAD = MantisAction.Cut.play("death");
    private static final int EVERYDAY_BLEND_TICKS = 3;
    private static final int SNAP_TICKS = 1;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private final MantisEntity mantis;
    private final AnimationController.AnimationStateHandler<MantisEntity> everyday;
    private final AnimationController<MantisEntity> controller;
    @Nullable
    private MantisAction.Cut cut;
    private MantisAction action = MantisAction.NONE;
    private double cutTick;
    private double cutSince;
    private double changedAt;
    private double phase;
    private double phaseFrom;
    private double clipTick = -1.0D;
    private int changes;

    public MantisAnimationController(MantisEntity mantis, AnimationController.AnimationStateHandler<MantisEntity> everyday) {
        this.mantis = mantis;
        this.everyday = everyday;
        this.controller = new AnimationController<>("main_controller", EVERYDAY_BLEND_TICKS, this::choose);
    }

    public AnimationController<MantisEntity> controller() {
        return this.controller;
    }

    public double clipTick(String clip) {
        return this.cut != null && this.cut.clip().equals(clip) ? this.clipTick : -1.0D;
    }

    private PlayState choose(AnimationTest<MantisEntity> state) {
        this.pickCut(state.renderState().getPartialTick());
        if (this.cut == null) {
            this.controller.setTransitionTicks(EVERYDAY_BLEND_TICKS);
            return this.everyday.handle(state);
        }
        this.controller.setTransitionTicks(this.blends() ? this.action.blendTicks() : SNAP_TICKS);
        this.controller.setAnimation(CLIPS.computeIfAbsent(this.cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
        if (this.controller.getTimeline() != null && this.controller.getCurrentAnimationPoint() != null) {
            this.seek();
        }
        return PlayState.CONTINUE;
    }

    private boolean blends() {
        return this.changes > 1 && this.cutSince < this.action.blendTicks() * 2.0D;
    }

    @Nullable
    private MantisAction.Cut everyday() {
        if (this.mantis.walksUpright()) {
            return this.mantis.motion().striding() ? WALK : STAND;
        }
        if (this.mantis.fallsDead()) {
            return FALL_DEAD;
        }
        return this.mantis.walks() ? SMALL_WALK : null;
    }

    private void pickCut(float partialTick) {
        double now = BossClock.renderTime(partialTick);
        MantisAction.Cut before = this.cut;
        this.action = this.mantis.action();
        this.phase = this.mantis.motion().phase(partialTick);
        if (this.action == MantisAction.NONE) {
            this.cut = this.everyday();
            this.cutTick = this.cut == FALL_DEAD ? this.mantis.deathTime + partialTick : now;
        } else {
            this.cutTick = now - this.mantis.actionStart();
            this.cut = this.action.cut();
        }
        if (!Objects.equals(before, this.cut)) {
            this.changedAt = now;
            this.phaseFrom = this.phase;
            this.changes++;
        }
        this.cutSince = now - this.changedAt;
        if (this.changes > 1 && this.cutSince < this.action.blendTicks()) {
            this.phaseFrom = this.phase;
        }
        this.clipTick = -1.0D;
    }

    private void seek() {
        double clipStart = this.controller.getTimeline().getTransitionLength();
        double end = Math.max(0.0D, this.controller.getTimeline().lastAnimationEndTime() * 20.0D - LAST_FRAME_MARGIN);
        int blend = this.action.blendTicks();
        if (this.blends() && this.cutSince < blend) {
            this.play(Math.max(0.0D, clipStart * this.cutSince / blend), end);
            return;
        }
        double time;
        if (this.cut.loopLength() > 0.0D) {
            double since = this.cut.strides() ? this.phase - this.phaseFrom : Math.max(0.0D, this.cutSince - (this.changes > 1 ? blend : 0));
            time = Mth.positiveModulo(since, this.cut.loopLength());
        } else {
            time = Math.max(0.0D, this.cutTick);
            if (this.blends() && time < blend * 2.0D) {
                time = Math.max(0.0D, (time - blend) * 2.0D);
            }
        }
        this.clipTick = Math.clamp(time, 0.0D, Math.max(0.0D, end - clipStart));
        this.play(clipStart + time, end);
    }

    private void play(double at, double end) {
        this.controller.setTimelineTime(Math.clamp(at, 0.0D, end) / 20.0D);
    }
}
