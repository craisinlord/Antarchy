package com.craisinlord.antarchy.content.block;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class BrutalflyCocoonSpawnerBlock extends Block {
    private static final int FEWEST_CATERKILLERS = 2;
    private static final int MORE_CATERKILLERS = 3;
    private static final int CATERKILLER_TRIES = 12;
    private static final int NEAREST = 3;
    private static final int SPREAD = 5;
    private static final int GROUND_SEARCH = 48;

    public BrutalflyCocoonSpawnerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        BrutalflyEntity brutalfly = AntarchyObjects.BRUTALFLY.get().create(level, EntitySpawnReason.TRIGGERED);
        if (brutalfly == null) {
            return;
        }

        BlockPos anchor = pos.above();
        brutalfly.snapTo(
                anchor.getX() + 0.5D,
                anchor.getY() - 1.5D,
                anchor.getZ() + 0.5D,
                random.nextFloat() * 360.0F,
                0.0F
        );
        brutalfly.setCocooned(true, anchor);
        brutalfly.setHealth(brutalfly.getMaxHealth());
        level.addFreshEntity(brutalfly);
        this.placeCaterkillers(level, anchor, random);
    }

    private void placeCaterkillers(ServerLevel level, BlockPos anchor, RandomSource random) {
        int count = FEWEST_CATERKILLERS + random.nextInt(MORE_CATERKILLERS);
        for (int tries = 0; tries < CATERKILLER_TRIES && count > 0; tries++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double reach = NEAREST + random.nextDouble() * SPREAD;
            BlockPos ground = findGround(level, anchor.offset((int) Math.round(Math.sin(angle) * reach), 0, (int) Math.round(Math.cos(angle) * reach)));
            if (ground == null) {
                continue;
            }
            CaterkillerEntity caterkiller = AntarchyObjects.CATERKILLER.get().create(level, EntitySpawnReason.STRUCTURE);
            if (caterkiller == null) {
                return;
            }
            caterkiller.snapTo(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            caterkiller.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), EntitySpawnReason.STRUCTURE, null);
            caterkiller.setNest(ground);
            level.addFreshEntity(caterkiller);
            count--;
        }
    }

    @Nullable
    private static BlockPos findGround(ServerLevel level, BlockPos top) {
        BlockPos.MutableBlockPos at = top.mutable();
        for (int i = 0; i < GROUND_SEARCH; i++) {
            at.move(Direction.DOWN);
            BlockState here = level.getBlockState(at);
            if (here.is(BlockTags.LOGS) || here.is(BlockTags.LEAVES)) {
                continue;
            }
            if (!here.getCollisionShape(level, at).isEmpty() || !here.getFluidState().isEmpty()) {
                return null;
            }
            BlockPos under = at.below();
            BlockState below = level.getBlockState(under);
            if (below.getCollisionShape(level, under).isEmpty() && below.getFluidState().isEmpty()) {
                continue;
            }
            boolean clear = level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty();
            boolean floor = !below.is(BlockTags.LOGS) && !below.is(BlockTags.LEAVES) && below.getFluidState().isEmpty()
                    && below.isFaceSturdy(level, under, Direction.UP);
            return clear && floor ? at.immutable() : null;
        }
        return null;
    }
}
