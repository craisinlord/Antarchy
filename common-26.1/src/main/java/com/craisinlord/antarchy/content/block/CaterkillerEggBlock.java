package com.craisinlord.antarchy.content.block;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyVfx;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CaterkillerEggBlock extends Block {
    public static final MapCodec<CaterkillerEggBlock> CODEC = Block.simpleCodec(CaterkillerEggBlock::new);
    public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
    public static final IntegerProperty EGGS = BlockStateProperties.EGGS;
    private static final int MAX_HATCH = 2;
    private static final int MAX_EGGS = 4;
    private static final int HATCH_CHANCE = 300;
    private static final double FIBERS_UP = 0.3D;
    private static final float LANDING_FALL = 1.0F;
    private static final int LANDING_CHANCE = 3;
    private static final int WALKING_CHANCE = 100;
    private static final double STILL_SPEED_SQR = 1.0E-4D;
    private static final VoxelShape SINGLE_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 7.0D, 13.0D);
    private static final VoxelShape MULTI_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 7.0D, 15.0D);

    public CaterkillerEggBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HATCH, 0).setValue(EGGS, 1));
    }

    @Override
    public MapCodec<CaterkillerEggBlock> codec() {
        return CODEC;
    }

    public static boolean lay(ServerLevel level, BlockPos pos, int eggs) {
        BlockState state = AntarchyObjects.CATERKILLER_EGG.get().defaultBlockState()
                .setValue(EGGS, Math.max(1, Math.min(MAX_EGGS, eggs)))
                .setValue(HATCH, MAX_HATCH);
        BlockState current = level.getBlockState(pos);
        if (!current.canBeReplaced() || !current.getFluidState().isEmpty() || current.is(state.getBlock()) || !state.canSurvive(level, pos)) {
            return false;
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.FROGSPAWN_PLACE, SoundSource.HOSTILE, 1.2F, 0.7F);
        return true;
    }

    public static List<CaterkillerEntity> hatch(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CaterkillerEggBlock)) {
            return List.of();
        }
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.HOSTILE, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.1F);
        level.levelEvent(2001, pos, Block.getId(state));
        BrutalflyVfx.play(level, BrutalflyVfx.SILK_FIBERS, Vec3.atBottomCenterOf(pos).add(0.0D, FIBERS_UP, 0.0D), level.getRandom().nextDouble() * Math.PI * 2.0D);
        List<CaterkillerEntity> hatched = new ArrayList<>();
        for (int i = 0; i < state.getValue(EGGS); i++) {
            CaterkillerEntity caterkiller = AntarchyObjects.CATERKILLER.get().create(level, EntitySpawnReason.BREEDING);
            if (caterkiller == null) {
                continue;
            }
            double x = pos.getX() + 0.25D + level.getRandom().nextDouble() * 0.5D;
            double z = pos.getZ() + 0.25D + level.getRandom().nextDouble() * 0.5D;
            caterkiller.setPos(x, pos.getY() + 0.05D, z);
            caterkiller.setYRot(level.getRandom().nextFloat() * 360.0F);
            caterkiller.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.BREEDING, null);
            level.addFreshEntity(caterkiller);
            hatched.add(caterkiller);
        }
        return hatched;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(EGGS) > 1 ? MULTI_SHAPE : SINGLE_SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return state.canSurvive(level, pos) ? super.updateShape(state, level, tickAccess, pos, direction, neighborPos, neighborState, random) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive()
                && context.getItemInHand().is(this.asItem())
                && state.getValue(EGGS) < MAX_EGGS;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            return existing.setValue(EGGS, Math.min(MAX_EGGS, existing.getValue(EGGS) + 1));
        }
        return this.defaultBlockState();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(HATCH_CHANCE) != 0) {
            return;
        }
        int hatch = state.getValue(HATCH);
        if (hatch < MAX_HATCH) {
            level.setBlock(pos, state.setValue(HATCH, hatch + 1), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.95F + random.nextFloat() * 0.1F);
            return;
        }
        hatch(level, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (entity.fallDistance > LANDING_FALL) {
            this.destroyEgg(level, state, pos, entity, LANDING_CHANCE);
        } else if (!entity.isSteppingCarefully() && entity.getDeltaMovement().horizontalDistanceSqr() > STILL_SPEED_SQR) {
            this.destroyEgg(level, state, pos, entity, WALKING_CHANCE);
        }
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack stack) {
        super.playerDestroy(level, player, pos, state, blockEntity, stack);
        this.decreaseEggs(level, pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HATCH, EGGS);
    }

    private void destroyEgg(Level level, BlockState state, BlockPos pos, Entity entity, int chance) {
        if (level.isClientSide() || !this.canDestroyEgg(level, entity) || level.getRandom().nextInt(chance) != 0) {
            return;
        }
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        this.decreaseEggs(level, pos, state);
    }

    private void decreaseEggs(Level level, BlockPos pos, BlockState state) {
        int eggs = state.getValue(EGGS);
        if (eggs <= 1) {
            level.destroyBlock(pos, false);
            return;
        }
        level.setBlock(pos, state.setValue(EGGS, eggs - 1), Block.UPDATE_CLIENTS);
    }

    private boolean canDestroyEgg(Level level, Entity entity) {
        if (entity instanceof CaterkillerEntity || entity instanceof BrutalflyEntity) {
            return false;
        }
        if (entity instanceof LivingEntity) {
            return entity instanceof Player || level instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING);
        }
        return false;
    }
}
