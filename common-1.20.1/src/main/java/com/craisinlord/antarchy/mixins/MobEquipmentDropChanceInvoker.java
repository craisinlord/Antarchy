package com.craisinlord.antarchy.mixins;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface MobEquipmentDropChanceInvoker {
    @Invoker("getEquipmentDropChance")
    float antarchy$getEquipmentDropChance(EquipmentSlot slot);
}
