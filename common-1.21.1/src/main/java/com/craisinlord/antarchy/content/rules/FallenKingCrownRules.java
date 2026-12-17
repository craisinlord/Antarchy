package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class FallenKingCrownRules {
    private static final int HERO_TICKS = 6000;

    private FallenKingCrownRules() {
    }

    public static void onKill(LivingEntity victim, DamageSource source) {
        if (victim instanceof Enemy
                && source.getEntity() instanceof Player player
                && !player.level().isClientSide()
                && player.getItemBySlot(EquipmentSlot.HEAD).is(AntarchyObjects.FALLEN_KING_CROWN.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, HERO_TICKS, 0, false, true, true));
        }
    }
}
