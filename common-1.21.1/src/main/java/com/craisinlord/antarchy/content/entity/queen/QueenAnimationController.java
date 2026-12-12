package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class QueenAnimationController extends AnimationController<QueenEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private final QueenTrack track;
    private QueenMove move = QueenMove.NONE;
    private double time;

    public QueenAnimationController(QueenEntity queen, QueenTrack track) {
        super(queen, track.controller(), BLEND_TICKS, QueenAnimationController::choose);
        this.track = track;
    }

    private static PlayState choose(AnimationState<QueenEntity> state) {
        QueenAnimationController controller = (QueenAnimationController) state.<QueenEntity>getController();
        QueenEntity queen = state.getAnimatable();
        String clip = controller.move.playing(controller.time) ? controller.move.clip(controller.track.head()) : null;
        if (clip != null) {
            return state.setAndContinue(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
        }
        if (controller.track != QueenTrack.BODY) {
            return PlayState.STOP;
        }
        if (queen.isFlying()) {
            return state.setAndContinue(FLY);
        }
        return state.setAndContinue(queen.isStriding() ? WALK : IDLE);
    }

    @Override
    public void process(GeoModel<QueenEntity> model, AnimationState<QueenEntity> state, Map<String, GeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        this.move = this.animatable.move(this.track);
        this.time = this.animatable.moveTime(this.track, BossClock.renderTime(state.getPartialTick()));
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (!this.move.playing(this.time) || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        return Mth.clamp(this.time * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
