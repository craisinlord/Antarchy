package com.craisinlord.antarchy.neoforge.content.fluid;

import com.craisinlord.antarchy.neoforge.registry.AntarchyNeoforgeBlocks;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public final class AntiwaterFluid extends BaseFlowingFluid {
    private static final int MAX_HORIZONTAL_SPREAD_AMOUNT = 5;
    private static final int MAX_VERTICAL_FLOW_AMOUNT = 7;

    public AntiwaterFluid(Properties properties) {
        super(properties, AntarchyNeoforgeBlocks.ANTIWATER_BLOCK);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return AntarchyNeoforgeBlocks.ANTIWATER_BLOCK.get()
                .defaultBlockState()
                .setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
        double flowX = 0.0D;
        double flowZ = 0.0D;

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(direction);
            FluidState neighborFluid = level.getFluidState(neighborPos);
            int neighborAmount = (neighborFluid.getType() instanceof AntiwaterFluid) ? neighborFluid.getAmount() : 0;
            int currentAmount = state.getAmount();
            int delta = neighborAmount - currentAmount;
            if (delta != 0) {
                flowX += direction.getStepX() * delta;
                flowZ += direction.getStepZ() * delta;
            }
        }

        Vec3 flow = new Vec3(flowX, 1.0D, flowZ);
        return flow.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : flow.normalize();
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    protected int getSpreadDelay(Level level, BlockPos pos, FluidState currentState, FluidState newState) {
        return this.getTickDelay(level);
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState incoming, Direction direction) {
        return direction != Direction.DOWN && !(incoming.getType() instanceof AntiwaterFluid);
    }

    private boolean canSpreadTo(
            BlockGetter level,
            BlockPos fromPos,
            BlockState fromState,
            Direction direction,
            BlockPos toPos,
            BlockState toState,
            FluidState toFluidState,
            FluidState fluid
    ) {
        if (direction == Direction.DOWN) {
            return false;
        }

        return toFluidState.canBeReplacedWith(level, toPos, fluid, direction)
                && canPassThroughWall(direction, level, fromPos, fromState, toPos, toState)
                && canHoldFluid(level, toPos, toState, fluid);
    }

    private static boolean canPassThroughWall(Direction direction, BlockGetter level, BlockPos fromPos, BlockState fromState, BlockPos toPos, BlockState toState) {
        VoxelShape toShape = toState.getCollisionShape(level, toPos);
        if (toShape == Shapes.block()) {
            return false;
        }
        VoxelShape fromShape = fromState.getCollisionShape(level, fromPos);
        if (fromShape == Shapes.block()) {
            return false;
        }
        if (fromShape == Shapes.empty() && toShape == Shapes.empty()) {
            return true;
        }
        return !Shapes.mergedFaceOccludes(fromShape, toShape, direction);
    }

    private static boolean canHoldFluid(BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
        Block block = state.getBlock();
        if (block instanceof LiquidBlockContainer container) {
            return container.canPlaceLiquid(null, level, pos, state, fluid);
        }
        if (block instanceof DoorBlock
                || state.is(BlockTags.SIGNS)
                || state.is(Blocks.LADDER)
                || state.is(Blocks.SUGAR_CANE)
                || state.is(Blocks.BUBBLE_COLUMN)) {
            return false;
        }
        return !state.is(Blocks.NETHER_PORTAL)
                && !state.is(Blocks.END_PORTAL)
                && !state.is(Blocks.END_GATEWAY)
                && !state.is(Blocks.STRUCTURE_VOID)
                && !(state.isSolid() && !state.is(Blocks.COBWEB) && !state.is(Blocks.BAMBOO_SAPLING));
    }

    @Override
    protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState blockState) {
        FluidState currentState = blockState.getFluidState();
        if (!currentState.isSource() && !this.isFlowingStateValid(level, pos, currentState)) {
            return Fluids.EMPTY.defaultFluidState();
        }

        if (this.canCreateSourceAt(level, pos)) {
            return this.getSource();
        }

        if (this.isValidVerticalSupport(level, pos)) {
            return this.getFlowing(MAX_VERTICAL_FLOW_AMOUNT);
        }

        int bestNeighborAmount = this.getBestHorizontalNeighborAmount(level, pos);
        if (bestNeighborAmount > 1) {
            return this.getFlowing(bestNeighborAmount - 1);
        }

        return Fluids.EMPTY.defaultFluidState();
    }

    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState currentBlockState, FluidState state) {
        if (state.isEmpty()) {
            return;
        }

        if (!state.isSource() && !this.isFlowingStateValid(level, pos, state)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            this.scheduleCleanup(level, pos);
            return;
        }

        BlockState blockState = level.getBlockState(pos);
        this.spreadUpward(level, pos, state, blockState);

        if (!this.canHangAt(level, pos)) {
            return;
        }

        int nextAmount = state.getAmount() - 1;
        if (nextAmount <= 0) {
            return;
        }

        this.spreadHorizontally(level, pos, blockState, nextAmount);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    public void tick(ServerLevel level, BlockPos pos, BlockState blockState, FluidState state) {
        if (!state.isSource() && !this.isFlowingStateValid(level, pos, state)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            this.scheduleDependentCleanup(level, pos);
            return;
        }

        super.tick(level, pos, blockState, state);
    }

    private boolean hasCeiling(Level level, BlockPos pos) {
        return level.getBlockState(pos.above()).isSolid();
    }

    private boolean canHangAt(Level level, BlockPos pos) {
        return this.hasCeiling(level, pos);
    }

    private boolean hasHorizontalSupport(Level level, BlockPos pos) {
        FluidState state = level.getFluidState(pos);
        if (!this.isAntiwater(state)) {
            return false;
        }

        int currentAmount = state.getAmount();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            FluidState neighbor = level.getFluidState(pos.relative(direction));
            if (!this.isAntiwater(neighbor)) {
                continue;
            }

            if (this.getHorizontalSpreadAmount(neighbor) > currentAmount) {
                return true;
            }
        }

        return false;
    }

    private boolean canSpreadHorizontallyInto(Level level, BlockPos pos) {
        return true;
    }

    private int getBestHorizontalNeighborAmount(Level level, BlockPos pos) {
        int bestAmount = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(direction);
            FluidState neighborFluid = level.getFluidState(neighborPos);
            if (neighborFluid.isEmpty() || !(neighborFluid.getType() instanceof AntiwaterFluid)) {
                continue;
            }

            if (!this.hasSourceConnection(level, neighborPos, neighborFluid, new HashSet<>())) {
                continue;
            }

            bestAmount = Math.max(bestAmount, this.getHorizontalSpreadAmount(neighborFluid));
        }

        return bestAmount;
    }

    private int getHorizontalSpreadAmount(FluidState state) {
        if (state.isSource() || this.isValidVerticalSupportState(state)) {
            return MAX_HORIZONTAL_SPREAD_AMOUNT + 1;
        }

        return state.getAmount();
    }

    private boolean isValidVerticalSupportState(FluidState state) {
        return this.isAntiwater(state) && !state.isSource() && state.getAmount() >= MAX_VERTICAL_FLOW_AMOUNT;
    }

    private boolean isFlowingStateValid(Level level, BlockPos pos, FluidState state) {
        return state.isSource()
                || this.hasImmediateVerticalSupport(level, pos)
                || this.hasHorizontalSupport(level, pos);
    }

    private boolean canCreateSourceAt(Level level, BlockPos pos) {
        if (!this.canHangAt(level, pos)) {
            return false;
        }

        int sourceNeighbors = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            FluidState neighbor = level.getFluidState(pos.relative(direction));
            if (this.isAntiwater(neighbor) && neighbor.isSource()) {
                sourceNeighbors++;
                if (sourceNeighbors >= 2) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isValidVerticalSupport(Level level, BlockPos pos) {
        return this.hasImmediateVerticalSupport(level, pos);
    }

    private boolean isAntiwater(FluidState state) {
        return !state.isEmpty() && (state.getType() instanceof AntiwaterFluid);
    }

    private boolean hasImmediateVerticalSupport(Level level, BlockPos pos) {
        FluidState below = level.getFluidState(pos.below());
        return this.isAntiwater(below);
    }

    private void spreadUpward(Level level, BlockPos pos, FluidState state, BlockState blockState) {
        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        FluidState aboveFluid = level.getFluidState(abovePos);

        if (aboveFluid.is(net.minecraft.tags.FluidTags.WATER)) {
            BlockState result = state.isSource()
                ? AntarchyNeoforgeBlocks.ANTIMETAL.get().defaultBlockState()
                : AntarchyNeoforgeBlocks.NYXITE.get().defaultBlockState();
            level.setBlockAndUpdate(pos, EventHooks.fireFluidPlaceBlockEvent(level, pos, pos, result));
            level.levelEvent(1501, pos, 0);
            return;
        }

        FluidState upwardState = this.getFlowing(MAX_VERTICAL_FLOW_AMOUNT);

        if (!this.canSpreadTo(level, pos, blockState, Direction.UP, abovePos, aboveState, aboveFluid, upwardState)) {
            return;
        }

        if ((aboveFluid.getType() instanceof AntiwaterFluid) && aboveFluid.getAmount() >= upwardState.getAmount()) {
            return;
        }

        this.spreadTo(level, abovePos, aboveState, Direction.UP, upwardState);
    }

    private void spreadHorizontally(Level level, BlockPos pos, BlockState blockState, int nextAmount) {
        FluidState horizontalState = this.getFlowing(Math.min(nextAmount, MAX_HORIZONTAL_SPREAD_AMOUNT));

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);
            FluidState targetFluid = targetState.getFluidState();
            if (!this.canSpreadHorizontallyInto(level, targetPos)) {
                continue;
            }

            if ((targetFluid.getType() instanceof AntiwaterFluid) && targetFluid.getAmount() >= horizontalState.getAmount()) {
                continue;
            }

            if (!this.canSpreadTo(level, pos, blockState, direction, targetPos, targetState, targetFluid, horizontalState)) {
                continue;
            }

            this.spreadTo(level, targetPos, targetState, direction, horizontalState);
        }
    }

    private boolean hasSourceConnection(Level level, BlockPos pos, FluidState state, Set<BlockPos> visited) {
        if (!this.isAntiwater(state)) {
            return false;
        }

        if (state.isSource()) {
            return true;
        }

        if (!visited.add(pos)) {
            return false;
        }

        FluidState below = level.getFluidState(pos.below());
        if (this.hasSourceConnection(level, pos.below(), below, visited)) {
            return true;
        }

        int currentAmount = state.getAmount();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(direction);
            FluidState neighbor = level.getFluidState(neighborPos);
            if (!this.isAntiwater(neighbor)) {
                continue;
            }

            if (this.getHorizontalSpreadAmount(neighbor) <= currentAmount) {
                continue;
            }

            if (this.hasSourceConnection(level, neighborPos, neighbor, visited)) {
                return true;
            }
        }

        return false;
    }

    private void scheduleCleanup(Level level, BlockPos pos) {
        int tickDelay = this.getTickDelay(level);
        level.scheduleTick(pos, this, tickDelay);
        level.scheduleTick(pos.above(), this, tickDelay);
        level.scheduleTick(pos.below(), this, tickDelay);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            level.scheduleTick(pos.relative(direction), this, tickDelay);
        }
    }

    private void scheduleDependentCleanup(Level level, BlockPos pos) {
        int tickDelay = this.getTickDelay(level);
        level.scheduleTick(pos.above(), this, tickDelay);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            level.scheduleTick(pos.relative(direction), this, tickDelay);
        }
    }


    @Override
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {
        double prevY = entity.getY();
        float swimSpeed = entity.isSprinting() ? 0.026F : 0.02F;

        entity.moveRelative(swimSpeed, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());

        Vec3 motion = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) {
            motion = new Vec3(motion.x, 0.2D, motion.z);
        }

        GravityDirection gravityDirection = GravityApi.getGravityDirection(entity);
        Vec3 worldMotion = gravityDirection.isInverted()
                ? GravityRotationUtil.vecPlayerToWorld(motion, gravityDirection)
                : motion;

        double drag = entity.isSwimming() ? 0.9D : 0.8D;
        worldMotion = worldMotion.scale(drag);
        boolean isFlying = entity instanceof Player p && p.getAbilities().flying;
        if (!isFlying) {
            worldMotion = worldMotion.add(0.0D, 0.005D, 0.0D);
        }

        entity.setDeltaMovement(
                gravityDirection.isInverted()
                        ? GravityRotationUtil.vecWorldToPlayer(worldMotion, gravityDirection)
                        : worldMotion
        );
        if (entity.horizontalCollision && entity.isFree(
                worldMotion.x,
                worldMotion.y + 0.6D - entity.getY() + prevY,
                worldMotion.z)) {
            Vec3 boostedWorldMotion = new Vec3(worldMotion.x, 0.3D, worldMotion.z);
            entity.setDeltaMovement(
                    gravityDirection.isInverted()
                            ? GravityRotationUtil.vecWorldToPlayer(boostedWorldMotion, gravityDirection)
                            : boostedWorldMotion
            );
        }

        return true;
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        Vec3 vec3 = entity.getDeltaMovement();
        entity.setDeltaMovement(
                vec3.x * 0.99D,
                vec3.y + (vec3.y < 0.06D ? 5.0E-4D : 0.0D),
                vec3.z * 0.99D
        );
    }
}
