package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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

    public InkedMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x33405F);
    }

    @Nullable
    public static MobEffect effect() {
        return BuiltInRegistries.MOB_EFFECT.get(Antarchy.id("inked"));
    }

    public static boolean on(LivingEntity entity) {
        MobEffect inked = effect();
        return inked != null && entity.hasEffect(inked);
    }

    public static void splatter(LivingEntity victim) {
        MobEffect inked = effect();
        if (inked != null) {
            victim.addEffect(new MobEffectInstance(inked, DURATION_TICKS, 0, false, false, true));
        }
    }

    public static void wash(LivingEntity entity) {
        MobEffect inked = effect();
        if (inked != null) {
            entity.removeEffect(inked);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isAutoSpinAttack()) {
            entity.removeEffect(this);
            return;
        }
        if (entity.tickCount % DRIP_TICKS == 0 && entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player != entity) {
                    level.sendParticles(player, ParticleTypes.SQUID_INK, false, entity.getX(), entity.getY(0.6D), entity.getZ(), 1,
                            entity.getBbWidth() * 0.35D, entity.getBbHeight() * 0.2D, entity.getBbWidth() * 0.35D, 0.0D);
                }
            }
        }
    }
}
