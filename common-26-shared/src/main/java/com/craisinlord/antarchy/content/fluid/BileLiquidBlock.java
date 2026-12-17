package com.craisinlord.antarchy.content.fluid;

import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;

public class BileLiquidBlock extends LiquidBlock {
    private static final Identifier BILE_ID = Antarchy.id("bile");
    private static final Identifier FLOWING_BILE_ID = Antarchy.id("flowing_bile");
    private static final Identifier BROODSTONE_ID = Antarchy.id("broodstone");
    private static final Identifier MYRMITE_ID = Antarchy.id("myrmite");
    private static final int EFFECT_DURATION_TICKS = 100;
    private static final long RESTING_ITEM_TICKS = 4L;
    private static final int BUBBLE_TICKS = 8;
    private static final Map<ItemEntity, Digestion> DIGESTING = new WeakHashMap<>();

    public BileLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (!level.isClientSide()) {
            reactWithWater(state, level, pos);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            reactWithWater(state, level, pos);
        }
    }

    private void reactWithWater(BlockState state, Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            FluidState neighbor = level.getFluidState(pos.relative(dir));
            if (neighbor.is(Fluids.WATER) || neighbor.is(Fluids.FLOWING_WATER)) {
                boolean isSource = state.getFluidState().isSource();
                Identifier resultId = isSource ? BROODSTONE_ID : MYRMITE_ID;
                Block resultBlock = BuiltInRegistries.BLOCK.getOptional(resultId).orElse(null);
                if (resultBlock != null) {
                    level.setBlock(pos, resultBlock.defaultBlockState(), 3);
                    level.levelEvent(1501, pos, 0);
                }
                return;
            }
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effectApplier, isPrecise);

        if (entity instanceof ItemEntity item && level instanceof ServerLevel serverLevel) {
            if (movedThisTick(item)) {
                digest(serverLevel, pos, item);
            }
            return;
        }

        if (entity instanceof LivingEntity livingEntity) {
            if (!level.isClientSide()) {
                if (livingEntity.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
                    return;
                }
                livingEntity.addEffect(new MobEffectInstance(AntarchyObjects.STINKY_EFFECT.get(), EFFECT_DURATION_TICKS, 0, false, true, true));
                livingEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_DURATION_TICKS, 0, false, true, true));
            }
        }
    }

    private static boolean movedThisTick(ItemEntity item) {
        return !item.onGround() || item.getDeltaMovement().horizontalDistanceSqr() > 1.0E-5F || (item.tickCount + item.getId()) % 4 == 0;
    }

    private static void digest(ServerLevel level, BlockPos pos, ItemEntity item) {
        ItemStack stack = item.getItem();
        if (stack.isEmpty() || !item.isAlive()) {
            return;
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<BileDigestionRecipe>> match = level.recipeAccess().getRecipeFor(AntarchyObjects.BILE_DIGESTION_RECIPE_TYPE.get(), input, level);
        if (match.isEmpty()) {
            DIGESTING.remove(item);
            return;
        }
        BileDigestionRecipe recipe = match.get().value();
        long now = level.getGameTime();
        Digestion digestion = DIGESTING.computeIfAbsent(item, ignored -> new Digestion());
        if (digestion.lastTick == now) {
            return;
        }
        int passed = digestion.lastTick < 0L ? 1 : (int) Math.min(now - digestion.lastTick, RESTING_ITEM_TICKS);
        digestion.lastTick = now;
        int before = digestion.progress;
        digestion.progress += passed;
        if (digestion.progress / BUBBLE_TICKS > before / BUBBLE_TICKS) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, item.getX(), item.getY() + 0.2D, item.getZ(), 3, 0.15D, 0.1D, 0.15D, 0.01D);
        }
        if (digestion.progress < recipe.time()) {
            return;
        }
        DIGESTING.remove(item);
        ItemStack result = recipe.assemble(input);
        int total = result.getCount() * stack.getCount();
        item.discard();
        while (total > 0 && !result.isEmpty()) {
            int count = Math.min(total, result.getMaxStackSize());
            ItemEntity output = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), result.copyWithCount(count));
            output.setDeltaMovement(0.0D, 0.15D, 0.0D);
            level.addFreshEntity(output);
            total -= count;
        }
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.7F, 0.7F + level.getRandom().nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.ITEM_SLIME, item.getX(), item.getY() + 0.3D, item.getZ(), 8, 0.2D, 0.15D, 0.2D, 0.05D);
    }

    private static final class Digestion {
        private int progress;
        private long lastTick = -1L;
    }

    public static boolean isBile(FluidState fluidState) {
        Identifier fluidId = BuiltInRegistries.FLUID.getKey(fluidState.getType());
        return BILE_ID.equals(fluidId) || FLOWING_BILE_ID.equals(fluidId);
    }
}
