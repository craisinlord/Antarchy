package com.craisinlord.antarchy.fabric.mixin;

import com.craisinlord.antarchy.content.rules.DreadSleepRules;
import com.craisinlord.antarchy.fabric.AntarchyFabricAttachments;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class DreadSleepMixin {
    @ModifyReturnValue(method = "startSleepInBed", at = @At("RETURN"))
    private Either<Player.BedSleepingProblem, Unit> antarchy$refuseSleepWithDread(
            Either<Player.BedSleepingProblem, Unit> result, @Local(argsOnly = true) BlockPos pos) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (result.left().isEmpty() || !DreadSleepRules.preventsSleep(player)) {
            return result;
        }
        long nextSpawnTime = player.getAttachedOrElse(AntarchyFabricAttachments.DREAD_BED_BUG_NEXT_SPAWN, 0L);
        player.setAttached(AntarchyFabricAttachments.DREAD_BED_BUG_NEXT_SPAWN,
                DreadSleepRules.refuseSleep(player.level(), player, pos, nextSpawnTime));
        return Either.left(Player.BedSleepingProblem.OTHER_PROBLEM);
    }
}
