package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingPlace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class KingCourtPlaceMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void antarchy$guardTheCourt(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getPlayer() instanceof ServerPlayer player && !player.isCreative() && KingPlace.guards(context.getLevel(), context.getClickedPos())) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
