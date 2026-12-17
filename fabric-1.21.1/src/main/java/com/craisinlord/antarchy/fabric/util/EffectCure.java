package com.craisinlord.antarchy.fabric.util;

import com.craisinlord.antarchy.content.rules.EffectRules;
import com.craisinlord.anthology.effect.AnthologyEffects;
import java.util.function.BooleanSupplier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class EffectCure {
    private EffectCure() {
    }

    public static boolean cure(LivingEntity entity, BooleanSupplier removeAll) {
        MobEffectInstance inverted = entity.getEffect(AnthologyEffects.inverted());
        if (entity.level().isClientSide() || inverted == null || !EffectRules.keepsWhenCured(inverted)) {
            return removeAll.getAsBoolean();
        }
        entity.getActiveEffectsMap().remove(inverted.getEffect());
        try {
            return removeAll.getAsBoolean();
        } finally {
            entity.getActiveEffectsMap().put(inverted.getEffect(), inverted);
        }
    }
}
