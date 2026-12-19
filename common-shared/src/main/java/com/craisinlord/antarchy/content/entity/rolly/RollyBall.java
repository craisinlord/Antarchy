package com.craisinlord.antarchy.content.entity.rolly;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface RollyBall {
    RollyState rollState();

    void setRollState(RollyState state);

    RollyRoll roll();

    void setShellArmor(boolean curled);

    boolean strike(LivingEntity target, DamageSource source, float amount);

    void slow(LivingEntity target, int ticks);

    boolean isScrap(ItemStack stack);

    void crunch(ItemStack eaten);

    boolean canGrow(BlockPos pos);

    void grow(BlockPos pos);
}
