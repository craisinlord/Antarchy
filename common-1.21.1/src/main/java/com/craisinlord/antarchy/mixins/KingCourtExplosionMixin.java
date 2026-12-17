package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.king.KingPlace;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class KingCourtExplosionMixin {
    @Shadow
    @Final
    private Level level;
    @Shadow
    @Final
    private ObjectArrayList<BlockPos> toBlow;

    @Inject(method = "explode", at = @At("TAIL"))
    private void antarchy$guardTheCourt(CallbackInfo ci) {
        this.toBlow.removeIf(pos -> KingPlace.guards(this.level, pos));
    }
}
