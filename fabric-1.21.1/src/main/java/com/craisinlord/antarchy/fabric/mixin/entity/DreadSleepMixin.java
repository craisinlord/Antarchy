package com.craisinlord.antarchy.fabric.mixin.entity;

import com.craisinlord.antarchy.content.rules.DreadSleepRules;
import com.craisinlord.antarchy.fabric.AntarchyFabricAttachments;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class DreadSleepMixin {
    @Inject(method = "startSleepInBed", cancellable = true, at = {
            @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"),
            @At("RETURN")
    })
    private void antarchy$tooScaredToSleep(BlockPos bedPos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        Either<Player.BedSleepingProblem, Unit> result = cir.getReturnValue();
        if (!DreadSleepRules.preventsSleep(self) || (result != null && result.right().isPresent())) {
            return;
        }
        DreadSleepRules.onSleepRefused(self.serverLevel(), self, bedPos,
                self.getAttachedOrElse(AntarchyFabricAttachments.NEXT_BED_BUG, 0L),
                time -> self.setAttached(AntarchyFabricAttachments.NEXT_BED_BUG, time));
        cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
    }
}
