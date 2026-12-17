package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;

final class BrutalflyAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("fly_idle");
    private static final Map<String, RawAnimation> LOOPS = new HashMap<>();
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final int OVERLAY_BLEND_TICKS = 3;
    private static final float WALKING_SPEED = 0.02F;

    private BrutalflyAnimationController() {
    }

    static AnimationController<BrutalflyEntity> main(BrutalflyEntity brutalfly) {
        return new AnimationController<>("main", BLEND_TICKS, state -> choose(brutalfly, state));
    }

    static AnimationController<BrutalflyEntity> overlay(BrutalflyEntity brutalfly) {
        return new AnimationController<>("overlay", OVERLAY_BLEND_TICKS, state -> chooseOverlay(brutalfly, state));
    }

    private static PlayState choose(BrutalflyEntity brutalfly, AnimationTest<BrutalflyEntity> state) {
        double time = brutalfly.actionTime(BossClock.renderTime(state.renderState().getPartialTick()));
        BrutalflyAction.Cut cut = brutalfly.action().cutAt(time);
        AnimationController<BrutalflyEntity> controller = state.controller();
        controller.setTransitionTicks(BLEND_TICKS);
        if (cut == null) {
            controller.setAnimationSpeed(1.0D);
            if (brutalfly.airborne()) {
                return state.setAndContinue(HOVER);
            }
            return state.setAndContinue(brutalfly.walkAnimation.speed() > WALKING_SPEED ? WALK : IDLE);
        }
        controller.setAnimationSpeed(cut.rate());
        if (cut.clipFrom() > 0.0D) {
            controller.setTransitionTicks(0);
            controller.setAnimationTime(Math.clamp(cut.clipTime(time), 0.0D, BrutalflyAction.HATCH.length()));
        }
        if (!brutalfly.inCocoon() && clip("hatch", false).equals(controller.getCurrentRawAnimation())) {
            controller.setTransitionTicks(0);
        }
        return state.setAndContinue(clip(cut.clip(), cut.loop() > 0.0D));
    }

    private static PlayState chooseOverlay(BrutalflyEntity brutalfly, AnimationTest<BrutalflyEntity> state) {
        BrutalflyOverlay overlay = brutalfly.isDeadOrDying() ? BrutalflyOverlay.NONE : brutalfly.overlay();
        if (!overlay.showing(brutalfly.overlayTime(BossClock.renderTime(state.renderState().getPartialTick())))) {
            return PlayState.STOP;
        }
        return state.setAndContinue(clip(overlay.clip(), overlay.loops()));
    }

    private static RawAnimation clip(String name, boolean loops) {
        return loops ? LOOPS.computeIfAbsent(name, clip -> RawAnimation.begin().thenLoop(clip))
                : CLIPS.computeIfAbsent(name, clip -> RawAnimation.begin().thenPlayAndHold(clip));
    }
}
