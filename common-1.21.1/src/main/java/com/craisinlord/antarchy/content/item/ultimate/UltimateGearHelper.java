package com.craisinlord.antarchy.content.item.ultimate;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class UltimateGearHelper {
    public static final String ULTIMATE_BOW_ARROW_TAG = Antarchy.MODID + ".ultimate_bow_arrow";
    public static final String ULTIMATE_CROSSBOW_PROJECTILE_TAG = Antarchy.MODID + ".ultimate_crossbow_projectile";
    private static final List<ResourceKey<Enchantment>> ARMOR_ENCHANTMENTS = List.of(
            Enchantments.PROTECTION,
            Enchantments.FIRE_PROTECTION,
            Enchantments.PROJECTILE_PROTECTION,
            Enchantments.BLAST_PROTECTION
    );
    private static final List<ResourceKey<Enchantment>> BOW_ENCHANTMENTS = List.of(Enchantments.FLAME);

    private UltimateGearHelper() {
    }

    public static ItemStack createUltimateArmorStack(Item item, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(item);
        ensureUltimateArmorEnchantments(stack, registries);
        return stack;
    }

    public static ItemStack createUltimateBowStack(Item item, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(item);
        ensureUltimateBowEnchantments(stack, registries);
        return stack;
    }

    public static void ensureUltimateArmorEnchantments(ItemStack stack, HolderLookup.Provider registries) {
        if (!AntarchySettings.ultimateArmorComesEnchanted()) {
            return;
        }
        if (hasEnchantmentLevels(stack, registries, 5, ARMOR_ENCHANTMENTS)) {
            return;
        }
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(stack.getEnchantments());
        setEnchantmentLevel(enchantments, registries, Enchantments.PROTECTION, 5);
        setEnchantmentLevel(enchantments, registries, Enchantments.FIRE_PROTECTION, 5);
        setEnchantmentLevel(enchantments, registries, Enchantments.PROJECTILE_PROTECTION, 5);
        setEnchantmentLevel(enchantments, registries, Enchantments.BLAST_PROTECTION, 5);
        EnchantmentHelper.setEnchantments(stack, enchantments.toImmutable().withTooltip(true));
    }

    public static void ensureUltimateBowEnchantments(ItemStack stack, HolderLookup.Provider registries) {
        if (!AntarchySettings.ultimateBowComesEnchantedWithFlame()) {
            return;
        }

        if (hasEnchantmentLevels(stack, registries, 1, BOW_ENCHANTMENTS)) {
            return;
        }
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(stack.getEnchantments());
        setEnchantmentLevel(enchantments, registries, Enchantments.FLAME, 1);
        EnchantmentHelper.setEnchantments(stack, enchantments.toImmutable().withTooltip(true));
    }

    private static boolean hasEnchantmentLevels(
            ItemStack stack,
            HolderLookup.Provider registries,
            int level,
            List<ResourceKey<Enchantment>> enchantmentKeys
    ) {
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments enchantments = stack.getEnchantments();
        for (ResourceKey<Enchantment> enchantmentKey : enchantmentKeys) {
            if (enchantments.getLevel(lookup.getOrThrow(enchantmentKey)) < level) {
                return false;
            }
        }
        return true;
    }

    private static void setEnchantmentLevel(
            ItemEnchantments.Mutable enchantments,
            HolderLookup.Provider registries,
            ResourceKey<Enchantment> enchantmentKey,
            int level
    ) {
        var enchantment = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantmentKey);
        if (enchantments.getLevel(enchantment) < level) {
            enchantments.set(enchantment, level);
        }
    }

    public static void tagUltimateBowArrow(AbstractArrow arrow) {
        arrow.addTag(ULTIMATE_BOW_ARROW_TAG);
    }

    public static boolean isUltimateBowArrow(Entity entity) {
        return entity != null && entity.getTags().contains(ULTIMATE_BOW_ARROW_TAG);
    }

    public static void tagUltimateCrossbowProjectile(Entity projectile) {
        projectile.addTag(ULTIMATE_CROSSBOW_PROJECTILE_TAG);
    }

    public static boolean isUltimateCrossbowProjectile(Entity entity) {
        return entity != null && entity.getTags().contains(ULTIMATE_CROSSBOW_PROJECTILE_TAG);
    }
}
