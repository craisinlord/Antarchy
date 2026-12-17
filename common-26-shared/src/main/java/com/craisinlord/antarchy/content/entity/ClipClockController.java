package com.craisinlord.antarchy.content.entity;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;

public final class ClipClockController<T extends GeoAnimatable> extends AnimationController<T> {
    public static final double NOT_PLAYING = -1.0D;

    private static final double TICKS = 20.0D;

    public ClipClockController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(name, transitionTicks, handler);
    }

    public double clipTick() {
        if (this.getPlayState() == PlayState.STOP || !this.isAnimatingBones() || this.isTransitioning() || this.hasAnimationFinished()) {
            return NOT_PLAYING;
        }
        return this.getCurrentAnimationTime() * TICKS;
    }
}
