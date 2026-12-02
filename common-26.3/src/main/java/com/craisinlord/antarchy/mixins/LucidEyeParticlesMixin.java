package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.item.LucidEyeItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EyeOfEnder.class)
public abstract class LucidEyeParticlesMixin {
    private static final int EYE_OF_ENDER_BREAK_EVENT = 2003;

    @WrapOperation(method = "spawnParticles", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void antarchy$lucidEyeTrail(Level level, ParticleOptions particle, double x, double y, double z,
                                         double dx, double dy, double dz, Operation<Void> original) {
        if (particle == ParticleTypes.PORTAL && this.antarchy$isLucidEye()) {
            original.call(level, AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), x, y + 0.5D, z, dx * 0.05D, dy * 0.05D, dz * 0.05D);
            return;
        }
        original.call(level, particle, x, y, z, dx, dy, dz);
    }

    @WrapOperation(method = "tick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;levelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void antarchy$lucidEyeShatter(Level level, int event, BlockPos pos, int data, Operation<Void> original) {
        if (event == EYE_OF_ENDER_BREAK_EVENT && level instanceof ServerLevel serverLevel && this.antarchy$isLucidEye()) {
            EyeOfEnder eye = (EyeOfEnder) (Object) this;
            double x = eye.getX();
            double y = eye.getY();
            double z = eye.getZ();
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(eye.getItem())), x, y, z, 8, 0.0D, 0.0D, 0.0D, 0.15D);
            serverLevel.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), x, y, z, 24, 0.35D, 0.35D, 0.35D, 0.05D);
            return;
        }
        original.call(level, event, pos, data);
    }

    private boolean antarchy$isLucidEye() {
        return ((EyeOfEnder) (Object) this).getItem().getItem() instanceof LucidEyeItem;
    }
}
