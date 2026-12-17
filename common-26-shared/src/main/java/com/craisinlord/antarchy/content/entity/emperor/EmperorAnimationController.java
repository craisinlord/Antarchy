package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;

public final class EmperorAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final int SNAP_TICKS = 1;
    private static final double LAST_FRAME_MARGIN = 0.0005D;

    private EmperorAnimationController() {
    }

    public static AnimationController<EmperorScorpionEntity> create(EmperorScorpionEntity emperor) {
        return new AnimationController<>("main", BLEND_TICKS, state -> choose(emperor, state));
    }

    private static PlayState choose(EmperorScorpionEntity emperor, AnimationTest<EmperorScorpionEntity> state) {
        AnimationController<EmperorScorpionEntity> controller = state.controller();
        EmperorAction action = emperor.action();
        double now = BossClock.renderTime(state.renderState().getPartialTick());
        double time = emperor.actionTime(now);
        EmperorAction.Cut cut = action == EmperorAction.NONE ? null : action.cutAt(time);
        if (cut == null || cut.clip() == null) {
            controller.setTransitionTicks(BLEND_TICKS);
            return state.setAndContinue(emperor.isScuttling() ? WALK : IDLE);
        }
        double cutStart = Math.max(cut.from(), action.from());
        double blend = emperor.actionTime(now + BLEND_TICKS) - time;
        boolean blends = cut.loop() <= 0.0D && cut.clipFrom() <= 0.0D && time - cutStart < blend * 2.0D;
        controller.setTransitionTicks(blends ? BLEND_TICKS : SNAP_TICKS);
        controller.setAnimation(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            seek(controller, cut, cutStart, time, blends ? blend : 0.0D);
        }
        return PlayState.CONTINUE;
    }

    private static void seek(AnimationController<EmperorScorpionEntity> controller, EmperorAction.Cut cut, double cutStart, double time, double blend) {
        double clipStart = controller.getTimeline().getTransitionLength() / 20.0D;
        double at = clipStart + cut.clipTime(time);
        if (blend > 0.0D) {
            double blended = (time - cutStart) / blend;
            at = blended < 1.0D ? clipStart * blended : clipStart + cut.clipTime(cutStart + blend * 2.0D) * (blended - 1.0D);
        }
        controller.setTimelineTime(Math.clamp(at, 0.0D, Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() - LAST_FRAME_MARGIN)));
    }
}
