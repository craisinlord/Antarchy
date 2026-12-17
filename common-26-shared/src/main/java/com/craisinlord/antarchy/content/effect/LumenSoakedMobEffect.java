package com.craisinlord.antarchy.content.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class LumenSoakedMobEffect extends MobEffect {
    public LumenSoakedMobEffect() {
        super(MobEffectCategory.NEUTRAL, 0x00BEE3);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        return !entity.isInWaterOrRain();
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance effect) {
        ParticleOptions drip = LumenSoakedHooks.dripParticleOptions();
        return drip != null ? drip : ParticleTypes.DRIPPING_WATER;
    }
}
