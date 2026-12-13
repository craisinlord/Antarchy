package com.craisinlord.antarchy.content.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Brood Nerve: a strand on the floor from an antenna to its womb. It carries what the antenna hears
 * (see {@code NervePulses}). Shears sever it, leaving a stump, and it grows back when its womb seals again.
 * Nothing else breaks it in survival.
 */
public class BroodNerveBlock extends Block {
    public static final MapCodec<BroodNerveBlock> CODEC = simpleCodec(BroodNerveBlock::new);
    /** none, along the floor, up a 1-block step, or into an antenna or womb (it reaches the base of the stalk). */
    public enum Side implements StringRepresentable {
        NONE("none"), SIDE("side"), UP("up"), ROOT("root");

        private final String name;

        Side(String name) { this.name = name; }

        @Override
        public String getSerializedName() { return name; }
    }

    /** off; lit while the pulse passes; dim while the antenna that sent it waits out its cooldown. */
    public enum Glow implements StringRepresentable {
        OFF("off"), LIT("lit"), DIM("dim");

        private final String name;

        Glow(String name) { this.name = name; }

        @Override
        public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Side> NORTH = EnumProperty.create("north", Side.class);
    public static final EnumProperty<Side> EAST = EnumProperty.create("east", Side.class);
    public static final EnumProperty<Side> SOUTH = EnumProperty.create("south", Side.class);
    public static final EnumProperty<Side> WEST = EnumProperty.create("west", Side.class);
    public static final EnumProperty<Glow> GLOW = EnumProperty.create("glow", Glow.class);
    public static final BooleanProperty SEVERED = BooleanProperty.create("severed");
    public static final Map<Direction, EnumProperty<Side>> SIDES = new EnumMap<>(Map.of(
            Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST));
    /** Fallback: a glowing block turns itself off after this long, even if its pulse was lost (unload, restart). */
    public static final int GLOW_FALLBACK_TICKS = 20 * 12;
    /** The outline follows the strand, as redstone dust's does: a centre pad plus an arm per connected side. */
    private static final VoxelShape DOT = Block.box(3, 0, 3, 13, 1, 13);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(3, 0, 0, 13, 1, 3), Direction.SOUTH, Block.box(3, 0, 13, 13, 1, 16),
            Direction.WEST, Block.box(0, 0, 3, 3, 1, 13), Direction.EAST, Block.box(13, 0, 3, 16, 1, 13)));
    /** Light while the pulse passes and a faint glow after, so it reads in Cavaryn's dark. */
    private static final int LIT_LIGHT = 6;
    private static final int DIM_LIGHT = 2;
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    @Override
    public MapCodec<BroodNerveBlock> codec() { return CODEC; }

    public BroodNerveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, Side.NONE).setValue(EAST, Side.NONE)
                .setValue(SOUTH, Side.NONE).setValue(WEST, Side.NONE)
                .setValue(GLOW, Glow.OFF).setValue(SEVERED, false));
        for (BlockState state : stateDefinition.getPossibleStates()) {
            VoxelShape shape = DOT;
            for (var entry : SIDES.entrySet()) {
                if (state.getValue(entry.getValue()) != Side.NONE) {
                    shape = Shapes.or(shape, ARMS.get(entry.getKey()));
                }
            }
            shapes.put(state, shape);
        }
    }

    /** The light a nerve gives off; passed to the block's properties at registration. */
    public static int lightLevel(BlockState state) {
        return switch (state.getValue(GLOW)) {
            case LIT -> LIT_LIGHT;
            case DIM -> DIM_LIGHT;
            case OFF -> 0;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, GLOW, SEVERED);
    }

    public static boolean isNerve(BlockState state) {
        return state.getBlock() instanceof BroodNerveBlock;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connections(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN ? state : connections(level, pos, state);
    }

    /** Works out each side's connection, as redstone dust does: along the floor, up a 1-block step, or down one. */
    public static BlockState connections(BlockGetter level, BlockPos pos, BlockState state) {
        int connected = 0;
        for (var entry : SIDES.entrySet()) {
            Side side = side(level, pos, entry.getKey());
            state = state.setValue(entry.getValue(), side);
            if (side != Side.NONE) {
                connected++;
            }
        }
        if (connected == 1) {
            for (var entry : SIDES.entrySet()) {
                if (state.getValue(entry.getValue()) != Side.NONE) {
                    var opposite = SIDES.get(entry.getKey().getOpposite());
                    state = state.setValue(opposite, Side.SIDE);
                    break;
                }
            }
        }
        return state;
    }

    private static Side side(BlockGetter level, BlockPos pos, Direction direction) {
        BlockPos next = pos.relative(direction);
        if (isRoot(level.getBlockState(next))) {
            return Side.ROOT;
        }
        BlockPos linked = linked(level, pos, direction);
        if (linked == null) {
            return Side.NONE;
        }
        return linked.getY() > pos.getY() ? Side.UP : Side.SIDE;
    }

    /**
     * The nerve this one joins on that side, or null: beside it, one up a step (the step's block is solid and
     * nothing sits on this one), or one down (the block beside is open). The drawn strand and the pulse's path
     * (NervePulses) both use this, so the light only runs where the strand is drawn.
     */
    @Nullable
    public static BlockPos linked(BlockGetter level, BlockPos pos, Direction direction) {
        BlockPos next = pos.relative(direction);
        BlockState beside = level.getBlockState(next);
        if (isNerve(beside)) {
            return next;
        }
        boolean open = beside.getCollisionShape(level, next).isEmpty();
        if (!open && isNerve(level.getBlockState(next.above()))
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
            return next.above();
        }
        if (open && isNerve(level.getBlockState(next.below()))) {
            return next.below();
        }
        return null;
    }

    /** An antenna standing on the floor (its base, for a tall one) or a womb's lower half: the nerve roots into it. */
    private static boolean isRoot(BlockState state) {
        if (state.getBlock() instanceof BroodWombBlock) {
            return state.getValue(BroodWombBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
        }
        if (state.getBlock() instanceof TallAntennaeBlock) {
            return state.getValue(TallAntennaeBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                    && state.getValue(AntennaeBlock.FACING) == Direction.UP;
        }
        return state.getBlock() instanceof AntennaeBlock && state.getValue(AntennaeBlock.FACING) == Direction.UP;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.SHEARS) || state.getValue(SEVERED)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(SEVERED, true).setValue(GLOW, Glow.OFF), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.7F);
            level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.9F, 0.6F);
            server.sendParticles(ParticleTypes.DAMAGE_INDICATOR, pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5,
                    4, 0.2, 0.05, 0.2, 0.05);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Sets the glow (NervePulses drives it). A glowing block also turns itself off after a fallback delay. */
    public static void glow(ServerLevel level, BlockPos pos, Glow glow) {
        if (!level.isLoaded(pos)) {
            // never load a chunk for this: the block's own fallback tick turns it off once it loads
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!isNerve(state) || state.getValue(GLOW) == glow || glow != Glow.OFF && state.getValue(SEVERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(GLOW, glow), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (glow != Glow.OFF) {
            level.scheduleTick(pos, state.getBlock(), GLOW_FALLBACK_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(GLOW) == Glow.OFF) {
            return;
        }
        if (com.craisinlord.antarchy.content.brood.NervePulses.holds(level, pos)) {
            // another pulse still runs through here (two antennae sharing a stretch): look again later
            level.scheduleTick(pos, this, GLOW_FALLBACK_TICKS);
            return;
        }
        level.setBlock(pos, state.setValue(GLOW, Glow.OFF), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SEVERED) && random.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.DRIPPING_DRIPSTONE_LAVA, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 0.1, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0, 0);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_180 -> state.setValue(NORTH, state.getValue(SOUTH)).setValue(EAST, state.getValue(WEST))
                    .setValue(SOUTH, state.getValue(NORTH)).setValue(WEST, state.getValue(EAST));
            case COUNTERCLOCKWISE_90 -> state.setValue(NORTH, state.getValue(EAST)).setValue(EAST, state.getValue(SOUTH))
                    .setValue(SOUTH, state.getValue(WEST)).setValue(WEST, state.getValue(NORTH));
            case CLOCKWISE_90 -> state.setValue(NORTH, state.getValue(WEST)).setValue(EAST, state.getValue(NORTH))
                    .setValue(SOUTH, state.getValue(EAST)).setValue(WEST, state.getValue(SOUTH));
            default -> state;
        };
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return switch (mirror) {
            case LEFT_RIGHT -> state.setValue(NORTH, state.getValue(SOUTH)).setValue(SOUTH, state.getValue(NORTH));
            case FRONT_BACK -> state.setValue(EAST, state.getValue(WEST)).setValue(WEST, state.getValue(EAST));
            default -> state;
        };
    }
}
