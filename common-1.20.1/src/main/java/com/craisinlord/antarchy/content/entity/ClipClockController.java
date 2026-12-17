package com.craisinlord.antarchy.content.entity;

import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimationController;

public final class ClipClockController<T extends GeoAnimatable> extends AnimationController<T> {
    public static final double NOT_PLAYING = -1.0D;

    private double clipTick = NOT_PLAYING;

    public ClipClockController(T animatable, String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(animatable, name, transitionTicks, handler);
    }

    public double clipTick() {
        return this.clipTick;
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        this.clipTick = this.getAnimationState() == State.RUNNING ? played : NOT_PLAYING;
        return played;
    }
}
