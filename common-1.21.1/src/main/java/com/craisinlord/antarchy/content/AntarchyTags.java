package com.craisinlord.antarchy.content;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.time.TimeDilationTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.Fluid;

public final class AntarchyTags {
    private AntarchyTags() {
    }

    public static final class Blocks {
        public static final TagKey<Block> DUPLICATOR_TREE_BLACKLIST = TagKey.create(Registries.BLOCK, Antarchy.id("duplicator_tree_blacklist"));
        public static final TagKey<Block> GRAVITY_GUN_BLACKLIST = TagKey.create(Registries.BLOCK, Antarchy.id("gravity_gun_blacklist"));
        public static final TagKey<Block> QUEEN_GRABBABLE_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("queen_grabbable_blocks"));
        public static final TagKey<Block> DREAM_FIRE_BASE_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("dream_fire_base_blocks"));
        public static final TagKey<Block> POTENT_NYXITE_ACTIVATION_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("potent_nyxite_activation_blocks"));
        public static final TagKey<Block> CORNEA_STALK_PLANTABLE = TagKey.create(Registries.BLOCK, Antarchy.id("cornea_stalk_plantable"));
        public static final TagKey<Block> MOLEVORE_BREAKABLE_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("molevore_breakable_blocks"));
        public static final TagKey<Block> NIGHTMARE_BREAKABLE = TagKey.create(Registries.BLOCK, Antarchy.id("nightmare_breakable"));
        public static final TagKey<Block> MOLEVORE_SEE_THROUGH_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("molevore_see_through_blocks"));
        public static final TagKey<Block> TERMITE_FOODS = TagKey.create(Registries.BLOCK, Antarchy.id("termite_foods"));
        public static final TagKey<Block> UMBRAL_MOSS_REPLACEABLE = TagKey.create(Registries.BLOCK, Antarchy.id("umbral_moss_replaceable"));
        public static final TagKey<Block> BLUSH_MOSS_REPLACEABLE = TagKey.create(Registries.BLOCK, Antarchy.id("blush_moss_replaceable"));
        public static final TagKey<Block> BIOWART_REPLACEABLE = TagKey.create(Registries.BLOCK, Antarchy.id("biowart_replaceable"));
        public static final TagKey<Block> BIOWART_TENDRILS_PLANTABLE = TagKey.create(Registries.BLOCK, Antarchy.id("biowart_tendrils_plantable"));
        public static final TagKey<Block> HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("hercules_beetle_charge_immune_blocks"));
        public static final TagKey<Block> ELYTHIA_PORTAL_FRAMES = TagKey.create(Registries.BLOCK, Antarchy.id("elythia_portal_frames"));
        public static final TagKey<Block> THORAXIS_PORTAL_FRAMES = TagKey.create(Registries.BLOCK, Antarchy.id("thoraxis_portal_frames"));
        public static final TagKey<Block> CAVARYN_PORTAL_FRAMES = TagKey.create(Registries.BLOCK, Antarchy.id("cavaryn_portal_frames"));
        public static final TagKey<Block> RAINBOW_PORTAL_FRAMES = TagKey.create(Registries.BLOCK, Antarchy.id("rainbow_portal_frames"));
        public static final TagKey<Block> ROLLY_CAVERN_CARVEABLE = TagKey.create(Registries.BLOCK, Antarchy.id("rolly_cavern_carveable"));
        public static final TagKey<Block> BLUESTONE_COMPONENTS = TagKey.create(Registries.BLOCK, Antarchy.id("bluestone_components"));
        public static final TagKey<Block> BLUESTONE_CONNECTABLE = TagKey.create(Registries.BLOCK, Antarchy.id("bluestone_connectable"));
        public static final TagKey<Block> ANTIMETAL_INVERSION_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("antimetal_inversion_blocks"));
        public static final TagKey<Block> TIGER_EYE_CAMOUFLAGE_BLACKLIST = TagKey.create(Registries.BLOCK, Antarchy.id("tiger_eye_camouflage_blacklist"));
        public static final TagKey<Block> LUCID_ANCHOR_BASE_BLOCKS = TagKey.create(Registries.BLOCK, Antarchy.id("lucid_anchor_base_blocks"));
        public static final TagKey<Block> NYXIUM = TagKey.create(Registries.BLOCK, Antarchy.id("nyxium"));

        private Blocks() {
        }
    }

    public static final class DamageType {
        public static final TagKey<net.minecraft.world.damagesource.DamageType> BYPASSES_BLOODGLASS =
                TagKey.create(Registries.DAMAGE_TYPE, Antarchy.id("bypasses_bloodglass"));
        public static final TagKey<net.minecraft.world.damagesource.DamageType> ANTARCHY_MAGIC_BURST =
                TagKey.create(Registries.DAMAGE_TYPE, Antarchy.id("antarchy_magic_burst"));

        private DamageType() {
        }
    }

    public static final class Entities {
        public static final TagKey<EntityType<?>> FOSSIL_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("fossil_blacklist"));
        public static final TagKey<EntityType<?>> BROOD_WOMB_NATIVES = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("brood_womb_natives"));
        public static final TagKey<EntityType<?>> BASILISK_PREY = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("basilisk_prey"));
        public static final TagKey<EntityType<?>> SPELL_RESISTANT_BOSS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("spell_resistant_boss"));
        public static final TagKey<EntityType<?>> GLOWING_BOSS_DROPS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("glowing_boss_drops"));
        public static final TagKey<EntityType<?>> DREAM_SAND_LOW_GRAVITY_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("dream_sand_low_gravity_blacklist"));
        public static final TagKey<EntityType<?>> GRAVITY_GUN_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("gravity_gun_blacklist"));
        public static final TagKey<EntityType<?>> INVERTED_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("inverted_immune"));
        public static final TagKey<EntityType<?>> LUCID_BOLT_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("lucid_bolt_immune"));
        public static final TagKey<EntityType<?>> WIND_VORTEX_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("wind_vortex_immune"));
        public static final TagKey<EntityType<?>> DUCT_TAPE_STICK_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("duct_tape_stick_blacklist"));
        public static final TagKey<EntityType<?>> NIGHTMARE_NO_ATTACK = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("nightmare_no_attack"));
        public static final TagKey<EntityType<?>> SIZE_CHANGING_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("size_changing_immune"));
        public static final TagKey<EntityType<?>> CRITTER_CAGE_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("critter_cage_blacklist"));
        public static final TagKey<EntityType<?>> STATUE_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("statue_blacklist"));
        public static final TagKey<EntityType<?>> PARALYSIS_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("paralysis_immune"));
        public static final TagKey<EntityType<?>> UNDERSIDE_CEILING_SPAWNERS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("underside_ceiling_spawners"));
        public static final TagKey<EntityType<?>> UNDERSIDE_CEILING_SHORT_GAP = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("underside_ceiling_short_gap"));
        public static final TagKey<EntityType<?>> HUSHWEED_TARGETS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("hushweed_targets"));
        public static final TagKey<EntityType<?>> FLYTRAP_PREY = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("flytrap_prey"));
        public static final TagKey<EntityType<?>> STINKY_REPELLED_HOSTILES = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("stinky_repelled_hostiles"));
        public static final TagKey<EntityType<?>> SCORPION_WHIP_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("scorpion_whip_immune"));
        public static final TagKey<EntityType<?>> SCORPION_WHIP_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("scorpion_whip_blacklist"));
        public static final TagKey<EntityType<?>> TIGER_EYE_DETECTION_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("tiger_eye_detection_immune"));
        public static final TagKey<EntityType<?>> LUCID_ANCHOR_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("lucid_anchor_immune"));
        public static final TagKey<EntityType<?>> DIMENSIONAL_TEAR_COMMON_SPAWNS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("dimensional_tear_common_spawns"));
        public static final TagKey<EntityType<?>> DIMENSIONAL_TEAR_RARE_SPAWNS = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("dimensional_tear_rare_spawns"));
        public static final TagKey<EntityType<?>> TIME_DILATION_IMMUNE = TimeDilationTags.TIME_DILATION_IMMUNE;
        public static final TagKey<EntityType<?>> QUEEN_DOES_NOT_ATTACK = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("queen_does_not_attack"));
        public static final TagKey<EntityType<?>> COMMANDED_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("commanded_blacklist"));
        public static final TagKey<EntityType<?>> DILATED_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, Antarchy.id("dilated_blacklist"));

        private Entities() {
        }
    }

    public static final class SoundEvents {

        public static final TagKey<SoundEvent> DREAD_HALLUCINATION_SOUNDS = TagKey.create(Registries.SOUND_EVENT, Antarchy.id("dread_hallucination_sounds"));

        private SoundEvents() {
        }
    }

    public static final class Items {
        public static final TagKey<Item> MOLE_TRUFFLES = TagKey.create(Registries.ITEM, Antarchy.id("mole_truffles"));
        public static final TagKey<Item> EASTER_BUNNY_SPAWN_EGG_BLACKLIST = TagKey.create(Registries.ITEM, Antarchy.id("easter_bunny_spawn_egg_blacklist"));
        public static final TagKey<Item> BROOD_WOMB_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("brood_womb_food"));
        public static final TagKey<Item> ANTZILLA_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("antzilla_food"));
        public static final TagKey<Item> FOSSILS = TagKey.create(Registries.ITEM, Antarchy.id("fossils"));
        public static final TagKey<Item> DUCT_TAPE_BLACKLIST = TagKey.create(Registries.ITEM, Antarchy.id("duct_tape_blacklist"));
        public static final TagKey<Item> BROWN_ANT_ACTIVATION_ITEMS = TagKey.create(Registries.ITEM, Antarchy.id("brown_ant_activation_items"));
        public static final TagKey<Item> BROWN_ANT_BREEDING_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("brown_ant_breeding_foods"));
        public static final TagKey<Item> MULTISHOT_ENCHANTABLE = TagKey.create(Registries.ITEM, Antarchy.id("multishot_enchantable"));
        public static final TagKey<Item> RED_ANT_ACTIVATION_ITEMS = TagKey.create(Registries.ITEM, Antarchy.id("red_ant_activation_items"));
        public static final TagKey<Item> RED_ANT_BREEDING_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("red_ant_breeding_foods"));
        public static final TagKey<Item> RAINBOW_ANT_ACTIVATION_ITEMS = TagKey.create(Registries.ITEM, Antarchy.id("rainbow_ant_activation_items"));
        public static final TagKey<Item> RAINBOW_ANT_BREEDING_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("rainbow_ant_breeding_foods"));
        public static final TagKey<Item> TERMITE_ACTIVATION_ITEMS = TagKey.create(Registries.ITEM, Antarchy.id("termite_activation_items"));
        public static final TagKey<Item> TERMITE_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("termite_foods"));
        public static final TagKey<Item> TERMITE_BREEDING_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("termite_breeding_foods"));
        public static final TagKey<Item> FLYING_SQUIRREL_NUTS = TagKey.create(Registries.ITEM, Antarchy.id("flying_squirrel_nuts"));
        public static final TagKey<Item> CATERPILLAR_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("caterpillar_foods"));
        public static final TagKey<Item> BUTTERFLY_BREEDING_FOODS = TagKey.create(Registries.ITEM, Antarchy.id("butterfly_breeding_foods"));
        public static final TagKey<Item> REVERIE_DUPLICATION_ITEMS = TagKey.create(Registries.ITEM, Antarchy.id("reverie_duplication_items"));
        public static final TagKey<Item> HERCULES_BEETLE_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("hercules_beetle_food"));
        public static final TagKey<Item> ROYAL_MOUNT_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("royal_mount_food"));
        public static final TagKey<Item> ROLLY_POLLY_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("rolly_polly_food"));
        public static final TagKey<Item> OURANWOOD_DEER_FOOD = TagKey.create(Registries.ITEM, Antarchy.id("ouranwood_deer_food"));
        public static final TagKey<Item> GLIMMER_AUGMENT_APPLE_COW = TagKey.create(Registries.ITEM, Antarchy.id("glimmer_augment_apple_cow"));
        public static final TagKey<Item> GLIMMER_AUGMENT_OURANWOOD_DEER = TagKey.create(Registries.ITEM, Antarchy.id("glimmer_augment_ouranwood_deer"));
        public static final TagKey<Item> GLIMMER_AUGMENT_FROG = TagKey.create(Registries.ITEM, Antarchy.id("glimmer_augment_frog"));
        public static final TagKey<Item> GLIMMER_AUGMENT_ANT = TagKey.create(Registries.ITEM, Antarchy.id("glimmer_augment_ant"));
        public static final TagKey<Item> GLIMMER_AUGMENT_ELKA = TagKey.create(Registries.ITEM, Antarchy.id("glimmer_augment_elka"));
        public static final TagKey<Item> HFCS_CANNOT_AMERICANIZE = TagKey.create(Registries.ITEM, Antarchy.id("hfcs_cannot_americanize"));
        public static final TagKey<Item> TIGER_EYE_ARMOR = TagKey.create(Registries.ITEM, Antarchy.id("tigers_eye_armor"));
        public static final TagKey<Item> BIG_BERTHA_INGREDIENT = TagKey.create(Registries.ITEM, Antarchy.id("big_bertha_ingredient"));
        public static final TagKey<Item> ANVIL_CANNON_AMMO = TagKey.create(Registries.ITEM, Antarchy.id("anvil_cannon_ammo"));

        private Items() {
        }
    }

    public static final class Fluids {
        public static final TagKey<Fluid> LUMEN = TagKey.create(Registries.FLUID, Antarchy.id("lumen"));
        public static final TagKey<Fluid> GIANT_LILY_PAD_SUPPORTING_FLUIDS = TagKey.create(Registries.FLUID, Antarchy.id("giant_lily_pad_supporting_fluids"));
        public static final TagKey<Fluid> ANTIWATER = TagKey.create(Registries.FLUID, Antarchy.id("antiwater"));

        private Fluids() {
        }
    }

    public static final class Biomes {
        public static final TagKey<Biome> MANTIS_SPAWN_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("mantis_spawn_biomes"));
        public static final TagKey<Biome> MANTIS_OVERWORLD_SPAWN_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("mantis_overworld_spawn_biomes"));
        public static final TagKey<Biome> ELYTHIA_FIREFLY_PARTICLE_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("elythia_firefly_particle_biomes"));
        public static final TagKey<Biome> ELYTHIA_GROUND_MIST_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("elythia_ground_mist_biomes"));
        public static final TagKey<Biome> ELYTHIA_TOWERING_CLOUD_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("elythia_towering_cloud_biomes"));
        public static final TagKey<Biome> STRATOSHARK_SKY_SPAWN_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("stratoshark_sky_spawn_biomes"));
        public static final TagKey<Biome> WILD_CORN_SPAWN_BIOMES = TagKey.create(Registries.BIOME, Antarchy.id("wild_corn_spawn_biomes"));
        public static final TagKey<Biome> USES_HORDE_SYSTEM = TagKey.create(Registries.BIOME, Antarchy.id("uses_horde_system"));

        private Biomes() {
        }
    }

    public static final class DimensionTypes {
        public static final TagKey<DimensionType> NO_MANTIS_CLIMB = TagKey.create(Registries.DIMENSION_TYPE, Antarchy.id("no_mantis_climb"));

        private DimensionTypes() {
        }
    }

    public static final class Structures {
        public static final TagKey<Structure> PORTAL_GUN_BLOCKED = TagKey.create(Registries.STRUCTURE, Antarchy.id("portal_gun_blocked"));
        public static final TagKey<Structure> ULTIMATE_DUNGEONS = TagKey.create(Registries.STRUCTURE, Antarchy.id("ultimate_dungeons"));

        private Structures() {
        }
    }
}
