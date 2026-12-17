package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.ReverieInversionSync;
import com.craisinlord.anthology.effect.AnthologyEffects;
import com.craisinlord.anthology.gravity.MountedGravityHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class EffectRules {
    private static final ResourceKey<MobEffect> SHRINKING = ResourceKey.create(Registries.MOB_EFFECT, Antarchy.id("shrinking"));
    private static final ResourceKey<MobEffect> GROWTH = ResourceKey.create(Registries.MOB_EFFECT, Antarchy.id("growth"));

    private EffectRules() {
    }

    public static boolean blocks(LivingEntity entity, MobEffectInstance effect) {
        EntityType<?> type = entity.getType();
        if (effect.is(AntarchyObjects.DREAD.get())) {
            return !(entity instanceof Player);
        }
        if (effect.is(AnthologyEffects.inverted())) {
            return type.is(AntarchyTags.Entities.INVERTED_IMMUNE);
        }
        if (effect.getEffect().is(SHRINKING) || effect.getEffect().is(GROWTH)) {
            return type.is(AntarchyTags.Entities.SIZE_CHANGING_IMMUNE) && !TamedBossRules.isPet(entity);
        }
        return effect.is(AntarchyObjects.PARALYZED_EFFECT.get()) && type.is(AntarchyTags.Entities.PARALYSIS_IMMUNE);
    }

    public static boolean keepsWhenCured(MobEffectInstance effect) {
        return !effect.isVisible() && effect.is(AnthologyEffects.inverted());
    }

    public static void onInvertedStarting(LivingEntity entity, MobEffectInstance effect) {
        if (entity instanceof Player player && effect.is(AnthologyEffects.inverted()) && !player.hasEffect(AnthologyEffects.inverted())) {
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
}
