package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HerculesRockFootingMixin {
    @ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
    private boolean antarchy$standOnHerculesRocks(boolean nothingAround, Entity entity) {
        return nothingAround && !HerculesRockEntity.supports(entity);
    }
}
