package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import org.jetbrains.annotations.Nullable;

public final class KrakenVolleyController extends AnimationController<KrakenEntity> {
    private final KrakenVolley volley;

    KrakenVolleyController(KrakenVolley volley) {
        super(volley.clip, 0, state -> PlayState.STOP);
        this.volley = volley;
    }

    @Override
    @Nullable
    public ControllerState extractControllerState(KrakenEntity animatable, GeoRenderState renderState, AnimatableManager<KrakenEntity> manager,
                                                  MolangQueries.Actor<KrakenEntity> actor, GeoModel<KrakenEntity> geoModel) {
        double time = animatable.volleyTime(this.volley, BossClock.renderTime(renderState.getPartialTick()));
        boolean playing = time >= 0.0D && time < KrakenVolley.SECONDS;
        ControllerState pose = playing ? KrakenAnimationController.held(this.volley.clip, time * KrakenVolley.CLIP_SPEED, animatable, renderState, actor, geoModel) : null;
        Tickets tickets = Tickets.of(this.volley);
        if (pose != null) {
            renderState.addGeckolibData(tickets.pose, pose);
        }
        renderState.addGeckolibData(tickets.share, pose == null ? 0.0F : (float) KrakenVolley.share(time));
        return null;
    }

    public enum Tickets {
        ARMS(KrakenVolley.ARMS),
        TENTACLES(KrakenVolley.TENTACLES);

        public final DataTicket<ControllerState> pose;
        public final DataTicket<Float> share;

        Tickets(KrakenVolley volley) {
            this.pose = DataTicket.create("antarchy_kraken_" + volley.clip, ControllerState.class);
            this.share = DataTicket.create("antarchy_kraken_" + volley.clip + "_share", Float.class);
        }

        private static Tickets of(KrakenVolley volley) {
            return volley == KrakenVolley.ARMS ? ARMS : TENTACLES;
        }
    }
}
