package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.PushReaction;

public final class EntityMotionSync {
    public static final PushReaction UNPUSHED = PushReaction.IGNORE;

    private EntityMotionSync() {
    }

    public static void mark(Entity entity) {
        entity.hurtMarked = true;
    }

    public static void knockback(LivingEntity entity, double strength, double x, double z, DamageSource source, float damage) {
        entity.knockback(strength, x, z);
    }

    public static int invulnerableTime(LivingEntity entity) {
        return entity.invulnerableTime;
    }

    public static void invulnerableTime(LivingEntity entity, int ticks) {
        entity.invulnerableTime = ticks;
    }

    public static void makeInvulnerable(Entity entity) {
        entity.setInvulnerable(true);
    }

    public static void drop(Player player, ItemStack stack) {
        player.drop(stack, false);
    }

    public static boolean isSwinging(LivingEntity entity) {
        return entity.swinging;
    }
}
