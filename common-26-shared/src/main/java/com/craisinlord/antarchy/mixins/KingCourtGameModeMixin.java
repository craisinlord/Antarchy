package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import com.craisinlord.antarchy.content.entity.king.KingPlace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class KingCourtGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void antarchy$guardTheCourt(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        // block entities here are graves and other player stuff
        if (!this.player.isCreative() && !this.level.getBlockState(pos).hasBlockEntity() && KingPlace.guards(this.level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void antarchy$plantBannerOnGround(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (KingBannerEntity.plant(player, true)) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void antarchy$plantBanner(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (KingBannerEntity.plant(player, false)) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
        }
    }
}
