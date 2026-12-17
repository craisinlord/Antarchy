package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.ReverieInversionSync;
import com.craisinlord.anthology.gravity.MountedGravityHelper;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class EffectRules {
    private static final Identifier SHRINKING = Antarchy.id("shrinking");
    private static final Identifier GROWTH = Antarchy.id("growth");
    private static LivingEntity curing;

    private EffectRules() {
    }

    public static boolean blocks(LivingEntity entity, MobEffectInstance instance) {
        if (instance.is(AntarchyObjects.DREAD.get()) && !(entity instanceof Player)) {
            return true;
        }
        if (isInverted(instance) && entity.is(AntarchyTags.Entities.INVERTED_IMMUNE)) {
            return true;
        }
        if ((instance.getEffect().is(SHRINKING) || instance.getEffect().is(GROWTH))
                && entity.is(AntarchyTags.Entities.SIZE_CHANGING_IMMUNE) && !TamedBossRules.isPet(entity)) {
            return true;
        }
        return instance.is(AntarchyObjects.PARALYZED_EFFECT.get()) && entity.is(AntarchyTags.Entities.PARALYSIS_IMMUNE);
    }

    public static boolean keepsWhenCured(MobEffectInstance instance) {
        return !instance.isVisible() && isInverted(instance);
    }

    public static boolean cure(LivingEntity entity, BooleanSupplier removal) {
        if (entity.level().isClientSide()) {
            return removal.getAsBoolean();
        }
        LivingEntity previous = curing;
        curing = entity;
        try {
            return removal.getAsBoolean();
        } finally {
            curing = previous;
        }
    }

    public static boolean survivesCure(LivingEntity entity, MobEffectInstance instance) {
        return curing == entity && instance != null && keepsWhenCured(instance);
    }

    public static void onInvertedStarting(LivingEntity entity, MobEffectInstance instance) {
        if (entity instanceof Player player && isInverted(instance)
                && !player.hasEffect(AntarchyObjects.INVERTED_EFFECT.get())) {
            ReverieInversionSync.notifyNearby(player);
        }
    }

    public static void onInvertedEnded(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        MountedGravityHelper.syncConnectedStackIgnoring(entity, entity);
        if (entity instanceof Player player) {
            ReverieInversionSync.notifyNearby(player);
        }
    }

    public static boolean isInverted(MobEffectInstance instance) {
        return instance.is(AntarchyObjects.INVERTED_EFFECT.get());
    }
}
