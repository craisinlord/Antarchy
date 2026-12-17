package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaFeeding;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class FissionHeartItem extends Item {
    public FissionHeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.antarchy.fission_heart").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.fission_heart.detail", AntzillaFeeding.FEEDINGS).withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
