package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingPlace;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
public abstract class KingCourtExplosionMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
    private void antarchy$guardTheCourt(CallbackInfoReturnable<List<BlockPos>> cir) {
        cir.getReturnValue().removeIf(pos -> KingPlace.guards(this.level, pos));
    }
}
