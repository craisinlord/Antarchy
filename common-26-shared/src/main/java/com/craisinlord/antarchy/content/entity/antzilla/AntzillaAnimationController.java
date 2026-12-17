package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.object.PlayState;
import java.util.HashMap;
import java.util.Map;

public final class AntzillaAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final int SNAP_TICKS = 1;
    private static final double BLEND_SECONDS = BLEND_TICKS / 20.0D;
    private static final double LAST_FRAME_MARGIN = 0.0005D;
    private static final float WALKING_SPEED = 0.02F;

    private AntzillaAnimationController() {
    }

    public static AnimationController<AntzillaEntity> create(AntzillaEntity antzilla) {
        return new AnimationController<>("main", BLEND_TICKS, state -> choose(antzilla, state));
    }

    private static PlayState choose(AntzillaEntity antzilla, AnimationTest<AntzillaEntity> state) {
        AnimationController<AntzillaEntity> controller = state.controller();
        AntzillaAction action = antzilla.action();
        double time = antzilla.actionTime(BossClock.renderTime(state.renderState().getPartialTick()));
        AntzillaAction.Cut cut = action == AntzillaAction.NONE ? null : action.cutAt(time);
        if (cut == null || cut.clip() == null) {
            controller.setTransitionTicks(BLEND_TICKS);
            return state.setAndContinue(antzilla.walkAnimation.speed() > WALKING_SPEED ? WALK : IDLE);
        }
        controller.setTransitionTicks(blends(cut, time) ? BLEND_TICKS : SNAP_TICKS);
        controller.setAnimation(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            seek(controller, cut, time);
        }
        return PlayState.CONTINUE;
    }

    private static boolean blends(AntzillaAction.Cut cut, double time) {
        return cut.loop() <= 0.0D && cut.rate() > 0.0D && cut.clipFrom() == 0.0D && time - cut.from() < BLEND_SECONDS * 2.0D;
    }

    private static void seek(AnimationController<AntzillaEntity> controller, AntzillaAction.Cut cut, double time) {
        double clipStart = controller.getTimeline().getTransitionLength() / 20.0D;
        double played = time - cut.from();
        double at = clipStart + cut.clipTime(time);
        if (blends(cut, time)) {
            at = played < BLEND_SECONDS
                    ? clipStart * played / BLEND_SECONDS
                    : clipStart + Math.max(0.0D, (cut.clipTime(time) - BLEND_SECONDS) * 2.0D);
        }
        controller.setTimelineTime(Math.clamp(at, 0.0D, Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() - LAST_FRAME_MARGIN)));
    }
}
