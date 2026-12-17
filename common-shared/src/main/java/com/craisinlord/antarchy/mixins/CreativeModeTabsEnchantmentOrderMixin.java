package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.enchantment.AntarchyEnchantments;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CreativeModeTabs.class)
public abstract class CreativeModeTabsEnchantmentOrderMixin {
    @Redirect(
            method = "generateEnchantmentBookTypesOnlyMaxLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;")
    )
    private static Stream<Holder.Reference<Enchantment>> antarchy$addBooksInOrder(HolderLookup<Enchantment> lookup, CreativeModeTab.Output output) {
        lookup.listElements()
                .filter(CreativeModeTabsEnchantmentOrderMixin::isAntarchyEnchantment)
                .sorted(Comparator.comparingInt(CreativeModeTabsEnchantmentOrderMixin::priority))
                .forEach(holder -> {
                    for (int level = 1; level <= holder.value().getMaxLevel(); level++) {
                        output.accept(AntarchyEnchantments.book(holder, level));
                    }
                });
        return antarchy$otherBooks(lookup);
    }

    @Redirect(
            method = "generateEnchantmentBookTypesAllLevels",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;")
    )
    private static Stream<Holder.Reference<Enchantment>> antarchy$otherBooks(HolderLookup<Enchantment> lookup) {
        return lookup.listElements().filter(holder -> !isAntarchyEnchantment(holder));
    }

    private static boolean isAntarchyEnchantment(Holder.Reference<Enchantment> holder) {
        return holder.is(AntarchyEnchantments.FEATHER_RISING) || holder.is(AntarchyEnchantments.CHRONOSPHERE)
                || holder.is(AntarchyEnchantments.IMPLANT);
    }

    private static int priority(Holder.Reference<Enchantment> holder) {
        return holder.is(AntarchyEnchantments.FEATHER_RISING) ? 0 : holder.is(AntarchyEnchantments.CHRONOSPHERE) ? 1 : 2;
    }
}
