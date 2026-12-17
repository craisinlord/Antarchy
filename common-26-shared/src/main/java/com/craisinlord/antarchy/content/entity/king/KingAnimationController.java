package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;

public final class KingAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double BLEND_SECONDS = BLEND_TICKS / 20.0D;
    private static final double LAST_FRAME_MARGIN = 0.0005D;

    private KingAnimationController() {
    }

    public static AnimationController<KingEntity> create(KingEntity king, KingTrack track) {
        return new AnimationController<>(track.controller(), BLEND_TICKS, state -> choose(king, track, state));
    }

    private static PlayState choose(KingEntity king, KingTrack track, AnimationTest<KingEntity> state) {
        KingMove move = king.move(track);
        double time = king.moveTime(track, BossClock.renderTime(state.renderState().getPartialTick()));
        if (move.loops() && move.playing(time)) {
            return state.setAndContinue(move == KingMove.FLY ? FLY : WALK);
        }
        String clip = move.playing(time) ? move.clip(track.head()) : null;
        if (clip != null) {
            AnimationController<KingEntity> controller = state.controller();
            controller.setAnimation(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
            if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
                seek(controller, time);
            }
            return PlayState.CONTINUE;
        }
        if (track != KingTrack.BODY) {
            return PlayState.STOP;
        }
        if (king.isFlying()) {
            return state.setAndContinue(FLY);
        }
        return state.setAndContinue(king.isStriding() ? WALK : IDLE);
    }

    private static void seek(AnimationController<KingEntity> controller, double time) {
        double clipStart = controller.getTimeline().getTransitionLength() / 20.0D;
        double at = time < BLEND_SECONDS ? clipStart * time / BLEND_SECONDS : clipStart + time;
        controller.setTimelineTime(Math.clamp(at, 0.0D, Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() - LAST_FRAME_MARGIN)));
    }
}
