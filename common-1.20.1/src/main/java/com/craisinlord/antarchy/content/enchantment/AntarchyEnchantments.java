package com.craisinlord.antarchy.content.enchantment;

import com.craisinlord.antarchy.Antarchy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public final class AntarchyEnchantments {
    public static final ResourceKey<Enchantment> FEATHER_RISING = key("feather_rising");
    public static final ResourceKey<Enchantment> CHRONOSPHERE = key("chronosphere");
    public static final ResourceKey<Enchantment> IMPLANT = key("implant");
    public static final String IMPLANT_ARROW = "AntarchyImplant";
    private static Supplier<? extends Enchantment> featherRising = () -> null;
    private static Supplier<? extends Enchantment> chronosphere = () -> null;
    private static Supplier<? extends Enchantment> implant = () -> null;

    private AntarchyEnchantments() {
    }

    public static void bind(Supplier<? extends Enchantment> feather, Supplier<? extends Enchantment> chrono,
            Supplier<? extends Enchantment> egg) {
        featherRising = feather;
        chronosphere = chrono;
        implant = egg;
    }

    public static Enchantment featherRising() {
        return featherRising.get();
    }

    public static Enchantment chronosphere() {
        return chronosphere.get();
    }

    public static int featherRisingLevel(LivingEntity entity) {
        return level(entity, EquipmentSlot.FEET, featherRising());
    }

    public static int chronosphereLevel(LivingEntity entity) {
        return level(entity, EquipmentSlot.CHEST, chronosphere());
    }

    public static boolean hasImplant(LivingEntity shooter) {
        Enchantment enchantment = implant.get();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = shooter.getItemInHand(hand);
            if (enchantment != null && held.getItem() instanceof ProjectileWeaponItem) {
                return EnchantmentHelper.getItemEnchantmentLevel(enchantment, held) > 0;
            }
        }
        return false;
    }

    public static ItemStack book(Holder<Enchantment> enchantment, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment.value(), level));
    }

    public static int level(LivingEntity entity, EquipmentSlot slot, Enchantment enchantment) {
        return enchantment == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(enchantment, entity.getItemBySlot(slot));
    }

    public static void ensure(ItemStack stack, Enchantment enchantment, int level) {
        if (enchantment == null) {
            return;
        }
        Map<Enchantment, Integer> enchantments = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(stack));
        if (enchantments.getOrDefault(enchantment, 0) < level) {
            enchantments.put(enchantment, level);
            EnchantmentHelper.setEnchantments(enchantments, stack);
        }
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, Antarchy.id(path));
    }
}
