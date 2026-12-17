package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class QueenAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final double LAST_FRAME_MARGIN = 0.0005D;

    private QueenAnimationController() {
    }

    public static AnimationController<QueenEntity> create(QueenEntity queen, @Nullable QueenTrack track) {
        if (track == null) {
            return new AnimationController<>("stance", 0, state -> state.setAndContinue(queen.isFlying() ? FLY : queen.isStriding() ? WALK : IDLE));
        }
        return new AnimationController<>(track.controller(), 0, state -> choose(queen, track, state));
    }

    private static PlayState choose(QueenEntity queen, QueenTrack track, AnimationTest<QueenEntity> state) {
        QueenMove move = queen.move(track);
        double time = queen.moveTime(track, BossClock.renderTime(state.renderState().getPartialTick()));
        String clip = move.playing(time) ? move.clip(track.head()) : null;
        if (clip == null) {
            return PlayState.STOP;
        }
        AnimationController<QueenEntity> controller = state.controller();
        controller.setAnimation(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        seek(controller, move.clipTime(time));
        return PlayState.CONTINUE;
    }

    static void seek(AnimationController<?> controller, double seconds) {
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            double last = Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() - LAST_FRAME_MARGIN);
            controller.setTimelineTime(Math.clamp(seconds, 0.0D, last));
        }
    }
}
