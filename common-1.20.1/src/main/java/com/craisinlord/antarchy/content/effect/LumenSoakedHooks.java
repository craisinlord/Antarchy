package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerEntity;
import com.craisinlord.antarchy.mixins.LivingEntityEffectParticlesAccessor;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionUtils;
import org.jetbrains.annotations.Nullable;

public final class LumenSoakedHooks {
    public static final int DURATION_TICKS = 20 * 30;
    private static final ResourceKey<MobEffect> LUMEN_SOAKED_KEY = ResourceKey.create(Registries.MOB_EFFECT, Antarchy.id("lumen_soaked"));

    private LumenSoakedHooks() {
    }

    @Nullable
    public static Holder<MobEffect> holder() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(LUMEN_SOAKED_KEY).orElse(null);
    }

    public static void soak(LivingEntity entity) {
        if (entity.level().isClientSide || entity instanceof GlimmerEntity || !entity.isAlive()) {
            return;
        }
        Holder<MobEffect> soaked = holder();
        if (soaked == null) {
            return;
        }
        MobEffect effect = soaked.value();
        MobEffectInstance current = entity.getEffect(effect);
        if (current != null && current.getDuration() > DURATION_TICKS - 20) {
            return;
        }
        entity.addEffect(new MobEffectInstance(effect, DURATION_TICKS, 0, false, true, false));
    }

    public static boolean isSoaked(LivingEntity entity) {
        Holder<MobEffect> soaked = holder();
        if (soaked == null) {
            return false;
        }
        if (entity.hasEffect(soaked.value())) {
            return true;
        }
        int shown = entity.getEntityData().get(LivingEntityEffectParticlesAccessor.antarchy$getEffectColorData());
        return shown != 0 && shown == PotionUtils.getColor(List.of(new MobEffectInstance(soaked.value())));
    }
}
