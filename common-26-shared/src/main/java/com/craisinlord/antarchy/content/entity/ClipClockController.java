package com.craisinlord.antarchy.content.entity;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import it.unimi.dsi.fastutil.floats.Float2DoubleFunction;
import org.jetbrains.annotations.Nullable;

public final class ClipClockController<T extends GeoAnimatable> extends AnimationController<T> {
    public static final double NOT_PLAYING = -1.0D;

    private static final double TICKS = 20.0D;

    @Nullable
    private Float2DoubleFunction retime;

    public ClipClockController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(name, transitionTicks, handler);
    }

    public void retime(Float2DoubleFunction clipTickAtPartialTick) {
        this.retime = clipTickAtPartialTick;
    }

    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager, GeoModel<T> model) {
        if (!super.checkControllerState(animatable, renderState, manager, model)) {
            return false;
        }
        double clipTick = this.retime == null || this.animationPoint == null || this.isTransitioning() ? NOT_PLAYING : this.retime.get(renderState.getPartialTick());
        if (clipTick >= 0.0D) {
            this.animationPoint = AnimationPoint.createFor(this.animationPoint.animation(), null, LoopType.LOOP, clipTick / TICKS);
        }
        return true;
    }

    public double clipTick() {
        if (this.getPlayState() == PlayState.STOP || !this.isAnimatingBones() || this.isTransitioning() || this.hasAnimationFinished()) {
            return NOT_PLAYING;
        }
        return this.getCurrentAnimationTime() * TICKS;
    }
}
