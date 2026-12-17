package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.content.fluid.AntarchyFluidChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

public final class AntiwaterRules {
    private AntiwaterRules() {
    }

    public static boolean intersects(Entity entity) {
        AABB box = entity.getBoundingBox().inflate(0.05D);
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (AntarchyFluidChecks.isAntiwater(entity.level().getFluidState(pos))) {
                return true;
            }
        }
        return false;
    }

    public static boolean cancelsFall(LivingEntity entity) {
        return intersects(entity);
    }

    public static boolean cancelsFallDamage(LivingEntity entity, DamageSource source) {
        return source.is(DamageTypes.FALL) && intersects(entity);
    }

    public static boolean areEyesIn(Entity entity) {
        double eyeY = entity.getEyeY();
        BlockPos pos = BlockPos.containing(entity.getX(), eyeY, entity.getZ());
        FluidState fluid = entity.level().getFluidState(pos);
        return AntarchyFluidChecks.isAntiwater(fluid) && eyeY <= pos.getY() + fluid.getHeight(entity.level(), pos);
    }

    public static boolean doublesAirUse(LivingEntity entity) {
        return entity instanceof Player && areEyesIn(entity);
    }
}
