package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import java.util.Map;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

final class KrakenVolleyController extends AnimationController<KrakenEntity> {
    private static final double LAST_FRAME_MARGIN = 0.01D;

    private final KrakenVolley volley;
    private long shown = Long.MIN_VALUE;
    private double time = -1.0D;

    KrakenVolleyController(KrakenEntity kraken, KrakenVolley volley) {
        super(kraken, volley.clip, 0, KrakenVolleyController::choose);
        this.volley = volley;
    }

    private static PlayState choose(AnimationState<KrakenEntity> state) {
        KrakenVolleyController controller = (KrakenVolleyController) state.<KrakenEntity>getController();
        return controller.playing() ? state.setAndContinue(RawAnimation.begin().thenPlayAndHold(controller.volley.clip)) : PlayState.STOP;
    }

    private boolean playing() {
        return this.time >= 0.0D && this.time < KrakenVolley.SECONDS;
    }

    @Override
    public void process(GeoModel<KrakenEntity> model, AnimationState<KrakenEntity> state, Map<String, GeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        this.time = this.animatable.volleyTime(this.volley, BossClock.renderTime(state.getPartialTick()));
        long start = this.animatable.volleyStart(this.volley);
        if (this.playing() && start != this.shown) {
            this.shown = start;
            this.forceAnimationReset();
            super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        }
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        if (this.playing() && this.getAnimationState() != State.STOPPED) {
            KrakenAnimationController.blendOver(this.getBoneAnimationQueues().values(), KrakenVolley.share(this.time), this.overrideEasingTypeFunction.apply(this.animatable));
        }
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (!this.playing() || this.getAnimationState() != State.RUNNING || this.currentAnimation == null) {
            return played;
        }
        return Mth.clamp(this.time * KrakenVolley.CLIP_SPEED * KrakenFight.TICKS, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
