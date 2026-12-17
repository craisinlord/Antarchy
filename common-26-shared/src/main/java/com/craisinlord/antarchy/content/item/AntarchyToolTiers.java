package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.config.AntarchySettings;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ToolMaterial;

public final class AntarchyToolTiers {
    public static final ToolMaterial ULTIMATE = SimpleToolTier.of(
            3072,
            10.5F,
            0.0F,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            AntarchySettings.ultimateToolEnchantability(),
            AntarchyRepairTags.ULTIMATE
    );
    public static final ToolMaterial BLOOD_CRYSTAL_KATANA = SimpleToolTier.of(
            1200,
            8.0F,
            0.0F,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
            18,
            AntarchyRepairTags.BLOOD_CRYSTAL
    );
    public static final ToolMaterial ATTITUDE_ADJUSTER = SimpleToolTier.of(
            3072,
            7.0F,
            0.0F,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            18,
            AntarchyRepairTags.ATTITUDE_ADJUSTER
    );

    public static final ToolMaterial ROYAL_GUARDIAN = SimpleToolTier.of(
            AntarchySettings.royalWeaponDurability(),
            12.0F,
            0.0F,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            AntarchySettings.royalWeaponEnchantability(),
            AntarchyRepairTags.ROYAL_GUARDIAN
    );

    public static final ToolMaterial ROYAL_ASSAILANT = SimpleToolTier.of(
            AntarchySettings.royalWeaponDurability(),
            12.0F,
            0.0F,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            AntarchySettings.royalWeaponEnchantability(),
            AntarchyRepairTags.ROYAL_ASSAILANT
    );

    public static final ToolMaterial ANTZILLA = SimpleToolTier.of(
            AntarchySettings.royalWeaponDurability(),
            12.0F,
            0.0F,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            AntarchySettings.royalWeaponEnchantability(),
            AntarchyRepairTags.ANTZILLA
    );

    private AntarchyToolTiers() {
    }
}
