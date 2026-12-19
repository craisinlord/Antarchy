package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.loading.math.value.Variable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class KrakenAnimationController extends AnimationController<KrakenEntity> {
    public static final DataTicket<Float> SHARE = DataTicket.create("antarchy_kraken_action_share", Float.class);
    public static final DataTicket<ControllerState> LEFT = DataTicket.create("antarchy_kraken_action_left", ControllerState.class);
    public static final DataTicket<Float> HANDOVER = DataTicket.create("antarchy_kraken_action_handover", Float.class);
    static final int FADE_TICKS = 7;
    private static final KrakenAction.Cut IDLE = KrakenAction.Cut.play(0.0D, "idle");
    private static final double IDLE_SECONDS = 4.0D;
    private static final double FADE_SECONDS = FADE_TICKS / KrakenFight.TICKS;
    private static final double HANDOVER_SECONDS = 0.15D;
    private static final double LONGEST_STEP = 0.25D;
    private static final double LAST_FRAME_MARGIN = 0.01D / KrakenFight.TICKS;

    private final KrakenEntity kraken;
    @Nullable
    private KrakenAction.Cut shown;
    private long shownStart;
    private double shownTime;
    private double weight;
    private double lastSeconds = Double.NaN;
    @Nullable
    private KrakenAction.Cut left;
    private double leftTime;
    private double handover = 1.0D;

    public KrakenAnimationController(KrakenEntity kraken) {
        super("action", 0, state -> PlayState.STOP);
        this.kraken = kraken;
    }

    public static AnimationController<KrakenEntity> idle() {
        return new Idle();
    }

    @Override
    @Nullable
    public ControllerState extractControllerState(KrakenEntity animatable, GeoRenderState renderState, AnimatableManager<KrakenEntity> manager,
                                                  MolangQueries.Actor<KrakenEntity> actor, GeoModel<KrakenEntity> geoModel) {
        double ticks = BossClock.renderTime(renderState.getPartialTick());
        double seconds = ticks / KrakenFight.TICKS;
        double step = Double.isNaN(this.lastSeconds) ? 0.0D : Math.clamp(seconds - this.lastSeconds, 0.0D, LONGEST_STEP);
        this.lastSeconds = seconds;
        KrakenAction.Cut next = this.takingOver(ticks);
        if (next != null) {
            this.left = this.shown;
            this.leftTime = this.shownTime;
            this.shown = next;
            this.handover = 0.0D;
        }
        this.follow(ticks, step);
        ControllerState before = this.handover < 1.0D ? held(this.left, this.leftTime, animatable, renderState, actor, geoModel) : null;
        if (before != null) {
            renderState.addGeckolibData(LEFT, before);
        }
        renderState.addGeckolibData(HANDOVER, before == null ? 1.0F : smooth(this.handover));
        renderState.addGeckolibData(SHARE, smooth(this.weight));
        return held(this.shown, this.shownTime, animatable, renderState, actor, geoModel);
    }

    @Nullable
    private static ControllerState held(@Nullable KrakenAction.Cut cut, double time, KrakenEntity animatable, GeoRenderState renderState,
                                        MolangQueries.Actor<KrakenEntity> actor, GeoModel<KrakenEntity> geoModel) {
        return cut == null || cut.clip() == null ? null : held(cut.clip(), time, animatable, renderState, actor, geoModel);
    }

    @Nullable
    static ControllerState held(String name, double time, KrakenEntity animatable, GeoRenderState renderState,
                                MolangQueries.Actor<KrakenEntity> actor, GeoModel<KrakenEntity> geoModel) {
        Animation clip = geoModel.getBakedAnimation(animatable, name);
        if (clip == null) {
            return null;
        }
        double at = Math.clamp(time, 0.0D, Math.max(0.0D, clip.length() - LAST_FRAME_MARGIN));
        Reference2DoubleMap<Variable> values = new Reference2DoubleOpenHashMap<>();
        MolangQueries.buildActorVariables(actor, clip.usedVariables(), values);
        return KrakenVersion.held(AnimationPoint.createFor(clip, null, LoopType.HOLD_ON_LAST_FRAME, at), renderState, values);
    }

    private static final class Idle extends AnimationController<KrakenEntity> {
        private Idle() {
            super("idle", 0, state -> PlayState.STOP);
        }

        @Override
        @Nullable
        public ControllerState extractControllerState(KrakenEntity animatable, GeoRenderState renderState, AnimatableManager<KrakenEntity> manager,
                                                      MolangQueries.Actor<KrakenEntity> actor, GeoModel<KrakenEntity> geoModel) {
            double seconds = BossClock.renderTime(renderState.getPartialTick()) / KrakenFight.TICKS;
            return held(IDLE, Mth.positiveModulo(seconds, IDLE_SECONDS), animatable, renderState, actor, geoModel);
        }
    }

    private static float smooth(double f) {
        return (float) (f * f * (3.0D - 2.0D * f));
    }

    @Nullable
    private KrakenAction.Cut takingOver(double ticks) {
        KrakenAction action = this.kraken.action();
        if (this.shown == null || action == KrakenAction.NONE || this.kraken.actionStart() != this.shownStart) {
            return null;
        }
        KrakenAction.Cut cut = action.cutAt(this.kraken.actionTime(ticks));
        return cut != null && cut != this.shown && cut.takesOver() ? cut : null;
    }

    private void follow(double ticks, double step) {
        KrakenAction action = this.kraken.action();
        double time = this.kraken.actionTime(ticks);
        long start = this.kraken.actionStart();
        KrakenAction.Cut cut = action == KrakenAction.NONE ? null : action.cutAt(time);
        boolean live = this.shown != null && cut == this.shown && start == this.shownStart;
        if (live) {
            this.shownTime = cut.clipTime(time);
        }
        boolean wanted = cut != null && cut.clip() != null && time < action.fadeFrom(cut, FADE_SECONDS);
        if (this.shown == null && wanted) {
            this.shown = cut;
            this.shownStart = start;
            this.shownTime = cut.clipTime(time);
            this.weight = 0.0D;
            live = true;
        }
        double target = live && wanted ? 1.0D : 0.0D;
        double rate = step / FADE_SECONDS;
        this.handover = Math.min(1.0D, this.handover + step / HANDOVER_SECONDS);
        this.weight = target > this.weight ? Math.min(target, this.weight + rate) : Math.max(target, this.weight - rate);
        if (this.weight <= 0.0D && target <= 0.0D) {
            this.shown = null;
        }
    }
}
