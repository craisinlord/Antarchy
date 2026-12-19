package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class KingAnimationController {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final double LAST_FRAME_MARGIN = 0.0005D;

    private KingAnimationController() {
    }

    public static AnimationController<KingEntity> create(KingEntity king, @Nullable KingTrack track) {
        return new AnimationController<>(track == null ? "stance" : track.controller(), 0, state -> choose(king, track, state));
    }

    private static PlayState choose(KingEntity king, @Nullable KingTrack track, AnimationTest<KingEntity> state) {
        KingTrack watched = track == null ? KingTrack.BODY : track;
        KingMove move = king.move(watched);
        double time = king.moveTime(watched, BossClock.renderTime(state.renderState().getPartialTick()));
        if (track == null) {
            boolean moving = move.isStance() && move.playing(time);
            boolean flying = moving ? move == KingMove.FLY : king.isFlying();
            return state.setAndContinue(flying ? FLY : moving || king.isStriding() ? WALK : IDLE);
        }
        String clip = !move.isStance() && move.playing(time) ? move.clip() : null;
        if (clip == null) {
            return PlayState.STOP;
        }
        AnimationController<KingEntity> controller = state.controller();
        controller.setAnimation(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        seek(controller, move.frame(time));
        return PlayState.CONTINUE;
    }

    static void seek(AnimationController<?> controller, double seconds) {
        if (controller.getTimeline() != null && controller.getCurrentAnimationPoint() != null) {
            double last = Math.max(0.0D, controller.getTimeline().lastAnimationEndTime() - LAST_FRAME_MARGIN);
            controller.setTimelineTime(Math.clamp(seconds, 0.0D, last));
        }
    }
}
