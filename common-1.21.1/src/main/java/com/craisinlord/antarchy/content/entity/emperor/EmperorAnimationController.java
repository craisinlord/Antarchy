package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class EmperorAnimationController extends AnimationController<EmperorScorpionEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double BLEND_SECONDS = BLEND_TICKS / 20.0D;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private EmperorAction.Cut cut;
    private double time;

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
        return this.cut != null && this.cut.loop() <= 0.0D && this.time - this.cutStart() < BLEND_SECONDS * 2.0D;
    }

    private double cutStart() {
        return this.cut == null ? 0.0D : Math.max(this.cut.from(), this.animatable.action().from());
    }

    @Override
    public void process(GeoModel<EmperorScorpionEntity> model, AnimationState<EmperorScorpionEntity> state, Map<String, GeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        EmperorAction action = this.animatable.action();
        this.time = this.animatable.actionTime(BossClock.renderTime(state.getPartialTick()));
        this.cut = action == EmperorAction.NONE ? null : action.cutAt(this.time);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.cut.clip() == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double clip = this.cut.clipTime(this.time);
        if (this.blends()) {
            double first = this.cut.clipTime(this.cutStart());
            clip = first + Math.max(0.0D, (clip - first - BLEND_SECONDS) * 2.0D);
        }
        return Mth.clamp(clip * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
