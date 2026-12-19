package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingPlace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class KingCourtBucketMixin {
    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;)Z",
            at = @At("HEAD"), cancellable = true)
    private void antarchy$guardTheCourt(@Nullable LivingEntity user, Level level, BlockPos pos, @Nullable BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
        if (antarchy$guarded(user, level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void antarchy$guardTheCourtFromStack(@Nullable LivingEntity user, Level level, BlockPos pos, @Nullable BlockHitResult hit, @Nullable ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (antarchy$guarded(user, level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean antarchy$guarded(@Nullable LivingEntity user, Level level, BlockPos pos) {
        return !(user instanceof Player player && player.isCreative()) && KingPlace.guards(level, pos);
    }
}
