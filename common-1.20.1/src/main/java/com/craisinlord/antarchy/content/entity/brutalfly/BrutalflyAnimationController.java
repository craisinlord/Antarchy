package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.anthology.boss.BossClock;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class BrutalflyAnimationController extends AnimationController<BrutalflyEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("fly_idle");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double BLEND_SECONDS = BLEND_TICKS / 20.0D;
    private static final double LAST_FRAME_MARGIN = 0.01D;
    private static final float WALKING_SPEED = 0.02F;
    private static final float STEP_OUT = (float) HatchSequence.OUT_AHEAD * 16.0F;

    @Nullable
    private BrutalflyAction.Cut cut;
    private double time;
    private boolean cocooned;

    public BrutalflyAnimationController(BrutalflyEntity brutalfly) {
        super(brutalfly, "main", BLEND_TICKS, BrutalflyAnimationController::choose);
    }

    private static PlayState choose(AnimationState<BrutalflyEntity> state) {
        BrutalflyAnimationController controller = (BrutalflyAnimationController) state.<BrutalflyEntity>getController();
        BrutalflyAction.Cut cut = controller.cut;
        if (cut == null) {
            controller.transitionLength(BLEND_TICKS);
            BrutalflyEntity brutalfly = state.getAnimatable();
            if (brutalfly.airborne()) {
                return state.setAndContinue(HOVER);
            }
            return state.setAndContinue(brutalfly.walkAnimation.speed() > WALKING_SPEED ? WALK : IDLE);
        }
        controller.transitionLength(controller.blends() ? BLEND_TICKS : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.cut != null && this.cut.rate() > 0.0D && this.time - this.cut.from() < BLEND_SECONDS * 2.0D;
    }

    @Override
    public void process(CoreGeoModel<BrutalflyEntity> model, AnimationState<BrutalflyEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        BrutalflyAction action = this.animatable.action();
        this.time = this.animatable.actionTime(BossClock.renderTime(state.getPartialTick()));
        this.cut = action.cutAt(this.time);
        if (this.cocooned && !action.inCocoon()) {
            stepOut(snapshots.get("body"));
        }
        this.cocooned = action.inCocoon();
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    private static void stepOut(@Nullable BoneSnapshot body) {
        if (body != null) {
            body.updateOffset(body.getOffsetX(), body.getOffsetY(), body.getOffsetZ() + STEP_OUT);
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double clip = this.cut.clipTime(this.time);
        if (this.blends()) {
            double caught = Math.max(0.0D, (this.time - this.cut.from() - BLEND_SECONDS) * 2.0D);
            clip = this.cut.clipTime(this.cut.from() + caught);
        }
        return Mth.clamp(clip * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
