package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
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

public final class HerculesAnimationController extends AnimationController<HerculesBeetleEntity> {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private HerculesAction.Cut cut;
    private HerculesAction action = HerculesAction.NONE;
    private double actionTick;
    private double endedAt = -100.0D;
    private boolean smoothEnd;

    public HerculesAnimationController(HerculesBeetleEntity beetle, AnimationStateHandler<HerculesBeetleEntity> everyday) {
        super(beetle, "main_controller", 0, state -> choose(state, everyday));
    }

    private static PlayState choose(AnimationState<HerculesBeetleEntity> state, AnimationStateHandler<HerculesBeetleEntity> everyday) {
        HerculesAnimationController controller = (HerculesAnimationController) state.<HerculesBeetleEntity>getController();
        HerculesAction.Cut cut = controller.cut;
        if (cut == null) {
            boolean settling = controller.smoothEnd && BossClock.renderTime(state.getPartialTick()) - controller.endedAt < BLEND_TICKS;
            controller.transitionLength(settling ? BLEND_TICKS : 0);
            return everyday.handle(state);
        }
        controller.transitionLength(controller.blends() ? BLEND_TICKS : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.cut != null && this.action.blends() && this.cut.from() <= 0.0D && this.actionTick < BLEND_TICKS * 2.0D;
    }

    @Override
    public void process(CoreGeoModel<HerculesBeetleEntity> model, AnimationState<HerculesBeetleEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        HerculesAction current = this.animatable.action();
        double now = BossClock.renderTime(state.getPartialTick());
        if (current == HerculesAction.NONE && this.action != HerculesAction.NONE) {
            this.endedAt = now;
            this.smoothEnd = this.action != HerculesAction.CRUSHED;
        }
        this.action = current;
        this.actionTick = now - this.animatable.actionStart();
        this.cut = current == HerculesAction.NONE ? null : current.cutAt(this.actionTick);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (this.cut != null && this.transitionLength == 0.0D && this.getAnimationState() == State.TRANSITIONING) {
            super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double caughtUp = this.blends() ? Math.max(0.0D, (this.actionTick - BLEND_TICKS) * 2.0D) : this.actionTick;
        return Mth.clamp(this.cut.clipTick(caughtUp), 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
