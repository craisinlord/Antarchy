package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;

public final class SmallScorpionAnimationController extends AnimationController<ScorpionEntity> {
    private static final int BLEND_TICKS = 3;
    private static final double STING_FRACTION = 0.5D;
    private static final double RUN_FRACTION = 0.3D;

    private float partialTick;

    public SmallScorpionAnimationController(ScorpionEntity scorpion, AnimationStateHandler<ScorpionEntity> handler) {
        super(scorpion, "main", BLEND_TICKS, handler);
    }

    @Override
    public void process(CoreGeoModel<ScorpionEntity> model, AnimationState<ScorpionEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        this.partialTick = state.getPartialTick();
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        SmallStance stance = this.animatable.stance();
        if (!this.animatable.enlisted() || this.currentAnimation == null || this.getAnimationState() != State.RUNNING
                || stance != SmallStance.AIM && stance != SmallStance.RUN) {
            return played;
        }
        double part = Mth.clamp(this.animatable.stanceAge(this.partialTick) / Math.max(1, this.animatable.stanceTicks()), 0.0D, 1.0D);
        double fraction = stance == SmallStance.AIM ? part * STING_FRACTION : STING_FRACTION + part * RUN_FRACTION;
        return fraction * this.currentAnimation.animation().length();
    }
}
