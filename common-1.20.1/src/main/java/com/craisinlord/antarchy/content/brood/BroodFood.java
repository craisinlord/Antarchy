package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;

public final class BroodFood {
    private BroodFood() {}

    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(AntarchyTags.Items.BROOD_WOMB_FOOD)
                || stack.isEdible()
                || ComposterBlock.COMPOSTABLES.containsKey(stack.getItem()));
    }
}
