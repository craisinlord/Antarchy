package com.craisinlord.antarchy.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RangedBowAttackGoal.class)
public abstract class RangedBowAttackGoalModdedBowMixin {
    @WrapOperation(method = "isHoldingBow", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;isHolding(Lnet/minecraft/world/item/Item;)Z"))
    private boolean antarchy$anyBow(Monster mob, Item item, Operation<Boolean> original) {
        return original.call(mob, item) || (item == Items.BOW && mob.getMainHandItem().getItem() instanceof BowItem);
    }
}
