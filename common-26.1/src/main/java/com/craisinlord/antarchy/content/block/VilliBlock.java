package com.craisinlord.antarchy.content.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VilliBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<VilliSlope> SLOPE = EnumProperty.create("slope", VilliSlope.class);
    private static final EnumMap<Direction, EnumMap<VilliSlope, VoxelShape>> COLLISIONS = shapes(0);
    private static final EnumMap<Direction, EnumMap<VilliSlope, VoxelShape>> OUTLINES = shapes(3);
    private static final double SPEED = 0.1;

    public static final MapCodec<VilliBlock> CODEC = simpleCodec(VilliBlock::new);

    @Override
    public MapCodec<VilliBlock> codec() { return CODEC; }

    public VilliBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SLOPE, VilliSlope.FLAT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SLOPE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connections(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(FACING, context.getHorizontalDirection()));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES.get(state.getValue(FACING)).get(state.getValue(SLOPE));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISIONS.get(state.getValue(FACING)).get(state.getValue(SLOPE));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static BlockState connections(LevelReader level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        VilliSlope slope = isVilli(level, pos.relative(facing).above()) ? VilliSlope.UP
                : isVilli(level, pos.relative(facing.getOpposite()).above()) ? VilliSlope.DOWN : VilliSlope.FLAT;
        return state.setValue(SLOPE, slope);
    }

    private static boolean isVilli(LevelReader level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof VilliBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) { return Blocks.AIR.defaultBlockState(); }
        return connections(level, pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (level instanceof ServerLevel server && !state.is(oldState.getBlock())) {
            server.scheduleTick(pos, this, 1);
            refreshBelow(server, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        refreshBelow(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    private static void refreshBelow(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos lower = pos.relative(direction).below();
            if (level.hasChunkAt(lower) && level.getBlockState(lower).getBlock() instanceof VilliBlock villi) {
                level.scheduleTick(lower, villi, 1);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState connected = connections(level, pos, state);
        if (connected != state) { level.setBlock(pos, connected, Block.UPDATE_ALL); }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!(entity instanceof ItemEntity) && entity.onGround() && entity.getY() >= pos.getY() - 0.01
                && entity.getY() <= pos.getY() + (state.getValue(SLOPE) == VilliSlope.FLAT ? 0.35 : 1.4)) {
            convey(state, pos, entity);
        }
        super.entityInside(state, level, pos, entity, effects, precise);
    }

    public record Contact(BlockPos pos, BlockState state) {}

    public static Contact contact(Entity entity) {
        if (entity.level() == null) { return null; }
        BlockPos foot = BlockPos.containing(entity.getX(), entity.getY() - 0.01, entity.getZ());
        for (int below = 0; below <= 1; below++) {
            if (below > 0 && entity.getY() - foot.getY() > 0.4) { break; }
            BlockPos pos = foot.below(below);
            if (!entity.level().hasChunkAt(pos)) { continue; }
            BlockState state = entity.level().getBlockState(pos);
            if (!(state.getBlock() instanceof VilliBlock)) { continue; }
            double height = entity.getY() - pos.getY();
            if (height >= 0.05 && height <= (state.getValue(SLOPE) == VilliSlope.FLAT ? 0.4 : 1.4)) {
                return new Contact(pos, state);
            }
        }
        return null;
    }

    public static void transportItem(ItemEntity item) {
        if (item.isRemoved()) { return; }
        Contact contact = contact(item);
        if (contact != null) { convey(contact.state, contact.pos, item); }
    }

    private static void convey(BlockState state, BlockPos pos, Entity entity) {
        if (entity.isSpectator() || entity instanceof Player player && player.getAbilities().flying) { return; }
        Direction facing = state.getValue(FACING);
        Vec3 motion = entity.getDeltaMovement();
        double speed = entity.isShiftKeyDown() ? SPEED * 0.5 : SPEED;
        if (entity instanceof ItemEntity) {
            double centerX = Math.clamp((pos.getX() + 0.5 - entity.getX()) * 0.25, -0.05, 0.05);
            double centerZ = Math.clamp((pos.getZ() + 0.5 - entity.getZ()) * 0.25, -0.05, 0.05);
            entity.setDeltaMovement(facing.getStepX() * speed + (facing.getAxis() == Direction.Axis.Z ? centerX : 0),
                    motion.y, facing.getStepZ() * speed + (facing.getAxis() == Direction.Axis.X ? centerZ : 0));
        } else {
            double along = motion.x * facing.getStepX() + motion.z * facing.getStepZ();
            double push = Math.max(0, Math.min(speed - along, speed)) * 0.35;
            entity.setDeltaMovement(motion.add(facing.getStepX() * push, 0, facing.getStepZ() * push));
        }
    }

    public static VoxelShape rampShape(Direction direction, VilliSlope slope) {
        return COLLISIONS.get(direction).get(slope);
    }

    private static EnumMap<Direction, EnumMap<VilliSlope, VoxelShape>> shapes(int extra) {
        var result = new EnumMap<Direction, EnumMap<VilliSlope, VoxelShape>>(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var slopes = new EnumMap<VilliSlope, VoxelShape>(VilliSlope.class);
            slopes.put(VilliSlope.FLAT, Block.box(0, 0, 0, 16, 2 + extra, 16));
            for (VilliSlope slope : new VilliSlope[]{VilliSlope.UP, VilliSlope.DOWN}) {
                VoxelShape shape = Shapes.empty();
                for (int step = 0; step < 8; step++) {
                    int start = direction == Direction.NORTH || direction == Direction.WEST ? 14 - step * 2 : step * 2;
                    int top = (slope == VilliSlope.UP ? 4 + step * 2 : 18 - step * 2) + extra;
                    shape = Shapes.or(shape, direction.getAxis() == Direction.Axis.X
                            ? Block.box(start, 0, 0, start + 2, top, 16)
                            : Block.box(0, 0, start, 16, top, start + 2));
                }
                slopes.put(slope, shape.optimize());
            }
            result.put(direction, slopes);
        }
        return result;
    }
}
