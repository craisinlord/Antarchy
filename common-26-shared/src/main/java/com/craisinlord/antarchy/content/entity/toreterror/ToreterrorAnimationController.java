package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;

public final class ToreterrorAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("Idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final int SNAP_TICKS = 1;
    private static final float WALK_THRESHOLD = 0.06F;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private ToreterrorAnimationController() {
    }

    public static AnimationController<ToreterrorEntity> create(ToreterrorEntity toreterror) {
        return new AnimationController<>("main_controller", BLEND_TICKS, state -> choose(toreterror, state));
    }

    private static PlayState choose(ToreterrorEntity toreterror, AnimationTest<ToreterrorEntity> state) {
        AnimationController<ToreterrorEntity> controller = state.controller();
        ToreterrorAction action = toreterror.action();
        double actionTick = BossClock.renderTime(state.renderState().getPartialTick()) - toreterror.actionStart();
        ToreterrorAction.Cut cut = action == ToreterrorAction.NONE ? null : action.cutAt(actionTick);
        if (cut == null || cut.clip() == null) {
            controller.setTransitionTicks(BLEND_TICKS);
            return state.setAndContinue(cut == null && toreterror.walkAnimation.speed() > WALK_THRESHOLD ? WALK : IDLE);
        }
        controller.setTransitionTicks(blends(cut, actionTick) ? BLEND_TICKS : SNAP_TICKS);
        controller.setAnimation(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            seek(controller, cut, actionTick);
        }
        return PlayState.CONTINUE;
    }

    private static boolean blends(ToreterrorAction.Cut cut, double actionTick) {
        return cut.from() <= 0.0D && cut.clipFrom() <= 0.0D && cut.rate() > 0.0D && actionTick < BLEND_TICKS * 2.0D;
    }

    private static void seek(AnimationController<ToreterrorEntity> controller, ToreterrorAction.Cut cut, double actionTick) {
        double clipStart = controller.getTimeline().getTransitionLength();
        double at = clipStart + cut.clipTick(actionTick);
        if (blends(cut, actionTick)) {
            at = actionTick < BLEND_TICKS
                    ? clipStart * actionTick / BLEND_TICKS
                    : clipStart + Math.max(0.0D, (cut.clipTick(actionTick) - BLEND_TICKS) * 2.0D);
        }
        double end = Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() * 20.0D - LAST_FRAME_MARGIN);
        controller.setTimelineTime(Math.clamp(at, 0.0D, end) / 20.0D);
    }
}
