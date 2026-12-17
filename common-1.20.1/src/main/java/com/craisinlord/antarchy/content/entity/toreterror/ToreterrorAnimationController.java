package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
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

public final class ToreterrorAnimationController extends AnimationController<ToreterrorEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("Idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final float WALK_THRESHOLD = 0.06F;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private ToreterrorAction.Cut cut;
    private double actionTick;

    public ToreterrorAnimationController(ToreterrorEntity toreterror) {
        super(toreterror, "main_controller", BLEND_TICKS, ToreterrorAnimationController::choose);
    }

    private static PlayState choose(AnimationState<ToreterrorEntity> state) {
        ToreterrorAnimationController controller = (ToreterrorAnimationController) state.<ToreterrorEntity>getController();
        ToreterrorAction.Cut cut = controller.cut;
        if (cut == null || cut.clip() == null) {
            controller.transitionLength(BLEND_TICKS);
            return state.setAndContinue(cut == null && state.getAnimatable().walkAnimation.speed() > WALK_THRESHOLD ? WALK : IDLE);
        }
        controller.transitionLength(controller.blends() ? BLEND_TICKS : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.cut != null && this.cut.from() <= 0.0D && this.cut.clipFrom() <= 0.0D && this.cut.rate() > 0.0D && this.actionTick < BLEND_TICKS * 2.0D;
    }

    @Override
    public void process(CoreGeoModel<ToreterrorEntity> model, AnimationState<ToreterrorEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        ToreterrorAction action = this.animatable.action();
        this.actionTick = BossClock.renderTime(state.getPartialTick()) - this.animatable.actionStart();
        this.cut = action == ToreterrorAction.NONE ? null : action.cutAt(this.actionTick);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.cut.clip() == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double time = this.cut.clipTick(this.actionTick);
        if (this.blends()) {
            time = Math.max(0.0D, (time - BLEND_TICKS) * 2.0D);
        }
        return Mth.clamp(time, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
