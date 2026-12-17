package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.enchantment.EnchantmentDescriptions;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class EnchantedBookDescriptionMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void antarchy$describeEnchantments(CallbackInfoReturnable<List<Component>> cir) {
        if (((ItemStack) (Object) this).is(Items.ENCHANTED_BOOK)) {
            cir.setReturnValue(EnchantmentDescriptions.describe(cir.getReturnValue()));
        }
    }
}
