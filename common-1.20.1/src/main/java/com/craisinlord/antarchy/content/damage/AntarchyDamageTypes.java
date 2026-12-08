package com.craisinlord.antarchy.content.damage;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class AntarchyDamageTypes {
    public static final ResourceKey<DamageType> KRAKEN_MAULING =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("kraken_mauling")
            );

    public static final ResourceKey<DamageType> KRAKEN_LIGHTNING =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("kraken_lightning")
            );

    public static final ResourceKey<DamageType> BED_BUG_BITE =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("bed_bug_bite")
            );

    public static final ResourceKey<DamageType> NIGHTMARE_MAULING =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("nightmare_mauling")
            );

    public static final ResourceKey<DamageType> BASILISK_BITE =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("basilisk_bite")
            );

    public static final ResourceKey<DamageType> EMPEROR_SCORPION_STING =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("emperor_scorpion_sting")
            );

    public static final ResourceKey<DamageType> FLYTRAP_MAULING =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("flytrap_mauling")
            );

    public static final ResourceKey<DamageType> FLYTRAP_SWALLOW =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("flytrap_swallow")
            );

    public static final ResourceKey<DamageType> CORNEA_STALK_PRICK =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("cornea_stalk_prick")
            );

    public static final ResourceKey<DamageType> TORETERROR_SPIN =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("toreterror_spin")
            );

    public static final ResourceKey<DamageType> TORETERROR_JUMP =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("toreterror_jump")
            );

    public static final ResourceKey<DamageType> WATER_SOAKED =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("water_soaked")
            );

    public static final ResourceKey<DamageType> RPO_LAUNCHER_BLAST =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("rpo_launcher_blast")
            );

    public static final ResourceKey<DamageType> ANVIL_CANNON =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("anvil_cannon")
            );

    public static final ResourceKey<DamageType> SPIT_BUG_DISRESPECT =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("spit_bug_disrespect")
            );

    public static final ResourceKey<DamageType> SPRINGBUG_JUMP =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("springbug_jump")
            );

    public static final ResourceKey<DamageType> HERCULES_BEETLE_OBLITERATION =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("hercules_beetle_obliteration")
            );

    public static final ResourceKey<DamageType> MOON_VACUUM =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Antarchy.id("moon_vacuum")
            );

    private AntarchyDamageTypes() {
    }
}
