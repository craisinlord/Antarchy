package com.craisinlord.antarchy.content.entity.queen;

import org.jetbrains.annotations.Nullable;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class QueenAnimationController extends AnimationController<QueenEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private final QueenTrack track;
    private QueenMove move = QueenMove.NONE;
    private double time;

    public QueenAnimationController(QueenEntity queen, @Nullable QueenTrack track) {
        super(queen, track == null ? "stance" : track.controller(), 0, QueenAnimationController::choose);
        this.track = track;
    }

    private static PlayState choose(AnimationState<QueenEntity> state) {
        QueenAnimationController controller = (QueenAnimationController) state.<QueenEntity>getController();
        QueenEntity queen = state.getAnimatable();
        if (controller.track == null) {
            return state.setAndContinue(queen.isFlying() ? FLY : queen.isStriding() ? WALK : IDLE);
        }
        String clip = controller.move.playing(controller.time) ? controller.move.clip(controller.track.head()) : null;
        if (clip != null) {
            return state.setAndContinue(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        }
        return PlayState.STOP;
    }

    @Override
    public void process(CoreGeoModel<QueenEntity> model, AnimationState<QueenEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        if (this.track != null) {
            this.move = this.animatable.move(this.track);
            this.time = this.animatable.moveTime(this.track, BossClock.renderTime(state.getPartialTick()));
        }
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (!this.move.playing(this.time) || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        return Mth.clamp(this.move.clipTime(this.time) * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
