package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.util.PlayerDeparture;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class ServerStopDepartureMixin {
    @Shadow
    public abstract PlayerList getPlayerList();

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void antarchy$settleBeforeSave(CallbackInfo callback) {
        PlayerList players = this.getPlayerList();
        if (players != null) {
            List.copyOf(players.getPlayers()).forEach(PlayerDeparture::beforeSave);
        }
    }
}
