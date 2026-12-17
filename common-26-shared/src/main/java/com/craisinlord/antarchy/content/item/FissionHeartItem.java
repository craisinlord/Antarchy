package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaFeeding;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class FissionHeartItem extends Item {
    public FissionHeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.antarchy.fission_heart").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.antarchy.fission_heart.detail", AntzillaFeeding.FEEDINGS).withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
