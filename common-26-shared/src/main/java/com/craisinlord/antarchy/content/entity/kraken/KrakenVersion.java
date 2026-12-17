package com.craisinlord.antarchy.content.entity.kraken;

import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.loading.math.value.Variable;
import com.geckolib.renderer.base.GeoRenderState;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;

final class KrakenVersion {
    static final ParticleOptions RISING_BUBBLE = ParticleTypes.BUBBLE_COLUMN_UP;

    private KrakenVersion() {
    }

    static ControllerState held(AnimationPoint point, GeoRenderState state, Reference2DoubleMap<Variable> values) {
        return new ControllerState(point, null, -1.0D, 0, false, null, state, values);
    }
}
