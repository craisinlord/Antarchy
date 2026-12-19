package com.craisinlord.antarchy.content.entity;

import java.util.function.DoubleUnaryOperator;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimationController;

public final class ClipClockController<T extends GeoAnimatable> extends AnimationController<T> {
    public static final double NOT_PLAYING = -1.0D;

    private double clipTick = NOT_PLAYING;
    private DoubleUnaryOperator retime = DoubleUnaryOperator.identity();

    public ClipClockController(T animatable, String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(animatable, name, transitionTicks, handler);
    }

    public double clipTick() {
        return this.clipTick;
    }

    public void retime(DoubleUnaryOperator retime) {
        this.retime = retime;
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.getAnimationState() != State.RUNNING) {
            this.clipTick = NOT_PLAYING;
            return played;
        }
        this.clipTick = this.retime.applyAsDouble(played);
        return this.clipTick;
    }
}
