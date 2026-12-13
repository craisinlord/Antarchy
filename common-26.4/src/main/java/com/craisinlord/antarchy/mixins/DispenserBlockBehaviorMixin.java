package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.dispenser.AntarchyDispenserBehaviors;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenserBlock.class)
abstract class DispenserBlockBehaviorMixin {
    @Inject(method = "getDispenseMethods", at = @At("RETURN"), cancellable = true)
    private void antarchy$includeBehaviors(ServerLevel level, ItemStack stack,
                                           CallbackInfoReturnable<List<DispenseBehavior>> result) {
        List<DispenseBehavior> original = result.getReturnValue();
        List<DispenseBehavior> behaviors = AntarchyDispenserBehaviors.withAntarchyBehavior(stack, original);
        if (behaviors != original) {
            result.setReturnValue(behaviors);
        }
    }
}
