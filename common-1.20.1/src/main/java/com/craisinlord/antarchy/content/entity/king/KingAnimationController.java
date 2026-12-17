package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;

public final class KingAnimationController extends AnimationController<KingEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private final KingTrack track;
    private KingMove move = KingMove.NONE;
    private double time;

    public KingAnimationController(KingEntity king, KingTrack track) {
        super(king, track.controller(), BLEND_TICKS, KingAnimationController::choose);
        this.track = track;
    }

    private static PlayState choose(AnimationState<KingEntity> state) {
        KingAnimationController controller = (KingAnimationController) state.<KingEntity>getController();
        KingEntity king = state.getAnimatable();
        KingMove move = controller.move;
        if (move.loops() && move.playing(controller.time)) {
            return state.setAndContinue(move == KingMove.FLY ? FLY : WALK);
        }
        String clip = move.playing(controller.time) ? move.clip(controller.track.head()) : null;
        if (clip != null) {
            return state.setAndContinue(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        }
        if (controller.track != KingTrack.BODY) {
            return PlayState.STOP;
        }
        if (king.isFlying()) {
            return state.setAndContinue(FLY);
        }
        return state.setAndContinue(king.isStriding() ? WALK : IDLE);
    }

    @Override
    public void process(CoreGeoModel<KingEntity> model, AnimationState<KingEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        this.move = this.animatable.move(this.track);
        this.time = this.animatable.moveTime(this.track, BossClock.renderTime(state.getPartialTick()));
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.move.loops() || !this.move.playing(this.time) || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        return Mth.clamp(this.time * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
