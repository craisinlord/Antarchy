package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.util.PlayerDeparture;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerDepartureMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void antarchy$settleBeforeSave(ServerPlayer player, CallbackInfo callback) {
        PlayerDeparture.beforeSave(player);
    }
}
