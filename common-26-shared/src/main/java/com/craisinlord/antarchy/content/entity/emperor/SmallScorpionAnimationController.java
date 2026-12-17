package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;

public final class SmallScorpionAnimationController {
    private static final RawAnimation STING = RawAnimation.begin().thenPlay("attack");
    private static final double STING_FRACTION = 0.5D;
    private static final double RUN_FRACTION = 0.3D;
    private static final double LAST_FRAME_MARGIN = 0.0005D;

    private SmallScorpionAnimationController() {
    }

    public static PlayState sting(ScorpionEntity scorpion, AnimationTest<ScorpionEntity> state) {
        AnimationController<ScorpionEntity> controller = state.controller();
        controller.setAnimation(STING);
        if (controller.getTimeline() == null || controller.getCurrentAnimationPoint() == null) {
            return PlayState.CONTINUE;
        }
        double part = Math.clamp(scorpion.stanceAge(state.renderState().getPartialTick()) / Math.max(1, scorpion.stanceTicks()), 0.0D, 1.0D);
        double fraction = scorpion.stance() == SmallStance.AIM ? part * STING_FRACTION : STING_FRACTION + part * RUN_FRACTION;
        double clipStart = controller.getTimeline().getTransitionLength() / 20.0D;
        double end = controller.getTimeline().lastAnimationEndTime();
        controller.setTimelineTime(Math.clamp(clipStart + fraction * (end - clipStart), 0.0D, Math.max(0.0D, end - LAST_FRAME_MARGIN)));
        return PlayState.CONTINUE;
    }
}
