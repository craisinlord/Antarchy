package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.anthology.boss.BossClock;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.AnimationPointQueue;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class BrutalflyOverlayController extends AnimationController<BrutalflyEntity> {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 3;
    private static final double LAST_FRAME_MARGIN = 0.01D;
    private static final double EASE_OUT = 0.2D;

    private BrutalflyOverlay overlay = BrutalflyOverlay.NONE;
    private double time;

    public BrutalflyOverlayController(BrutalflyEntity brutalfly) {
        super(brutalfly, "overlay", BLEND_TICKS, BrutalflyOverlayController::choose);
    }

    private static PlayState choose(AnimationState<BrutalflyEntity> state) {
        BrutalflyOverlayController controller = (BrutalflyOverlayController) state.<BrutalflyEntity>getController();
        String clip = controller.overlay.clip();
        if (clip == null || !controller.overlay.showing(controller.time)) {
            return PlayState.STOP;
        }
        return state.setAndContinue(CLIPS.computeIfAbsent(clip, name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    @Override
    public void process(CoreGeoModel<BrutalflyEntity> model, AnimationState<BrutalflyEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        this.overlay = this.animatable.isDeadOrDying() ? BrutalflyOverlay.NONE : this.animatable.overlay();
        this.time = this.animatable.overlayTime(BossClock.renderTime(state.getPartialTick()));
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        double left = this.overlay.left(this.time);
        if (this.overlay.showing(this.time) && left < EASE_OUT) {
            this.easeOut(left / EASE_OUT);
        }
    }

    private void easeOut(double share) {
        for (BoneAnimationQueue queue : this.getBoneAnimationQueues().values()) {
            CoreGeoBone bone = queue.bone();
            BoneSnapshot rest = bone.getInitialSnapshot();
            boolean turned = bone.hasRotationChanged();
            blend(queue.rotationXQueue(), turned ? bone.getRotX() - rest.getRotX() : 0.0D, share);
            blend(queue.rotationYQueue(), turned ? bone.getRotY() - rest.getRotY() : 0.0D, share);
            blend(queue.rotationZQueue(), turned ? bone.getRotZ() - rest.getRotZ() : 0.0D, share);
            boolean moved = bone.hasPositionChanged();
            blend(queue.positionXQueue(), moved ? bone.getPosX() : 0.0D, share);
            blend(queue.positionYQueue(), moved ? bone.getPosY() : 0.0D, share);
            blend(queue.positionZQueue(), moved ? bone.getPosZ() : 0.0D, share);
        }
    }

    private static void blend(AnimationPointQueue queue, double base, double share) {
        AnimationPoint point = queue.poll();
        if (point != null) {
            double value = Mth.lerp(share, base, EasingType.lerpWithOverride(point, null));
            queue.add(new AnimationPoint(null, 1.0D, 1.0D, value, value));
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.overlay.clip() == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        return Mth.clamp(this.overlay.clipTime(this.time) * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
