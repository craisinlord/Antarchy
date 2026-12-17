package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.block.VilliBlock;
import com.craisinlord.antarchy.content.block.VilliSlope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class VilliConveyorEntityMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void antarchy$transportItems(CallbackInfo ci) {
        if ((Object) this instanceof ItemEntity item) { VilliBlock.transportItem(item); }
    }

    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void antarchy$stepOnVilliRamps(CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ItemEntity item) {
            var contact = VilliBlock.contact(item);
            if (contact != null && contact.state().getValue(VilliBlock.SLOPE) != VilliSlope.FLAT) {
                cir.setReturnValue(Math.max(cir.getReturnValue(), 0.25F));
            }
        }
    }
}
