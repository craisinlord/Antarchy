package com.craisinlord.antarchy.content.block;

import com.craisinlord.antarchy.content.client.HordeClientState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BileVeinBlock extends Block {
    private static final DustParticleOptions GLOW = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.72F, 0.85F, 0.22F), 0.9F);

    public BileVeinBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        float pulse = HordeClientState.beatPulse();
        float chance = 0.04F + pulse * (0.35F + HordeClientState.intensity() * 0.5F);
        if (random.nextFloat() >= chance) {
            return;
        }
        Direction side = Direction.getRandom(random);
        BlockPos outside = pos.relative(side);
        if (level.getBlockState(outside).isSolidRender()) {
            return;
        }
        double x = pos.getX() + 0.5D + side.getStepX() * 0.52D + (side.getStepX() == 0 ? random.nextDouble() - 0.5D : 0.0D);
        double y = pos.getY() + 0.5D + side.getStepY() * 0.52D + (side.getStepY() == 0 ? random.nextDouble() - 0.5D : 0.0D);
        double z = pos.getZ() + 0.5D + side.getStepZ() * 0.52D + (side.getStepZ() == 0 ? random.nextDouble() - 0.5D : 0.0D);
        level.addParticle(GLOW, x, y, z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 14, 0.3D, 0.3D, 0.3D, 0.05D);
            serverLevel.sendParticles(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 4, 0.3D, 0.0D, 0.3D, 0.0D);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
