package com.craisinlord.antarchy.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.BowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSkeleton.class)
public abstract class SkeletonModdedBowMixin {
    @ModifyExpressionValue(method = "reassessWeaponGoal", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    // vanilla only checks for Items.BOW so skellies with modded bows just went melee
    private boolean antarchy$anyBow(boolean original) {
        if (original) {
            return true;
        }
        AbstractSkeleton self = (AbstractSkeleton) (Object) this;
        return self.getMainHandItem().getItem() instanceof BowItem || self.getOffhandItem().getItem() instanceof BowItem;
    }
}
