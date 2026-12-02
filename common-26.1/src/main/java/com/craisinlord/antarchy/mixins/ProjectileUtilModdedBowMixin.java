package com.craisinlord.antarchy.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilModdedBowMixin {
    @ModifyReturnValue(method = "getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/Item;)Lnet/minecraft/world/InteractionHand;",
            require = 0, at = @At("RETURN"))
    private static InteractionHand antarchy$skeletonModdedBow(InteractionHand original, LivingEntity entity, Item item) {
        if (original != InteractionHand.MAIN_HAND && item == Items.BOW && entity instanceof AbstractSkeleton
                && !entity.getOffhandItem().is(Items.BOW) && entity.getMainHandItem().getItem() instanceof BowItem) {
            return InteractionHand.MAIN_HAND;
        }
        return original;
    }
}
