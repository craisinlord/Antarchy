package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;
import net.minecraft.world.level.material.PushReaction;

public final class EntityMotionSync {
    public static final PushReaction UNPUSHED = PushReaction.IGNORE_ENTITY;

    private EntityMotionSync() {
    }

    public static void mark(Entity entity) {
        entity.syncVelocity = true;
    }

    public static void knockback(LivingEntity entity, double strength, double x, double z, DamageSource source, float damage) {
        entity.knockback(strength, x, z, source, damage);
    }

    public static int invulnerableTime(LivingEntity entity) {
        return entity.damageCooldownTime;
    }

    public static void invulnerableTime(LivingEntity entity, int ticks) {
        entity.damageCooldownTime = ticks;
    }

    public static void makeInvulnerable(Entity entity) {
        entity.setPermanentlyInvulnerable(true);
    }

    public static void drop(Player player, ItemStack stack) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    public static boolean isSwinging(LivingEntity entity) {
        return entity.isSwinging();
    }
}
