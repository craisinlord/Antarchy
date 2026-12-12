package com.craisinlord.antarchy.neoforge.mixins.anthology;

import com.craisinlord.antarchy.content.boss.PassableParts;
import com.craisinlord.anthology.neoforge.multipart.MultipartPartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultipartPartEntity.class, remap = false)
public abstract class MultipartPartPassableMixin {
    @Inject(method = "canBeCollidedWith", at = @At("HEAD"), cancellable = true, require = 0)
    private void antarchy$letPlayersThrough(CallbackInfoReturnable<Boolean> cir) {
        if (PassableParts.passable(((MultipartPartEntity) (Object) this).getParent())) {
            cir.setReturnValue(false);
        }
    }
}
