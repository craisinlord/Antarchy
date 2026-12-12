package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.boss.BossClock;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.AnimationPointQueue;
import software.bernie.geckolib.animation.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class KrakenAnimationController extends AnimationController<KrakenEntity> {
    static final int FADE_TICKS = 7;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final double FADE_SECONDS = FADE_TICKS / KrakenFight.TICKS;
    private static final double LONGEST_STEP = 0.25D;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private KrakenAction.Cut shown;
    private long shownStart;
    private double shownTime;
    private double weight;
    private double lastSeconds = Double.NaN;

    public KrakenAnimationController(KrakenEntity kraken) {
        super(kraken, "action", 0, KrakenAnimationController::choose);
    }

    public static AnimationController<KrakenEntity> idle(KrakenEntity kraken) {
        return new AnimationController<>(kraken, "idle", 0, state -> state.setAndContinue(IDLE));
    }

    private static PlayState choose(AnimationState<KrakenEntity> state) {
        KrakenAnimationController controller = (KrakenAnimationController) state.<KrakenEntity>getController();
        KrakenAction.Cut cut = controller.shown;
        if (cut == null || cut.clip() == null) {
            return PlayState.STOP;
        }
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    @Override
    public void process(GeoModel<KrakenEntity> model, AnimationState<KrakenEntity> state, Map<String, GeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        double ticks = BossClock.renderTime(state.getPartialTick());
        double seconds = ticks / KrakenFight.TICKS;
        double step = Double.isNaN(this.lastSeconds) ? 0.0D : Mth.clamp(seconds - this.lastSeconds, 0.0D, LONGEST_STEP);
        this.lastSeconds = seconds;
        this.follow(ticks, step);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        this.blendOverIdle();
    }

    private void follow(double ticks, double step) {
        KrakenAction action = this.animatable.action();
        double time = this.animatable.actionTime(ticks);
        long start = this.animatable.actionStart();
        KrakenAction.Cut cut = action == KrakenAction.NONE ? null : action.cutAt(time);
        boolean live = this.shown != null && cut == this.shown && start == this.shownStart;
        if (live) {
            this.shownTime = cut.clipTime(time);
        }
        boolean wanted = cut != null && cut.clip() != null && time < action.cutEnd(cut) - FADE_SECONDS;
        if (this.shown == null && wanted) {
            this.shown = cut;
            this.shownStart = start;
            this.shownTime = cut.clipTime(time);
            this.weight = 0.0D;
            this.forceAnimationReset();
            live = true;
        }
        double target = live && wanted ? 1.0D : 0.0D;
        double rate = step / FADE_SECONDS;
        this.weight = target > this.weight ? Math.min(target, this.weight + rate) : Math.max(target, this.weight - rate);
        if (this.weight <= 0.0D && target <= 0.0D) {
            this.shown = null;
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        KrakenAction.Cut cut = this.shown;
        if (cut == null || cut.clip() == null || this.getAnimationState() != State.RUNNING || !this.playing(cut.clip())) {
            return played;
        }
        return Mth.clamp(this.shownTime * KrakenFight.TICKS, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }

    private boolean playing(String clip) {
        return this.currentAnimation != null && clip.equals(this.currentAnimation.animation().name());
    }

    private void blendOverIdle() {
        if (this.shown == null || this.getAnimationState() == State.STOPPED) {
            return;
        }
        double share = this.weight * this.weight * (3.0D - 2.0D * this.weight);
        if (share >= 1.0D) {
            return;
        }
        EasingType easing = this.overrideEasingTypeFunction.apply(this.animatable);
        for (BoneAnimationQueue queue : this.getBoneAnimationQueues().values()) {
            GeoBone bone = queue.bone();
            BoneSnapshot rest = bone.getInitialSnapshot();
            boolean turned = bone.hasRotationChanged();
            mix(queue.rotationXQueue(), turned ? bone.getRotX() - rest.getRotX() : 0.0D, share, easing);
            mix(queue.rotationYQueue(), turned ? bone.getRotY() - rest.getRotY() : 0.0D, share, easing);
            mix(queue.rotationZQueue(), turned ? bone.getRotZ() - rest.getRotZ() : 0.0D, share, easing);
            boolean moved = bone.hasPositionChanged();
            mix(queue.positionXQueue(), moved ? bone.getPosX() : rest.getOffsetX(), share, easing);
            mix(queue.positionYQueue(), moved ? bone.getPosY() : rest.getOffsetY(), share, easing);
            mix(queue.positionZQueue(), moved ? bone.getPosZ() : rest.getOffsetZ(), share, easing);
            boolean scaled = bone.hasScaleChanged();
            mix(queue.scaleXQueue(), scaled ? bone.getScaleX() : rest.getScaleX(), share, easing);
            mix(queue.scaleYQueue(), scaled ? bone.getScaleY() : rest.getScaleY(), share, easing);
            mix(queue.scaleZQueue(), scaled ? bone.getScaleZ() : rest.getScaleZ(), share, easing);
        }
    }

    private static void mix(AnimationPointQueue queue, double under, double share, @Nullable EasingType easing) {
        AnimationPoint point = queue.poll();
        if (point == null) {
            return;
        }
        double value = Mth.lerp(share, under, EasingType.lerpWithOverride(point, easing));
        queue.add(new AnimationPoint(null, 0.0D, 0.0D, value, value));
    }
}
