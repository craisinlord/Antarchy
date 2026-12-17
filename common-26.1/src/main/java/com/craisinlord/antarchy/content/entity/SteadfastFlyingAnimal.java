package com.craisinlord.antarchy.content.entity;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public abstract class SteadfastFlyingAnimal extends TamableAnimal implements FlyingAnimal {
    protected SteadfastFlyingAnimal(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    protected void creditTaming(ServerPlayer player) {
        CriteriaTriggers.TAME_ANIMAL.trigger(player, this);
    }

    protected boolean takesKnockback() {
        return true;
    }

    protected boolean landsHard() {
        return true;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (this.takesKnockback()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (this.landsHard()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }
}
