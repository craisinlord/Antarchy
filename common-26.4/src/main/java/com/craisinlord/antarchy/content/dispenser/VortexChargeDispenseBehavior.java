package com.craisinlord.antarchy.content.dispenser;

import com.craisinlord.antarchy.content.entity.vortex.VortexChargeProjectileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

public class VortexChargeDispenseBehavior extends AntarchyDispenseBehavior {
    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        if (VortexChargeProjectileEntity.defaultItemSupplier == null) {
            return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
        }

        ServerLevel level = source.level();
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        BlockPos pos = source.pos().relative(direction);
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;

        VortexChargeProjectileEntity projectile = new VortexChargeProjectileEntity(level, x, y, z);
        projectile.shoot(direction.getStepX(), direction.getStepY() + 0.1D, direction.getStepZ(), 1.5F, 1.0F);
        level.addFreshEntity(projectile);
        stack.shrink(1);
        return DispenseResult.success(stack);
    }

    @Override
    public void playSuccessSound(BlockSource source) {
        source.level().levelEvent(1002, source.pos(), 0);
    }
}
