package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;

public final class EmperorAnimationController extends AnimationController<EmperorScorpionEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private EmperorAction.Cut cut;
    private double time;
    private double blend;

    public EmperorAnimationController(EmperorScorpionEntity emperor) {
        super(emperor, "main", BLEND_TICKS, EmperorAnimationController::choose);
    }

    private static PlayState choose(AnimationState<EmperorScorpionEntity> state) {
        EmperorAnimationController controller = (EmperorAnimationController) state.<EmperorScorpionEntity>getController();
        EmperorAction.Cut cut = controller.cut;
        if (cut == null || cut.clip() == null) {
            controller.transitionLength(BLEND_TICKS);
            return state.setAndContinue(state.getAnimatable().isScuttling() ? WALK : IDLE);
        }
        controller.transitionLength(controller.blends() ? BLEND_TICKS : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.cut != null && this.cut.loop() <= 0.0D && this.cut.clipFrom() <= 0.0D && this.time - this.cutStart() < this.blend * 2.0D;
    }

    private double cutStart() {
        return this.cut == null ? 0.0D : Math.max(this.cut.from(), this.animatable.action().from());
    }

    @Override
    public void process(CoreGeoModel<EmperorScorpionEntity> model, AnimationState<EmperorScorpionEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        EmperorAction action = this.animatable.action();
        double now = BossClock.renderTime(state.getPartialTick());
        this.time = this.animatable.actionTime(now);
        this.blend = this.animatable.actionTime(now + BLEND_TICKS) - this.time;
        this.cut = action == EmperorAction.NONE ? null : action.cutAt(this.time);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (this.transitionLength <= 0.0D && this.getAnimationState() == State.TRANSITIONING) {
            super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.cut.clip() == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double clip = this.cut.clipTime(this.time);
        if (this.blends()) {
            double start = this.cutStart();
            clip = this.cut.clipTime(start + this.blend * 2.0D) * Math.max(0.0D, (this.time - start) / this.blend - 1.0D);
        }
        return Mth.clamp(clip * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
