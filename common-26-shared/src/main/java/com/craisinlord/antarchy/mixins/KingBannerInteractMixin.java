package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class KingBannerInteractMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void antarchy$plantBannerAtSomeone(Entity entity, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof ServerPlayer player && !(entity instanceof KingBannerEntity) && KingBannerEntity.plant(player, false)) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
        }
    }
}
