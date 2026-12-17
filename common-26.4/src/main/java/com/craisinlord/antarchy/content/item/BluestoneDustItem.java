package com.craisinlord.antarchy.content.item;

import net.minecraft.core.Holder;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

import com.craisinlord.antarchy.content.block.BluestoneWireBlock;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import net.minecraft.world.level.block.state.BlockState;

public class BluestoneDustItem extends Item {
    private final BluestoneWireBlock wireBlock;

    public BluestoneDustItem(BluestoneWireBlock wireBlock, Properties properties) {
        super(properties);
        this.wireBlock = wireBlock;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.accept(Component.translatable("tooltip.antarchy.bluestone_placement").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltipDisplay, tooltipComponents, tooltipFlag);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.DOWN) {
            return InteractionResult.FAIL;
        }

        Level level = context.getLevel();
        BlockPos targetPos = context.getClickedPos().relative(context.getClickedFace());
        BlockState existing = level.getBlockState(targetPos);
        if (!existing.canBeReplaced() && !existing.isAir()) {
            return InteractionResult.FAIL;
        }

        BlockPlaceContext placeContext = BlockPlaceContext.at(new BlockPlaceContext(context), targetPos, context.getClickedFace());
        BlockState placeState = this.wireBlock.getStateForPlacement(placeContext);
        if (placeState == null) {
            return InteractionResult.FAIL;
        }

        if (!level.setBlock(targetPos, placeState, 11)) {
            return InteractionResult.FAIL;
        }

        BlockSoundSet soundType = placeState.getSounds(level);
        level.playSound(context.getPlayer(), targetPos, soundType.placeSound().map(Holder::value).orElse(null), SoundSource.BLOCKS, (soundType.volume() + 1.0F) / 2.0F, soundType.pitch() * 0.8F);
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
