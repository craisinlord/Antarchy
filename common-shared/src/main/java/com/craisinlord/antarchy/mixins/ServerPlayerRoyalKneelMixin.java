package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.effect.RoyalKneelManager;
import com.craisinlord.antarchy.content.item.RoyalAssailantArmorItem;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRoyalKneelMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void antarchy$tickRoyalKneel(CallbackInfo ci) {
        RoyalKneelManager.tick((ServerPlayer) (Object) this);
        RoyalAssailantArmorItem.endInversionWithoutChestplate((ServerPlayer) (Object) this);
    }
}
