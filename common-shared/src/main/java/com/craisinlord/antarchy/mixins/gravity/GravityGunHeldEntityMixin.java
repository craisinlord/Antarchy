package com.craisinlord.antarchy.mixins.gravity;

import com.craisinlord.antarchy.content.item.GravityGunHolds;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class GravityGunHeldEntityMixin {
    @Inject(method = "load", at = @At("TAIL"))
    private void antarchy$giveGravityBack(CallbackInfo ci) {
        GravityGunHolds.restore((Entity) (Object) this);
    }
}
