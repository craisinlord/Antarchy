package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.swarm.AntWaveRide;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class AntWaveFootingMixin {
    @ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
    private boolean antarchy$standOnAntWave(boolean nothingAround, Entity entity) {
        return nothingAround && !(entity instanceof Player player && AntWaveRide.under(player) != null);
    }
}
