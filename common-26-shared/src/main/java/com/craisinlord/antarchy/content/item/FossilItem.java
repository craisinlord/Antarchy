package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.fossil.FossilRarity;
import com.craisinlord.antarchy.content.fossil.FossilType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class FossilItem extends Item {
    public FossilItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        FossilType type = FossilType.of(stack);
        if (type == null || !type.hasRarity()) {
            return super.getName(stack);
        }
        FossilRarity rarity = FossilRarity.of(stack);
        return super.getName(stack).copy().withStyle(rarity.color());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        FossilType type = FossilType.of(stack);
        if (type != null && type.hasRarity()) {
            FossilRarity rarity = FossilRarity.of(stack);
            tooltip.accept(Component.translatable("item.antarchy.fossil.rarity." + rarity.getSerializedName()).withStyle(rarity.color()));
        }
        tooltip.accept(Component.translatable("item.antarchy.fossil.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
