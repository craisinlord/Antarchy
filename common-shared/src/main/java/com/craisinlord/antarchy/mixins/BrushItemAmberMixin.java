package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.brushing.AmberBrushing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrushItem.class)
public abstract class BrushItemAmberMixin {
    @Inject(method = "onUseTick", at = @At("HEAD"), cancellable = true)
    private void antarchy$brushAmber(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration, CallbackInfo ci) {
        if (AmberBrushing.handle(level, entity, stack, remainingUseDuration, 10, 10)) {
            ci.cancel();
        }
    }
}
