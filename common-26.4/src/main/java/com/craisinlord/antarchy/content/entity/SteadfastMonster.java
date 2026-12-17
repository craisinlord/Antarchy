package com.craisinlord.antarchy.content.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public abstract class SteadfastMonster extends Monster implements AntarchyEffectGuard {
    protected SteadfastMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    protected boolean takesKnockback() {
        return true;
    }

    protected boolean landsHard() {
        return true;
    }

    protected boolean shrugsOff(MobEffectInstance effect) {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z, DamageSource source, float damage, boolean comesFromEffect) {
        if (this.takesKnockback()) {
            super.knockback(strength, x, z, source, damage, comesFromEffect);
        }
    }

    @Override
    public Boolean antarchy$effectDecision(MobEffectInstance effect) {
        return this.shrugsOff(effect) ? Boolean.FALSE : null;
    }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {
        if (this.landsHard()) {
            super.checkFallDamage(onGround, state, pos);
        }
    }
}
