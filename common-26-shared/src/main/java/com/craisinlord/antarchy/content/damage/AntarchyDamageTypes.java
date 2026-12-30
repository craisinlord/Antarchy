package com.craisinlord.antarchy.content.damage;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class AntarchyDamageTypes {
    public static final ResourceKey<DamageType> IRRADIATED = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("irradiated"));
    public static final ResourceKey<DamageType> ANTZILLA_SWEEP = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_sweep"));
    public static final ResourceKey<DamageType> ANTZILLA_SLAM = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_slam"));
    public static final ResourceKey<DamageType> ANTZILLA_SHOT = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_shot"));
    public static final ResourceKey<DamageType> ANTZILLA_BIG_SHOT = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_big_shot"));
    public static final ResourceKey<DamageType> ANTZILLA_CHARGE = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_charge"));
    public static final ResourceKey<DamageType> ANTZILLA_GRAB_SLAM = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_grab_slam"));
    public static final ResourceKey<DamageType> ANTZILLA_SWAT = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_swat"));
    public static final ResourceKey<DamageType> ANTZILLA_METEOR = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_meteor"));
    public static final ResourceKey<DamageType> ANTZILLA_ACID = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_acid"));
    public static final ResourceKey<DamageType> ANTZILLA_STOMP = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_stomp"));
    public static final ResourceKey<DamageType> ANTZILLA_RING = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_ring"));
    public static final ResourceKey<DamageType> ANTZILLA_BELLY = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_belly"));
    public static final ResourceKey<DamageType> ANTZILLA_EMERGE = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_emerge"));
    public static final ResourceKey<DamageType> ANTZILLA_LASER = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_laser"));
    public static final ResourceKey<DamageType> ANTZILLA_MELTDOWN = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_meltdown"));
    public static final ResourceKey<DamageType> ANTZILLA_PULSE = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_pulse"));
    public static final ResourceKey<DamageType> ANTZILLA_SWARM_BITE = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antzilla_swarm_bite"));
    public static final ResourceKey<DamageType> BIG_ANTONIA_SPLASH = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("big_antonia_splash"));
    public static final ResourceKey<DamageType> BRUTALFLY_SLAM = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("brutalfly_slam"));
    public static final ResourceKey<DamageType> BRUTALFLY_POISON = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("brutalfly_poison"));
    public static final ResourceKey<DamageType> BRUTALFLY_POLLEN = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("brutalfly_pollen"));
    public static final ResourceKey<DamageType> BRUTALFLY_RAZOR = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("brutalfly_razor"));
    public static final ResourceKey<DamageType> BRUTALFLY_GRAB = ResourceKey.create(Registries.DAMAGE_TYPE, Antarchy.id("brutalfly_grab"));

    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, @Nullable Entity attacker) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), attacker);
    }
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
