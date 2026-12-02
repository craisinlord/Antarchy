package com.craisinlord.antarchy.content.block.ultimatetrial;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class UltimateTrialSpawnerBlock extends BaseEntityBlock {
    public static final EnumProperty<UltimateTrialSpawnerState> STATE = EnumProperty.create("trial_spawner_state", UltimateTrialSpawnerState.class);
    public static final BooleanProperty OMINOUS = BooleanProperty.create("ominous");

    public UltimateTrialSpawnerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STATE, UltimateTrialSpawnerState.INACTIVE).setValue(OMINOUS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE, OMINOUS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UltimateTrialSpawnerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel serverLevel
                ? createTickerHelper(type, UltimateTrialRegistry.TRIAL_SPAWNER_BLOCK_ENTITY.get(),
                (tickLevel, pos, tickState, spawner) -> spawner.getTrialSpawner().tickServer(serverLevel, pos, tickState.getOptionalValue(OMINOUS).orElse(false)))
                : createTickerHelper(type, UltimateTrialRegistry.TRIAL_SPAWNER_BLOCK_ENTITY.get(),
                (tickLevel, pos, tickState, spawner) -> spawner.getTrialSpawner().tickClient(tickLevel, pos, tickState.getOptionalValue(OMINOUS).orElse(false)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpawnEggItem egg)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof UltimateTrialSpawnerBlockEntity spawner) {
            EntityType<?> type = egg.getType(stack.getTag());
            spawner.setEntityId(type, level.getRandom());
            level.sendBlockUpdated(pos, state, state, 3);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            stack.shrink(1);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        Optional<Component> name = getSpawnEntityDisplayName(stack);
        if (name.isPresent()) {
            tooltip.add(name.get());
        } else {
            tooltip.add(CommonComponents.EMPTY);
            tooltip.add(Component.translatable("block.minecraft.spawner.desc1").withStyle(ChatFormatting.GRAY));
            tooltip.add(CommonComponents.space().append(Component.translatable("block.minecraft.spawner.desc2").withStyle(ChatFormatting.BLUE)));
        }
    }

    private static Optional<Component> getSpawnEntityDisplayName(ItemStack stack) {
        CompoundTag tag = BlockItem.getBlockEntityData(stack);
        if (tag != null && tag.contains(UltimateTrialSpawnerData.TAG_SPAWN_DATA, 10)) {
            String id = tag.getCompound(UltimateTrialSpawnerData.TAG_SPAWN_DATA).getCompound("entity").getString("id");
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location != null) {
                return BuiltInRegistries.ENTITY_TYPE.getOptional(location)
                        .map(type -> Component.translatable(type.getDescriptionId()).withStyle(ChatFormatting.GRAY));
            }
        }
        return Optional.empty();
    }
}
