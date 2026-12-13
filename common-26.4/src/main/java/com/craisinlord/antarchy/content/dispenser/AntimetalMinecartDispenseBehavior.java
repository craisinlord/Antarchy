package com.craisinlord.antarchy.content.dispenser;

import com.craisinlord.antarchy.content.block.AbstractAntimetalRailBlock;
import com.craisinlord.antarchy.content.minecart.AntimetalRailHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class AntimetalMinecartDispenseBehavior extends AntarchyDispenseBehavior {
    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        BlockPos railPos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        BlockState state = source.level().getBlockState(railPos);
        if (state.isAir()) {
            railPos = railPos.above();
            state = source.level().getBlockState(railPos);
        }
        if (!(state.getBlock() instanceof AbstractAntimetalRailBlock)) {
            return DispenseResult.failure();
        }

        double x = railPos.getX() + 0.5D;
        double y = AntimetalRailHelper.attachY(railPos.getY(), 0);
        double z = railPos.getZ() + 0.5D;
        AbstractMinecart minecart = AbstractMinecart.createMinecart(source.level(), x, y, z, EntitySpawnReason.DISPENSER, stack, null);
        if (minecart == null || !source.level().addFreshEntity(minecart)) {
            return DispenseResult.failure();
        }

        stack.shrink(1);
        return DispenseResult.success(stack);
    }
}
