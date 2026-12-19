package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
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

public final class KingAnimationController extends AnimationController<KingEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private final KingTrack track;
    private KingMove move = KingMove.NONE;
    private double time;

    public KingAnimationController(KingEntity king, @Nullable KingTrack track) {
        super(king, track == null ? "stance" : track.controller(), 0, KingAnimationController::choose);
        this.track = track;
    }

    private static PlayState choose(AnimationState<KingEntity> state) {
        KingAnimationController controller = (KingAnimationController) state.<KingEntity>getController();
        KingEntity king = state.getAnimatable();
        if (controller.track == null) {
            boolean moving = controller.move.isStance() && controller.move.playing(controller.time);
            boolean flying = moving ? controller.move == KingMove.FLY : king.isFlying();
            return state.setAndContinue(flying ? FLY : moving || king.isStriding() ? WALK : IDLE);
        }
        String clip = !controller.move.isStance() && controller.move.playing(controller.time) ? controller.move.clip() : null;
        if (clip != null) {
            return state.setAndContinue(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        }
        return PlayState.STOP;
    }

    @Override
    public void process(CoreGeoModel<KingEntity> model, AnimationState<KingEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        KingTrack watched = this.track == null ? KingTrack.BODY : this.track;
        this.move = this.animatable.move(watched);
        this.time = this.animatable.moveTime(watched, BossClock.renderTime(state.getPartialTick()));
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.track == null || !this.move.playing(this.time) || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        return Mth.clamp(this.move.frame(this.time) * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
