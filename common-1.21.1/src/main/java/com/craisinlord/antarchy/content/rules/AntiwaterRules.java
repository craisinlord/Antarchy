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
    private static final int PLAYER_AIR_USE = 2;

    private AntiwaterRules() {
    }

    public static boolean cancelsFall(LivingEntity entity) {
        return intersects(entity, entity.getBoundingBox().inflate(0.05D));
    }

    public static boolean cancelsDamage(LivingEntity entity, DamageSource source) {
        return source.is(DamageTypes.FALL) && cancelsFall(entity);
    }

    public static int airUse(LivingEntity entity, int amount) {
        return entity instanceof Player ? amount * PLAYER_AIR_USE : amount;
    }

    public static boolean coversEyes(Entity entity) {
        double eyeY = entity.getEyeY();
        BlockPos pos = BlockPos.containing(entity.getX(), eyeY, entity.getZ());
        FluidState fluid = entity.level().getFluidState(pos);
        return AntarchyFluidChecks.isAntiwater(fluid) && pos.getY() + fluid.getHeight(entity.level(), pos) > eyeY;
    }

    public static boolean intersects(Entity entity, AABB box) {
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (AntarchyFluidChecks.isAntiwater(entity.level().getFluidState(pos))) {
                return true;
            }
        }
        return false;
    }
}
