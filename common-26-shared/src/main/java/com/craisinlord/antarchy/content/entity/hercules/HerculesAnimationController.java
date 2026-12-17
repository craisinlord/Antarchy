package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;

public final class HerculesAnimationController {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final int SNAP_TICKS = 1;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private final AnimationController.AnimationStateHandler<HerculesBeetleEntity> everyday;
    private HerculesAction action = HerculesAction.NONE;
    private double endedAt = -100.0D;
    private boolean smoothEnd;

    private HerculesAnimationController(AnimationController.AnimationStateHandler<HerculesBeetleEntity> everyday) {
        this.everyday = everyday;
    }

    public static AnimationController<HerculesBeetleEntity> create(HerculesBeetleEntity beetle, AnimationController.AnimationStateHandler<HerculesBeetleEntity> everyday) {
        HerculesAnimationController chooser = new HerculesAnimationController(everyday);
        return new AnimationController<>("main_controller", 0, state -> chooser.choose(beetle, state));
    }

    private PlayState choose(HerculesBeetleEntity beetle, AnimationTest<HerculesBeetleEntity> state) {
        AnimationController<HerculesBeetleEntity> controller = state.controller();
        HerculesAction current = beetle.action();
        double now = BossClock.renderTime(state.renderState().getPartialTick());
        if (current == HerculesAction.NONE && this.action != HerculesAction.NONE) {
            this.endedAt = now;
            this.smoothEnd = this.action != HerculesAction.CRUSHED;
        }
        this.action = current;
        double actionTick = now - beetle.actionStart();
        HerculesAction.Cut cut = current == HerculesAction.NONE ? null : current.cutAt(actionTick);
        if (cut == null) {
            boolean settling = this.smoothEnd && now - this.endedAt < BLEND_TICKS;
            controller.setTransitionTicks(settling ? BLEND_TICKS : 0);
            return this.everyday.handle(state);
        }
        boolean blends = current.blends() && cut.from() <= 0.0D && actionTick < BLEND_TICKS * 2.0D;
        controller.setTransitionTicks(blends ? BLEND_TICKS : SNAP_TICKS);
        controller.setAnimation(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            seek(controller, cut, actionTick, blends);
        }
        return PlayState.CONTINUE;
    }

    private static void seek(AnimationController<HerculesBeetleEntity> controller, HerculesAction.Cut cut, double actionTick, boolean blends) {
        double clipStart = controller.getTimeline().getTransitionLength();
        double at;
        if (blends) {
            at = actionTick < BLEND_TICKS
                    ? clipStart * actionTick / BLEND_TICKS
                    : clipStart + cut.clipTick((actionTick - BLEND_TICKS) * 2.0D);
        } else {
            at = clipStart + cut.clipTick(actionTick);
        }
        double end = Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() * 20.0D - LAST_FRAME_MARGIN);
        controller.setTimelineTime(Math.clamp(at, 0.0D, end) / 20.0D);
    }
}
