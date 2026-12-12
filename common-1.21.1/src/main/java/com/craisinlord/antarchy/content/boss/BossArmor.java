package com.craisinlord.antarchy.content.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class BossArmor {
    private static final double SOFTENING = 0.5D;
    private static final float MOST_RAISED = 40.0F;
    private static final int SEARCH_STEPS = 24;

    private BossArmor() {
    }

    public static float soften(ServerLevel level, LivingEntity victim, DamageSource source, float damage) {
        if (damage <= 0.0F) {
            return damage;
        }
        float kept = absorbed(level, victim, source, damage);
        float wanted = (float) (damage * Math.pow(Math.max(kept, 0.001F) / damage, SOFTENING));
        if (kept >= wanted) {
            return damage;
        }
        float low = damage;
        float high = damage * MOST_RAISED;
        for (int i = 0; i < SEARCH_STEPS; i++) {
            float middle = (low + high) * 0.5F;
            if (absorbed(level, victim, source, middle) < wanted) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    private static float absorbed(ServerLevel level, LivingEntity victim, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            damage = CombatRules.getDamageAfterAbsorb(victim, damage, source, victim.getArmorValue(), (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }
        if (!source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            damage = CombatRules.getDamageAfterMagicAbsorb(damage, EnchantmentHelper.getDamageProtection(level, victim, source));
        }
        return damage;
    }
}
