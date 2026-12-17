package com.craisinlord.antarchy.mixins;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityEffectParticlesAccessor {
    @Accessor("DATA_EFFECT_COLOR_ID")
    static EntityDataAccessor<Integer> antarchy$getEffectColorData() {
        throw new AssertionError();
    }
}
