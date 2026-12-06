package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.block.BroodWombBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShearsDispenseItemBehavior.class)
public abstract class ShearsDispenseBroodWombMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void antarchy$shearBroodWomb(BlockSource source, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        ServerLevel level = source.level();
        BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        if (BroodWombBlock.dispenserShear(level, target)) {
            ((ShearsDispenseItemBehavior) (Object) this).setSuccess(true);
            stack.hurtAndBreak(1, level, null, item -> {
            });
            cir.setReturnValue(stack);
        }
    }
}
