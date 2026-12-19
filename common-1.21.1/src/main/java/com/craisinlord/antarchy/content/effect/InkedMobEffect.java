package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class InkedMobEffect extends MobEffect {
    public static final int DURATION_TICKS = 20 * 7;
    private static final int DRIP_TICKS = 3;
    private static final ResourceKey<MobEffect> KEY = ResourceKey.create(Registries.MOB_EFFECT, Antarchy.id("inked"));

    public InkedMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x33405F);
    }

    @Nullable
    public static Holder<MobEffect> holder() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(KEY).orElse(null);
    }

    public static void splatter(LivingEntity victim) {
        Holder<MobEffect> inked = holder();
        if (inked != null) {
            victim.addEffect(new MobEffectInstance(inked, DURATION_TICKS, 0, false, false, true));
        }
    }

    public static void wash(LivingEntity entity) {
        Holder<MobEffect> inked = holder();
        if (inked != null) {
            entity.removeEffect(inked);
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isAutoSpinAttack()) {
            return false;
        }
        if (entity.tickCount % DRIP_TICKS == 0 && entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player != entity) {
                    level.sendParticles(player, ParticleTypes.SQUID_INK, false, entity.getX(), entity.getY(0.6D), entity.getZ(), 1,
                            entity.getBbWidth() * 0.35D, entity.getBbHeight() * 0.2D, entity.getBbWidth() * 0.35D, 0.0D);
                }
            }
        }
        return true;
    }
}
