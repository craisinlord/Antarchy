package com.craisinlord.antarchy.config;

import static com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section.MISC;
import static com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section.MOBS;
import static com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section.TOOLS;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import com.craisinlord.antarchy.config.ConfigOption.BooleanOption;
import com.craisinlord.antarchy.config.ConfigOption.DoubleOption;
import com.craisinlord.antarchy.config.ConfigOption.FloatOption;
import com.craisinlord.antarchy.config.ConfigOption.IntOption;
import com.craisinlord.antarchy.config.ConfigOption.StringOption;
import java.util.ArrayList;
import java.util.List;

public final class AntarchyOptions {
    private static final String[] NO_COMMENT = new String[0];
    private static final List<ConfigOption<?>> ALL = new ArrayList<>();

    private static final Group MOBS_ROOT = mobs("");
    public static final BooleanOption ANTS_STEAL_FROM_CHESTS = MOBS_ROOT.define("antsStealFromChests", "antsStealFromChests", true,
            "Whether ants will steal edible items from nearby chest inventories.");

    private static final Group BROWN_ANT = mobs("brownAnt");
    public static final BooleanOption BROWN_ANT_REQUIRES_REAGENT = BROWN_ANT.define("brownAntRequiresReagent", "requiresReagent", false,
            "If true, brown ants must be activated once with a reagent before they teleport.",
            "Reagent tag:        data/antarchy/tags/item/brown_ant_activation_items.json",
            "Breeding foods tag: data/antarchy/tags/item/brown_ant_breeding_foods.json");
    public static final BooleanOption BROWN_ANT_RIGHT_CLICK_DIMENSION = BROWN_ANT.define("brownAntRightClickDimension", "rightClickDimension", true,
            "If false, right-clicking brown ants will never teleport players.");
    public static final DoubleOption BROWN_ANT_HEALTH = BROWN_ANT.defineInRange("brownAntHealth", "health", 5.0D, 0.1D, 1024.0D, "Base max health.");
    public static final DoubleOption BROWN_ANT_MOVEMENT_SPEED = BROWN_ANT.defineInRange("brownAntMovementSpeed", "movementSpeed", 0.28D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption BROWN_ANT_ATTACK_DAMAGE = BROWN_ANT.defineInRange("brownAntAttackDamage", "attackDamage", 1.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final StringOption BROWN_ANT_DESTINATION_DIMENSION = BROWN_ANT.defineId("brownAntDestinationDimension", "destinationDimension", "antarchy:elythia",
            "Dimension id brown ants teleport players to.");

    private static final Group RED_ANT = mobs("redAnt");
    public static final BooleanOption RED_ANT_REQUIRES_REAGENT = RED_ANT.define("redAntRequiresReagent", "requiresReagent", false,
            "If true, red ants must be activated once with a reagent before they teleport.",
            "Reagent tag:        data/antarchy/tags/item/red_ant_activation_items.json",
            "Breeding foods tag: data/antarchy/tags/item/red_ant_breeding_foods.json");
    public static final BooleanOption RED_ANT_RIGHT_CLICK_DIMENSION = RED_ANT.define("redAntRightClickDimension", "rightClickDimension", true,
            "If false, right-clicking red ants will never teleport players.");
    public static final DoubleOption RED_ANT_HEALTH = RED_ANT.defineInRange("redAntHealth", "health", 5.0D, 0.1D, 1024.0D, "Base max health.");
    public static final DoubleOption RED_ANT_MOVEMENT_SPEED = RED_ANT.defineInRange("redAntMovementSpeed", "movementSpeed", 0.30D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption RED_ANT_ATTACK_DAMAGE = RED_ANT.defineInRange("redAntAttackDamage", "attackDamage", 3.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final StringOption RED_ANT_DESTINATION_DIMENSION = RED_ANT.defineId("redAntDestinationDimension", "destinationDimension", "antarchy:thoraxis",
            "Dimension id red ants teleport players to.");

    private static final Group RAINBOW_ANT = mobs("rainbowAnt");
    public static final BooleanOption RAINBOW_ANT_REQUIRES_REAGENT = RAINBOW_ANT.define("rainbowAntRequiresReagent", "requiresReagent", true,
            "If true, rainbow ants must be activated with a reagent before opening an Infinity destination.",
            "Reagent tag:        data/antarchy/tags/item/rainbow_ant_activation_items.json",
            "Breeding foods tag: data/antarchy/tags/item/rainbow_ant_breeding_foods.json");
    public static final BooleanOption RAINBOW_ANT_RIGHT_CLICK_DIMENSION = RAINBOW_ANT.define("rainbowAntRightClickDimension", "rightClickDimension", true,
            "If false, right-clicking rainbow ants will never teleport players.");
    public static final DoubleOption RAINBOW_ANT_HEALTH = RAINBOW_ANT.defineInRange("rainbowAntHealth", "health", 5.0D, 0.1D, 1024.0D, "Base max health.");
    public static final DoubleOption RAINBOW_ANT_MOVEMENT_SPEED = RAINBOW_ANT.defineInRange("rainbowAntMovementSpeed", "movementSpeed", 0.28D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption RAINBOW_ANT_ATTACK_DAMAGE = RAINBOW_ANT.defineInRange("rainbowAntAttackDamage", "attackDamage", 1.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final StringOption RAINBOW_ANT_NON_INFINITY_FALLBACK_DIMENSION = RAINBOW_ANT.defineId("rainbowAntNonInfinityFallbackDimension", "nonInfinityFallbackDimension", "antarchy:elythia",
            "Dimension used by rainbow ants when Infinity behavior is disabled.");

    private static final Group TERMITE = mobs("termite");
    public static final BooleanOption TERMITE_REQUIRES_REAGENT = TERMITE.define("termiteRequiresReagent", "requiresReagent", false,
            "If true, termites must be activated once with a reagent before they teleport.",
            "Reagent tag:        data/antarchy/tags/item/termite_activation_items.json",
            "Breeding foods tag: data/antarchy/tags/item/termite_breeding_foods.json");
    public static final BooleanOption TERMITE_RIGHT_CLICK_DIMENSION = TERMITE.define("termiteRightClickDimension", "rightClickDimension", true,
            "If false, right-clicking termites will never teleport players.");
    public static final DoubleOption TERMITE_HEALTH = TERMITE.defineInRange("termiteHealth", "health", 5.0D, 0.1D, 1024.0D, "Base max health.");
    public static final DoubleOption TERMITE_MOVEMENT_SPEED = TERMITE.defineInRange("termiteMovementSpeed", "movementSpeed", 0.28D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption TERMITE_ATTACK_DAMAGE = TERMITE.defineInRange("termiteAttackDamage", "attackDamage", 1.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final StringOption TERMITE_DESTINATION_DIMENSION = TERMITE.defineId("termiteDestinationDimension", "destinationDimension", "antarchy:cavaryn",
            "Dimension id termites teleport players to.");

    private static final Group EASTER_BUNNY = mobs("easterBunny");
    public static final BooleanOption EASTER_BUNNY_ENABLED = EASTER_BUNNY.define("easterBunnyEnabled", "enabled", true,
            "If false, Easter Bunnies stop laying spawn eggs.",
            "Blacklist tag: data/antarchy/tags/item/easter_bunny_spawn_egg_blacklist.json");
    public static final IntOption EASTER_BUNNY_NATURAL_SPAWN_CHANCE_PERCENT = EASTER_BUNNY.defineInRange("easterBunnyNaturalSpawnChancePercent", "naturalSpawnChancePercent", 1, 0, 100,
            "Percent chance a naturally spawned rabbit is replaced by an Easter Bunny.",
            "Only applies to natural and chunk-generation spawns. Easter Bunnies cannot be bred.").when(AntarchyConfigVersion.EASTER_BUNNY_NATURAL_SPAWNS);
    public static final IntOption EASTER_BUNNY_MIN_LAY_COOLDOWN_SECONDS = EASTER_BUNNY.defineInRange("easterBunnyMinLayCooldownSeconds", "minLayCooldownSeconds", 180, 1, 86400,
            "Minimum seconds between spawn eggs laid by an adult Easter Bunny.").tomlOnly();
    public static final IntOption EASTER_BUNNY_MAX_LAY_COOLDOWN_SECONDS = EASTER_BUNNY.defineInRange("easterBunnyMaxLayCooldownSeconds", "maxLayCooldownSeconds", 360, 1, 86400,
            "Maximum seconds between spawn eggs laid by an adult Easter Bunny. Values below the minimum use the minimum.").tomlOnly();

    private static final Group WASP = mobs("wasp");
    public static final DoubleOption WASP_HEALTH = WASP.defineInRange("waspHealth", "health", 16.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption WASP_ATTACK_DAMAGE = WASP.defineInRange("waspAttackDamage", "attackDamage", 4.0D, 0.0D, 1024.0D, "Base attack damage.");
    public static final DoubleOption WASP_MOVEMENT_SPEED = WASP.defineInRange("waspMovementSpeed", "movementSpeed", 0.39D, 0.0D, 10.0D,
            "Base wasp speed used for both flying and movement. Vanilla bee default is 0.3, so 0.39 is 30% faster.");

    private static final Group BOMBER = mobs("bomber");
    public static final DoubleOption BOMBER_HEALTH = BOMBER.defineInRange("bomberHealth", "health", 15.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(10.0D);
    public static final DoubleOption BOMBER_ATTACK_DAMAGE = BOMBER.defineInRange("bomberAttackDamage", "attackDamage", 4.0D, 0.0D, 1024.0D,
            "Direct damage dealt on contact before detonation.");
    public static final DoubleOption BOMBER_EXPLOSION_DAMAGE = BOMBER.defineInRange("bomberExplosionDamage", "explosionDamage", 8.0D, 0.0D, 1024.0D,
            "Extra damage dealt at the center of the explosion.");
    public static final DoubleOption BOMBER_EXPLOSION_RADIUS = BOMBER.defineInRange("bomberExplosionRadius", "explosionRadius", 4.0D, 0.0D, 128.0D,
            "Explosion radius when a bomber detonates. TNT uses 4.0.");

    private static final Group SPRINGBUG = mobs("springbug");
    public static final DoubleOption SPRINGBUG_HEALTH = SPRINGBUG.defineInRange("springbugHealth", "health", 100.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption SPRINGBUG_POUNCE_DAMAGE = SPRINGBUG.defineInRange("springbugPounceDamage", "pounceDamage", 12.0D, 0.0D, 1024.0D,
            "Damage dealt on a successful pounce latch.").tomlDefault(2.0D);
    public static final DoubleOption SPRINGBUG_CAMOUFLAGE_ALPHA = SPRINGBUG.defineInRange("springbugCamouflageAlpha", "camouflageAlpha", 0.18D, 0.01D, 1.0D,
            "Renderer alpha while camouflaged.");

    private static final Group EMPEROR_SCORPION = mobs("emperorScorpion");
    public static final DoubleOption EMPEROR_SCORPION_HEALTH = EMPEROR_SCORPION.defineInRange("emperorScorpionHealth", "health", 420.0D, 1.0D, 32768.0D,
            "Base max health.");
    public static final DoubleOption EMPEROR_SCORPION_ATTACK_DAMAGE = EMPEROR_SCORPION.defineInRange("emperorScorpionAttackDamage", "attackDamage", 28.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption EMPEROR_SCORPION_MOVEMENT_SPEED = EMPEROR_SCORPION.defineInRange("emperorScorpionMovementSpeed", "movementSpeed", 0.384D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption EMPEROR_SCORPION_ARMOR = EMPEROR_SCORPION.defineInRange("emperorScorpionArmor", "armor", 22.0D, 0.0D, 1024.0D,
            "Base armor value.");
    public static final DoubleOption EMPEROR_SCORPION_KNOCKBACK_RESISTANCE = EMPEROR_SCORPION.defineInRange("emperorScorpionKnockbackResistance", "knockbackResistance", 0.8D, 0.0D, 1.0D,
            "Base knockback resistance.");
    public static final DoubleOption EMPEROR_SCORPION_FOLLOW_RANGE = EMPEROR_SCORPION.defineInRange("emperorScorpionFollowRange", "followRange", 80.0D, 1.0D, 256.0D,
            "Base follow range.");
    public static final IntOption EMPEROR_SCORPION_XP_REWARD = EMPEROR_SCORPION.defineInRange("emperorScorpionXpReward", "xpReward", 25, 0, 100000,
            "Base experience reward.");
    public static final IntOption EMPEROR_SCORPION_CLAW_ANIM_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionClawAnimTicks", "clawAnimTicks", 23, 1, 400,
            "Ticks for the claw attack animation window.");
    public static final IntOption EMPEROR_SCORPION_CLAW_HIT_TICK = EMPEROR_SCORPION.defineInRange("emperorScorpionClawHitTick", "clawHitTick", 6, 0, 400,
            "Ticks remaining in the claw animation when damage is applied. Clamped to 1 through clawAnimTicks.");
    public static final IntOption EMPEROR_SCORPION_CLAW_COOLDOWN_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionClawCooldownTicks", "clawCooldownTicks", 28, 0, 2000,
            "Ticks between claw attacks.");
    public static final IntOption EMPEROR_SCORPION_STING_ANIM_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionStingAnimTicks", "stingAnimTicks", 25, 1, 400,
            "Ticks for the sting attack animation window.");
    public static final IntOption EMPEROR_SCORPION_STING_HIT_TICK = EMPEROR_SCORPION.defineInRange("emperorScorpionStingHitTick", "stingHitTick", 9, 0, 400,
            "Ticks remaining in the sting animation when damage is applied. Clamped to 1 through stingAnimTicks.");
    public static final IntOption EMPEROR_SCORPION_STING_COOLDOWN_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionStingCooldownTicks", "stingCooldownTicks", 60, 0, 2000,
            "Ticks between sting attacks.");
    public static final IntOption EMPEROR_SCORPION_POISON_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionPoisonTicks", "poisonTicks", 300, 0, 20000,
            "Ticks the Poison effect from a sting lasts.");
    public static final IntOption EMPEROR_SCORPION_WEAKNESS_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionWeaknessTicks", "weaknessTicks", 120, 0, 20000,
            "Ticks the Weakness effect from a sting lasts.");
    public static final IntOption EMPEROR_SCORPION_SUMMON_INTERVAL_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionSummonIntervalTicks", "summonIntervalTicks", 140, 20, 72000,
            "Ticks between minion scorpion summons while hardened.");
    public static final IntOption EMPEROR_SCORPION_MAX_SUMMONED_SCORPIONS = EMPEROR_SCORPION.defineInRange("emperorScorpionMaxSummonedScorpions", "maxSummonedScorpions", 4, 0, 32,
            "Maximum scorpions summoned per hardening cast.");
    public static final IntOption EMPEROR_SCORPION_MAX_NEARBY_SCORPIONS = EMPEROR_SCORPION.defineInRange("emperorScorpionMaxNearbyScorpions", "maxNearbyScorpions", 4, 0, 32,
            "Maximum owned scorpion minions allowed near this scorpion at once.");
    public static final IntOption EMPEROR_SCORPION_HARDEN_COOLDOWN_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionHardenCooldownTicks", "hardenCooldownTicks", 1200, 0, 200000,
            "Cooldown in ticks before the Emperor Scorpion can harden and summon again.");
    public static final DoubleOption EMPEROR_SCORPION_DAMAGE_RANGE = EMPEROR_SCORPION.defineInRange("emperorScorpionDamageRange", "damageRange", 25.0D, 1.0D, 256.0D,
            "Attacker distance in blocks at which the Emperor Scorpion takes full damage. Damage falls off beyond this and reaches zero at 5/3 of this range.");
    public static final IntOption EMPEROR_SCORPION_MIN_DESPAWN_TICKS = EMPEROR_SCORPION.defineInRange("emperorScorpionMinDespawnTicks", "minDespawnTicks", 6000, 0, 1000000,
            "Minimum ticks after spawning before the Emperor Scorpion can despawn from being far away. It also won't despawn after taking damage until its encounter resets. 6000 ticks = 5 minutes.");
    public static final DoubleOption GLIMMER_EMPEROR_SCORPION_HEALTH_MULTIPLIER = EMPEROR_SCORPION.defineInRange("glimmerEmperorScorpionHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Emperor Scorpion summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_EMPEROR_SCORPION_DAMAGE_MULTIPLIER = EMPEROR_SCORPION.defineInRange("glimmerEmperorScorpionDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Emperor Scorpion's attacks.");
    public static final DoubleOption GLIMMER_EMPEROR_SCORPION_COOLDOWN_MULTIPLIER = EMPEROR_SCORPION.defineInRange("glimmerEmperorScorpionCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer Emperor Scorpion's claw, sting and venom cooldowns (lower = more often). Harden is exempt.");

    private static final Group ANTZILLA = mobs("antzilla").when(AntarchyConfigVersion.ANTZILLA);
    public static final DoubleOption ANTZILLA_HEALTH = ANTZILLA.defineInRange("antzillaHealth", "health", 3000.0D, 1.0D, 100000.0D,
            "Base max health.");
    public static final DoubleOption ANTZILLA_ATTACK_DAMAGE = ANTZILLA.defineInRange("antzillaAttackDamage", "attackDamage", 45.0D, 0.0D, 1024.0D,
            "Base attack damage. Each attack deals a share of this, from a twentieth for acid to triple for the meltdown.");
    public static final DoubleOption ANTZILLA_ARMOR = ANTZILLA.defineInRange("antzillaArmor", "armor", 10.0D, 0.0D, 1024.0D,
            "Base armor value.");
    public static final DoubleOption ANTZILLA_FOLLOW_RANGE = ANTZILLA.defineInRange("antzillaFollowRange", "followRange", 96.0D, 1.0D, 256.0D,
            "Base follow range.");
    public static final IntOption ANTZILLA_XP_REWARD = ANTZILLA.defineInRange("antzillaXpReward", "xpReward", 500, 0, 100000,
            "Experience dropped when he dies.");
    public static final DoubleOption ANTZILLA_DAMAGE_RANGE = ANTZILLA.defineInRange("antzillaDamageRange", "damageRange", 40.0D, 1.0D, 256.0D,
            "Attacker distance in blocks at which Antzilla takes full damage. Damage falls off beyond this and reaches zero at 1.6 times this range.");
    public static final BooleanOption ANTZILLA_BREAKS_BLOCKS = ANTZILLA.define("antzillaBreaksBlocks", "breaksBlocks", true,
            "If true, Antzilla carves his arena out of the ground when he arrives, and his meltdown leaves a crater. Also needs the mobGriefing game rule. If false, summoning him needs an open space.");
    public static final DoubleOption ANTZILLA_HORDE_CHANCE = ANTZILLA.defineInRange("antzillaHordeChance", "hordeChance", 0.02D, 0.0D, 1.0D,
            "Chance that Antzilla answers the last Cavaryn horde in place of its Hercules Beetles.");
    public static final IntOption ANTZILLA_HORDE_TIMEOUT_TICKS = ANTZILLA.defineInRange("antzillaHordeTimeoutTicks", "hordeTimeoutTicks", 12000, 200, 1000000,
            "Ticks a horde Antzilla stays before going back underground. 12000 ticks = 10 minutes.");
    public static final DoubleOption ANTZILLA_SHAKE_SCALE = ANTZILLA.defineInRange("antzillaShakeScale", "shakeScale", 1.0D, 0.0D, 2.0D,
            "Multiplier for how hard his steps and slams shake the camera. 0 turns it off.");
    public static final DoubleOption ANTZILLA_PARTICLE_SCALE = ANTZILLA.defineInRange("antzillaParticleScale", "particleScale", 1.0D, 0.0D, 2.0D,
            "Multiplier for how many particles his attacks make.");
    public static final IntOption ANTZILLA_ARMOR_ANTS_PER_PIECE = ANTZILLA.defineInRange("antzillaArmorAntsPerPiece", "armorAntsPerPiece", 3, 1, 16,
            "How many ants each worn piece of Antzilla armor adds to the wearer's swarm.");
    public static final DoubleOption ANTZILLA_ARMOR_RIDE_SPEED = ANTZILLA.defineInRange("antzillaArmorRideSpeed", "armorRideSpeed", 0.4D, 0.0D, 2.0D,
            "Extra movement speed while riding a full swarm, as a fraction of normal speed. Smaller swarms give less.");
    public static final DoubleOption ANTZILLA_ARMOR_BITE_DAMAGE = ANTZILLA.defineInRange("antzillaArmorBiteDamage", "armorBiteDamage", 2.0D, 0.0D, 100.0D,
            "Damage the swarm deals every half second to a mob it was sent to attack.");
    public static final IntOption ANTZILLA_ARMOR_BRIDGE_TICKS = ANTZILLA.defineInRange("antzillaArmorBridgeTicks", "armorBridgeTicks", 160, 20, 1200,
            "How long an ant bridge holds, in ticks.");

    private static final Group SCORPION = mobs("scorpion");
    public static final DoubleOption SCORPION_HEALTH = SCORPION.defineInRange("scorpionHealth", "health", 30.0D, 0.1D, 32768.0D);
    public static final DoubleOption SCORPION_ATTACK_DAMAGE = SCORPION.defineInRange("scorpionAttackDamage", "attackDamage", 5.0D, 0.0D, 1024.0D);
    public static final DoubleOption SCORPION_MOVEMENT_SPEED = SCORPION.defineInRange("scorpionMovementSpeed", "movementSpeed", 0.29D, 0.0D, 10.0D);
    public static final DoubleOption SCORPION_ARMOR = SCORPION.defineInRange("scorpionArmor", "armor", 2.0D, 0.0D, 1024.0D);
    public static final DoubleOption SCORPION_KNOCKBACK_RESISTANCE = SCORPION.defineInRange("scorpionKnockbackResistance", "knockbackResistance", 0.2D, 0.0D, 1.0D);

    private static final Group KRAKEN = mobs("kraken");
    public static final DoubleOption KRAKEN_HEALTH = KRAKEN.defineInRange("krakenHealth", "health", AntarchyConfigVersion.KRAKEN_HEALTH, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(AntarchyConfigVersion.KRAKEN_HEALTH_TOML);
    public static final DoubleOption KRAKEN_ATTACK_DAMAGE = KRAKEN.defineInRange("krakenAttackDamage", "attackDamage", AntarchyConfigVersion.KRAKEN_ATTACK_DAMAGE, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final BooleanOption KRAKEN_SQUID_SPAWN_ENABLED = KRAKEN.define("krakenSquidSpawnEnabled", "squidSpawnEnabled", true,
            "If true, a player killing a Missile Squid has a 1/100 chance to spawn a single Kraken nearby.");
    public static final BooleanOption KRAKEN_MASS_SPAWN_ENABLED = KRAKEN.define("krakenMassSpawnEnabled", "massSpawnEnabled", true,
            "If true, a player killing a Missile Squid has a 1/500 chance to spawn 10 Krakens. Independent from the single spawn.");
    public static final BooleanOption KRAKEN_REQUIRE_BAD_OMEN_TO_SUMMON = KRAKEN.define("krakenRequireBadOmenToSummon", "requireBadOmenToSummon", true,
            "If true, the killer must have Bad Omen to summon a single Kraken; chance scales with Bad Omen level. Mass spawn is unaffected by level but still requires Bad Omen when this is on.");
    public static final BooleanOption KRAKEN_RITUAL_ENABLED = KRAKEN.define("krakenRitualEnabled", "ritualEnabled", true,
            "If true, using Ink Sacs on a Chiseled Tidestone touching water in an Elythia ocean biome begins the Kraken summoning ritual.");
    public static final IntOption KRAKEN_RITUAL_INK_COST = KRAKEN.defineInRange("krakenRitualInkCost", "ritualInkCost", 8, 1, 64,
            "Ink Sacs consumed from the held stack to begin the Kraken summoning ritual.");
    public static final BooleanOption KRAKEN_WHIRLPOOL_ENABLED = KRAKEN.define("krakenWhirlpoolEnabled", "whirlpoolEnabled", true,
            "If true, the summoning ritual makes the players ride out a three-lap whirlpool before the Kraken comes up. If false, it comes up after a short wait.").when(AntarchyConfigVersion.BOSS_REWORK);
    public static final DoubleOption KRAKEN_FOLLOW_RANGE = KRAKEN.defineInRange("krakenFollowRange", "followRange", 96.0D, 1.0D, 256.0D,
            "How far the Kraken can see/target players.");
    public static final DoubleOption KRAKEN_DAMAGE_RANGE = KRAKEN.defineInRange("krakenDamageRange", "damageRange", 35.0D, 1.0D, 256.0D,
            "Range in blocks a player must be within for the Kraken to be able to take damage. Prevents cheesing it from outside its aggro range.");
    public static final DoubleOption KRAKEN_ARMOR = KRAKEN.defineInRange("krakenArmor", "armor", 8.0D, 0.0D, 1024.0D, "Base armor value.");
    public static final DoubleOption KRAKEN_KNOCKBACK_RESISTANCE = KRAKEN.defineInRange("krakenKnockbackResistance", "knockbackResistance", 0.8D, 0.0D, 1.0D,
            "Base knockback resistance.");
    public static final DoubleOption KRAKEN_MOVEMENT_SPEED = KRAKEN.defineInRange("krakenMovementSpeed", "movementSpeed", 0.24D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption KRAKEN_FLYING_SPEED = KRAKEN.defineInRange("krakenFlyingSpeed", "flyingSpeed", 0.24D, 0.0D, 10.0D, "Base flying speed.");
    public static final DoubleOption KRAKEN_BOSS_BAR_RANGE = KRAKEN.defineInRange("krakenBossBarRange", "bossBarRange", 40.0D, 1.0D, 256.0D,
            "Range in blocks within which the Kraken's boss bar is shown to players.");
    public static final FloatOption KRAKEN_LIGHTNING_DAMAGE_PHASE_ONE = KRAKEN.defineFloat("krakenLightningDamagePhaseOne", "lightningDamagePhaseOne", 6.0D, 0.0D, 1024.0D,
            "Lightning strike damage during phase one.");
    public static final DoubleOption GLIMMER_KRAKEN_HEALTH_MULTIPLIER = KRAKEN.defineInRange("glimmerKrakenHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Kraken summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_KRAKEN_DAMAGE_MULTIPLIER = KRAKEN.defineInRange("glimmerKrakenDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Kraken's attacks.");
    public static final DoubleOption GLIMMER_KRAKEN_COOLDOWN_MULTIPLIER = KRAKEN.defineInRange("glimmerKrakenCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer Kraken's attack, minion and lightning cooldowns (lower = more often).");

    private static final Group ROYAL_BOSSES = mobs("royalBosses");
    public static final DoubleOption KING_HEALTH = ROYAL_BOSSES.defineInRange("kingHealth", "kingHealth", 3400.0D, 1.0D, 32768.0D,
            "Base max health for the King.");
    public static final DoubleOption QUEEN_HEALTH = ROYAL_BOSSES.defineInRange("queenHealth", "queenHealth", 4300.0D, 1.0D, 32768.0D,
            "Base max health for the Queen.");
    public static final DoubleOption KING_ATTACK_DAMAGE = ROYAL_BOSSES.defineInRange("kingAttackDamage", "kingAttackDamage", AntarchyConfigVersion.KING_ATTACK_DAMAGE, 0.0D, 1024.0D,
            "Base attack damage for the King.");
    public static final DoubleOption QUEEN_ATTACK_DAMAGE = ROYAL_BOSSES.defineInRange("queenAttackDamage", "queenAttackDamage", AntarchyConfigVersion.QUEEN_ATTACK_DAMAGE, 0.0D, 1024.0D,
            "Base attack damage for the Queen.");
    public static final DoubleOption ROYAL_BOSS_ARMOR = ROYAL_BOSSES.defineInRange("royalBossArmor", "armor", 20.0D, 0.0D, 1024.0D,
            "Base armor value shared by King and Queen.");
    public static final DoubleOption KING_ARMOR = ROYAL_BOSSES.defineInRange("kingArmor", "kingArmor", 30.0D, 0.0D, 1024.0D);
    public static final DoubleOption ROYAL_BOSS_FOLLOW_RANGE = ROYAL_BOSSES.defineInRange("royalBossFollowRange", "followRange", 128.0D, 1.0D, 256.0D,
            "Target acquisition range shared by King and Queen.");
    public static final DoubleOption ROYAL_BOSS_MOVEMENT_SPEED = ROYAL_BOSSES.defineInRange("royalBossMovementSpeed", "movementSpeed", 0.22D, 0.0D, 10.0D,
            "Base grounded movement speed shared by King and Queen.");
    public static final DoubleOption ROYAL_BOSS_KNOCKBACK_RESISTANCE = ROYAL_BOSSES.defineInRange("royalBossKnockbackResistance", "knockbackResistance", 1.0D, 0.0D, 1.0D,
            "Base knockback resistance shared by King and Queen.");
    public static final DoubleOption ROYAL_BOSS_STEP_HEIGHT = ROYAL_BOSSES.defineInRange("royalBossStepHeight", "stepHeight", 3.0D, 0.0D, 32.0D,
            "Base step height shared by King and Queen.");
    public static final DoubleOption ROYAL_BOSS_MAX_SINGLE_HIT_DAMAGE = ROYAL_BOSSES.defineInRange("royalBossMaxSingleHitDamage", "maxSingleHitDamage", 250.0D, 1.0D, 32768.0D,
            "Maximum damage a single hit can deal to a Royal boss before later anti-burst systems are added.");
    public static final DoubleOption ROYAL_BOSS_HIT_OVERFLOW_RATE = ROYAL_BOSSES.defineInRange("royalBossHitOverflowRate", "hitOverflowRate", 0.25D, 0.0D, 1.0D,
            "Share of damage above maxSingleHitDamage that still lands. 0 makes the cap a hard limit.");
    public static final DoubleOption ROYAL_BOSS_BITE_REACH = ROYAL_BOSSES.defineInRange("royalBossBiteReach", "biteReach", 12.0D, 1.0D, 64.0D,
            "Radius around each head anchor that a King or Queen bite can hit.");
    public static final DoubleOption ROYAL_BOSS_BITE_DAMAGE_MULTIPLIER = ROYAL_BOSSES.defineInRange("royalBossBiteDamageMultiplier", "biteDamageMultiplier", 1.6D, 0.0D, 32.0D,
            "Multiplier applied to base attack damage for King and Queen head bites.");
    public static final IntOption ROYAL_BOSS_BITE_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("royalBossBiteCooldownTicks", "biteCooldownTicks", 45, 1, 1200,
            "Base cooldown in ticks between bites for a single King or Queen head (scaled down at later phases).");
    public static final BooleanOption ROYAL_BOSS_MULTIPLAYER_SCALING_ENABLED = ROYAL_BOSSES.define("royalBossMultiplayerScalingEnabled", "multiplayerScalingEnabled", true);
    public static final IntOption ROYAL_BOSS_SCALING_MAX_PLAYERS = ROYAL_BOSSES.defineInRange("royalBossScalingMaxPlayers", "scalingMaxPlayers", 4, 1, 32);
    public static final DoubleOption ROYAL_BOSS_HEALTH_PER_ADDITIONAL_PLAYER = ROYAL_BOSSES.defineInRange("royalBossHealthPerAdditionalPlayer", "healthPerAdditionalPlayer", 0.35D, 0.0D, 4.0D);
    public static final DoubleOption ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER = ROYAL_BOSSES.defineInRange("royalBossDamagePerAdditionalPlayer", "damagePerAdditionalPlayer", AntarchyConfigVersion.ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER, 0.0D, 2.0D);
    public static final DoubleOption ROYAL_BOUNDARY_RADIUS = ROYAL_BOSSES.defineInRange("royalBoundaryRadius", "royalBoundaryRadius", 192.0D, 32.0D, 1024.0D);
    public static final DoubleOption ROYAL_BOUNDARY_WARNING_RADIUS = ROYAL_BOSSES.defineInRange("royalBoundaryWarningRadius", "royalBoundaryWarningRadius", 160.0D, 16.0D, 1024.0D);
    public static final IntOption ROYAL_BOUNDARY_GRACE_TICKS = ROYAL_BOSSES.defineInRange("royalBoundaryGraceTicks", "royalBoundaryGraceTicks", 60, 0, 2400);
    public static final DoubleOption QUEEN_BEAM_DAMAGE = ROYAL_BOSSES.defineInRange("queenBeamDamage", "queenBeamDamage", AntarchyConfigVersion.QUEEN_BEAM_DAMAGE, 0.0D, 1024.0D).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_BEAM_RANGE = ROYAL_BOSSES.defineInRange("queenBeamRange", "queenBeamRange", 100.0D, 1.0D, 256.0D).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_BEAM_MINIMUM_RANGE = ROYAL_BOSSES.defineInRange("queenBeamMinimumRange", "queenBeamMinimumRange", 22.0D, 0.0D, 256.0D,
            "Minimum distance from the Queen before she may begin or maintain a beam.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_DURATION_TICKS = ROYAL_BOSSES.defineInRange("queenBeamDurationTicks", "queenBeamDurationTicks", 30, 1, 1200).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_WINDUP_TICKS = ROYAL_BOSSES.defineInRange("queenBeamWindupTicks", "queenBeamWindupTicks", 20, 0, 1200,
            "Charge time before the Queen beam actually fires.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_TRAVEL_TICKS = ROYAL_BOSSES.defineInRange("queenBeamTravelTicks", "queenBeamTravelTicks", 12, 1, 1200,
            "Time for the Queen beam to extend from its head to its committed range.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("queenBeamCooldownTicks", "queenBeamCooldownTicks", 90, 1, 2400).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_BEAM_TRACKING = ROYAL_BOSSES.defineInRange("queenBeamTracking", "queenBeamTracking", 0.1D, 0.0D, 1.0D).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_BEAM_TERRAIN_RADIUS = ROYAL_BOSSES.defineInRange("queenBeamTerrainRadius", "queenBeamTerrainRadius", 5.0D, 0.0D, 32.0D).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_TERRAIN_CAP = ROYAL_BOSSES.defineInRange("queenBeamTerrainCap", "queenBeamTerrainCap", 192, 0, 4096).when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_PHASE_ONE_CAP = ROYAL_BOSSES.defineInRange("queenBeamPhaseOneCap", "queenBeamPhaseOneCap", 1, 1, 3,
            "Maximum simultaneous Queen beams in phase one.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_PHASE_TWO_CAP = ROYAL_BOSSES.defineInRange("queenBeamPhaseTwoCap", "queenBeamPhaseTwoCap", 2, 1, 3,
            "Maximum simultaneous Queen beams in phase two.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_BEAM_PHASE_THREE_CAP = ROYAL_BOSSES.defineInRange("queenBeamPhaseThreeCap", "queenBeamPhaseThreeCap", 3, 1, 3,
            "Maximum simultaneous Queen beams when phase three rolls a full volley.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_BEAM_PHASE_THREE_MAX_VOLLEY_CHANCE = ROYAL_BOSSES.defineInRange("queenBeamPhaseThreeMaxVolleyChance", "queenBeamPhaseThreeMaxVolleyChance", 0.2D, 0.0D, 1.0D,
            "Chance that a new phase-three Queen beam volley may use its full configured cap; otherwise it is limited to two beams.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption KING_BEAM_DAMAGE = ROYAL_BOSSES.defineInRange("kingBeamDamage", "kingBeamDamage", AntarchyConfigVersion.KING_BEAM_DAMAGE, 0.0D, 1024.0D);
    public static final DoubleOption KING_BEAM_RANGE = ROYAL_BOSSES.defineInRange("kingBeamRange", "kingBeamRange", 100.0D, 1.0D, 256.0D);
    public static final DoubleOption KING_BEAM_MINIMUM_RANGE = ROYAL_BOSSES.defineInRange("kingBeamMinimumRange", "kingBeamMinimumRange", 32.0D, 0.0D, 256.0D,
            "Minimum distance from the King before he may begin or maintain a beam.");
    public static final IntOption KING_BEAM_DURATION_TICKS = ROYAL_BOSSES.defineInRange("kingBeamDurationTicks", "kingBeamDurationTicks", 30, 1, 1200);
    public static final IntOption KING_BEAM_WINDUP_TICKS = ROYAL_BOSSES.defineInRange("kingBeamWindupTicks", "kingBeamWindupTicks", 20, 0, 1200,
            "Charge time before the King beam actually fires.");
    public static final IntOption KING_BEAM_TRAVEL_TICKS = ROYAL_BOSSES.defineInRange("kingBeamTravelTicks", "kingBeamTravelTicks", 12, 1, 1200,
            "Time for the King beam to extend from its head to its committed range.");
    public static final IntOption KING_BEAM_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("kingBeamCooldownTicks", "kingBeamCooldownTicks", 90, 1, 2400);
    public static final IntOption KING_BEAM_VOLLEY_GAP_TICKS = ROYAL_BOSSES.defineInRange("kingBeamVolleyGapTicks", "kingBeamVolleyGapTicks", 140, 0, 2400,
            "Quiet time shared by all three heads after a King beam volley ends, before any head may beam again. Scaled down in later phases. During the gap he closes in instead of holding beam range.").when(AntarchyConfigVersion.BEAM_VOLLEY_GAPS);
    public static final DoubleOption KING_BEAM_TRACKING = ROYAL_BOSSES.defineInRange("kingBeamTracking", "kingBeamTracking", 0.1D, 0.0D, 1.0D);
    public static final DoubleOption KING_BEAM_TERRAIN_RADIUS = ROYAL_BOSSES.defineInRange("kingBeamTerrainRadius", "kingBeamTerrainRadius", 5.0D, 0.0D, 32.0D);
    public static final IntOption KING_BEAM_TERRAIN_CAP = ROYAL_BOSSES.defineInRange("kingBeamTerrainCap", "kingBeamTerrainCap", 192, 0, 4096);
    public static final IntOption ROYAL_DECREE_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("royalDecreeCooldownTicks", "royalDecreeCooldownTicks", 700, 1, 72000,
            "Cooldown in ticks between the end of one King decree and the next.");
    public static final IntOption ROYAL_DECREE_VIOLATION_PENALTY_TICKS = ROYAL_BOSSES.defineInRange("royalDecreeViolationPenaltyTicks", "royalDecreeViolationPenaltyTicks", 300, 20, 72000,
            "Ticks a second decree breach halves the player's max health.");
    public static final DoubleOption ROYAL_DECREE_WARNING_DAMAGE = ROYAL_BOSSES.defineInRange("royalDecreeWarningDamage", "royalDecreeWarningDamage", 4.0D, 0.0D, 100.0D,
            "Magic damage dealt by the warning on a first decree breach, before royal damage scaling.");
    public static final IntOption ROYAL_FAVOR_TICKS = ROYAL_BOSSES.defineInRange("royalFavorTicks", "royalFavorTicks", 160, 0, 72000,
            "Ticks of Royal Favor granted to players who finish a decree without a breach.");
    public static final DoubleOption ROYAL_FAVOR_DAMAGE_MULTIPLIER = ROYAL_BOSSES.defineInRange("royalFavorDamageMultiplier", "royalFavorDamageMultiplier", 1.25D, 1.0D, 10.0D,
            "Damage multiplier against the King while a player has Royal Favor.");
    public static final IntOption KING_STOMP_WINDUP_TICKS = ROYAL_BOSSES.defineInRange("kingStompWindupTicks", "kingStompWindupTicks", 22, 1, 100,
            "Ticks between the King's stomp telegraph and impact.");
    public static final DoubleOption KING_STOMP_RADIUS = ROYAL_BOSSES.defineInRange("kingStompRadius", "kingStompRadius", 18.0D, 4.0D, 64.0D,
            "Radius in blocks of the King's stomp shockwave. Airborne players are not hit.");
    public static final DoubleOption ROYAL_DECREE_DURATION_MULTIPLIER = ROYAL_BOSSES.defineInRange("royalDecreeDurationMultiplier", "royalDecreeDurationMultiplier", 1.0D, 0.25D, 4.0D,
            "Multiplier on each King decree's active duration.");
    public static final DoubleOption ROYAL_CLOSE_QUARTERS_RADIUS = ROYAL_BOSSES.defineInRange("royalCloseQuartersRadius", "royalCloseQuartersRadius", 22.0D, 8.0D, 64.0D,
            "Radius in blocks of the circle players must reach during Close Quarters.");
    public static final DoubleOption ROYAL_COME_NO_CLOSER_RADIUS = ROYAL_BOSSES.defineInRange("royalComeNoCloserRadius", "royalComeNoCloserRadius", 16.0D, 4.0D, 64.0D,
            "Radius in blocks players must stay outside during Come No Closer.");
    public static final DoubleOption ROYAL_STAND_YOUR_GROUND_DRIFT = ROYAL_BOSSES.defineInRange("royalStandYourGroundDrift", "royalStandYourGroundDrift", 10.0D, 2.0D, 64.0D,
            "Blocks a player may drift from their anchor during Stand Your Ground.");
    public static final IntOption KING_ROYAL_MUSTER_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("kingRoyalMusterCooldownTicks", "kingRoyalMusterCooldownTicks", 500, 1, 72000,
            "Cooldown in ticks between King's command pulses.");
    public static final IntOption KING_ROYAL_MUSTER_WINDUP_TICKS = ROYAL_BOSSES.defineInRange("kingRoyalMusterWindupTicks", "kingRoyalMusterWindupTicks", 30, 0, 1200,
            "Warning time before the King commands nearby hostile mobs.");
    public static final IntOption KING_ROYAL_MUSTER_DURATION_TICKS = ROYAL_BOSSES.defineInRange("kingRoyalMusterDurationTicks", "kingRoyalMusterDurationTicks", 600, 1, 72000,
            "Duration of Commanded applied by the King's muster.");
    public static final DoubleOption KING_ROYAL_MUSTER_RADIUS = ROYAL_BOSSES.defineInRange("kingRoyalMusterRadius", "kingRoyalMusterRadius", 32.0D, 1.0D, 128.0D,
            "Radius of the King's command aura.");
    public static final IntOption KING_ROYAL_MUSTER_CAP = ROYAL_BOSSES.defineInRange("kingRoyalMusterCap", "kingRoyalMusterCap", 12, 1, 128,
            "Maximum hostile mobs affected by one command pulse.");
    public static final DoubleOption QUEEN_BLACK_HOLE_RADIUS = ROYAL_BOSSES.defineInRange("queenBlackHoleRadius", "queenBlackHoleRadius", 14.0D, 1.0D, 64.0D);
    public static final IntOption QUEEN_BLACK_HOLE_ACTIVE_TICKS = ROYAL_BOSSES.defineInRange("queenBlackHoleActiveTicks", "queenBlackHoleActiveTicks", 120, 20, 1200,
            "Active duration for Royal Assailant axe black holes. Queen black holes always follow their 20.125-second animation.");
    public static final DoubleOption QUEEN_BLACK_HOLE_PULL_STRENGTH = ROYAL_BOSSES.defineInRange("queenBlackHolePullStrength", "queenBlackHolePullStrength", 0.16D, 0.0D, 2.0D);
    public static final IntOption QUEEN_BLACK_HOLE_BLOCK_SUCTION_CAP = ROYAL_BOSSES.defineInRange("queenBlackHoleBlockSuctionCap", "queenBlackHoleBlockSuctionCap", 160, 0, 4096,
            "Maximum terrain blocks a single Queen black hole may pull into itself.");
    public static final DoubleOption KING_FIREBALL_DAMAGE = ROYAL_BOSSES.defineInRange("kingFireballDamage", "kingFireballDamage", AntarchyConfigVersion.KING_FIREBALL_DAMAGE, 0.0D, 1024.0D);
    public static final DoubleOption KING_FIREBALL_RADIUS = ROYAL_BOSSES.defineInRange("kingFireballRadius", "kingFireballRadius", 4.5D, 0.5D, 32.0D);
    public static final IntOption KING_FIREBALL_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("kingFireballCooldownTicks", "kingFireballCooldownTicks", 150, 1, 2400);
    public static final DoubleOption KING_ICEBALL_DAMAGE = ROYAL_BOSSES.defineInRange("kingIceballDamage", "kingIceballDamage", AntarchyConfigVersion.KING_ICEBALL_DAMAGE, 0.0D, 1024.0D);
    public static final DoubleOption KING_ICEBALL_RADIUS = ROYAL_BOSSES.defineInRange("kingIceballRadius", "kingIceballRadius", 5.0D, 0.5D, 32.0D);
    public static final IntOption KING_ICEBALL_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("kingIceballCooldownTicks", "kingIceballCooldownTicks", 190, 1, 2400);
    public static final DoubleOption KING_ICE_SPIKE_DAMAGE = ROYAL_BOSSES.defineInRange("kingIceSpikeDamage", "kingIceSpikeDamage", AntarchyConfigVersion.KING_ICE_SPIKE_DAMAGE, 0.0D, 1024.0D);
    public static final IntOption KING_ICE_SPIKE_COOLDOWN_TICKS = ROYAL_BOSSES.defineInRange("kingIceSpikeCooldownTicks", "kingIceSpikeCooldownTicks", 240, 1, 2400);
    public static final IntOption KING_ELEMENTAL_TERRAIN_CAP = ROYAL_BOSSES.defineInRange("kingElementalTerrainCap", "kingElementalTerrainCap", 256, 0, 4096);
    public static final DoubleOption ROYAL_BOSS_SOUND_VOLUME = ROYAL_BOSSES.defineInRange("royalBossSoundVolume", "royalBossSoundVolume", 4.5D, 0.5D, 16.0D,
            "Volume multiplier for large King and Queen presence, movement, and attack sounds.");
    public static final DoubleOption GLIMMER_KING_HEALTH_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerKingHealthMultiplier", "kingGlimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer King summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_KING_DAMAGE_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerKingDamageMultiplier", "kingGlimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer King's attacks.");
    public static final DoubleOption GLIMMER_KING_COOLDOWN_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerKingCooldownMultiplier", "kingGlimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer King's royal attack cooldowns (lower = more often).");
    public static final DoubleOption GLIMMER_QUEEN_HEALTH_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerQueenHealthMultiplier", "queenGlimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Queen summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_QUEEN_DAMAGE_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerQueenDamageMultiplier", "queenGlimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Queen's attacks.");
    public static final DoubleOption GLIMMER_QUEEN_COOLDOWN_MULTIPLIER = ROYAL_BOSSES.defineInRange("glimmerQueenCooldownMultiplier", "queenGlimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer Queen's royal attack cooldowns (lower = more often).");

    private static final Group ROYAL_MOUNTS = mobs("royalMounts");
    public static final IntOption ROYAL_EGG_HATCH_CHANCE = ROYAL_MOUNTS.defineInRange("royalEggHatchChance", "eggHatchChance", 3, 1, 100000,
            "Chance denominator for a royal egg advancing one hatch stage on a random tick.");
    public static final DoubleOption ROYAL_BOLT_DAMAGE = ROYAL_MOUNTS.defineInRange("royalBoltDamage", "boltDamage", 6.0D, 0.0D, 1024.0D,
            "Direct damage dealt by a Prince or Princess royal bolt.");
    public static final DoubleOption PRINCE_HEALTH = ROYAL_MOUNTS.defineInRange("princeHealth", "princeHealth", 360.0D, 1.0D, 32768.0D,
            "Prince base max health.");
    public static final DoubleOption PRINCE_ATTACK_DAMAGE = ROYAL_MOUNTS.defineInRange("princeAttackDamage", "princeAttackDamage", 14.0D, 0.0D, 1024.0D,
            "Prince bite damage.");
    public static final DoubleOption PRINCE_MOVEMENT_SPEED = ROYAL_MOUNTS.defineInRange("princeMovementSpeed", "princeMovementSpeed", 0.28D, 0.0D, 10.0D,
            "Prince grounded movement speed.");
    public static final DoubleOption PRINCE_FLYING_SPEED = ROYAL_MOUNTS.defineInRange("princeFlyingSpeed", "princeFlyingSpeed", 0.9D, 0.0D, 10.0D,
            "Prince flying movement speed.");
    public static final DoubleOption PRINCE_ARMOR = ROYAL_MOUNTS.defineInRange("princeArmor", "princeArmor", 10.0D, 0.0D, 1024.0D, "Prince armor value.");
    public static final DoubleOption PRINCE_KNOCKBACK_RESISTANCE = ROYAL_MOUNTS.defineInRange("princeKnockbackResistance", "princeKnockbackResistance", 0.6D, 0.0D, 1.0D,
            "Prince knockback resistance.");
    public static final DoubleOption PRINCE_FOLLOW_RANGE = ROYAL_MOUNTS.defineInRange("princeFollowRange", "princeFollowRange", 48.0D, 1.0D, 256.0D,
            "Prince owner and target range.");
    public static final DoubleOption PRINCESS_HEALTH = ROYAL_MOUNTS.defineInRange("princessHealth", "princessHealth", 330.0D, 1.0D, 32768.0D,
            "Princess base max health.");
    public static final DoubleOption PRINCESS_ATTACK_DAMAGE = ROYAL_MOUNTS.defineInRange("princessAttackDamage", "princessAttackDamage", 10.0D, 0.0D, 1024.0D,
            "Princess bite damage.");
    public static final DoubleOption PRINCESS_MOVEMENT_SPEED = ROYAL_MOUNTS.defineInRange("princessMovementSpeed", "princessMovementSpeed", 0.28D, 0.0D, 10.0D,
            "Princess grounded movement speed.");
    public static final DoubleOption PRINCESS_FLYING_SPEED = ROYAL_MOUNTS.defineInRange("princessFlyingSpeed", "princessFlyingSpeed", 0.95D, 0.0D, 10.0D,
            "Princess flying movement speed.");
    public static final DoubleOption PRINCESS_ARMOR = ROYAL_MOUNTS.defineInRange("princessArmor", "princessArmor", 8.0D, 0.0D, 1024.0D,
            "Princess armor value.");
    public static final DoubleOption PRINCESS_KNOCKBACK_RESISTANCE = ROYAL_MOUNTS.defineInRange("princessKnockbackResistance", "princessKnockbackResistance", 0.5D, 0.0D, 1.0D,
            "Princess knockback resistance.");
    public static final DoubleOption PRINCESS_FOLLOW_RANGE = ROYAL_MOUNTS.defineInRange("princessFollowRange", "princessFollowRange", 48.0D, 1.0D, 256.0D,
            "Princess owner and target range.");

    private static final Group BRUTALFLY = mobs("brutalfly");
    public static final DoubleOption BRUTALFLY_HEALTH = BRUTALFLY.defineInRange("brutalflyHealth", "health", 500.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(200.0D);
    public static final DoubleOption BRUTALFLY_SWIPE_DAMAGE = BRUTALFLY.defineInRange("brutalflySwipeDamage", "swipeDamage", 15.0D, 0.0D, 1024.0D,
            "Damage dealt by a claw swipe.");
    public static final DoubleOption BRUTALFLY_SPIT_DAMAGE = BRUTALFLY.defineInRange("brutalflySpitDamage", "spitDamage", 5.0D, 0.0D, 1024.0D,
            "Direct hit damage from a spit orb before lingering effect.");
    public static final DoubleOption BRUTALFLY_DAMAGE_RANGE = BRUTALFLY.defineInRange("brutalflyDamageRange", "damageRange", 25.0D, 1.0D, 256.0D,
            "Range in blocks a player must be within for the Brutalfly to be able to take damage. Prevents cheesing it from outside its aggro range.");
    public static final DoubleOption BRUTALFLY_ARMOR = BRUTALFLY.defineInRange("brutalflyArmor", "armor", 10.0D, 0.0D, 1024.0D, "Base armor value.");
    public static final DoubleOption BRUTALFLY_ARMOR_TOUGHNESS = BRUTALFLY.defineInRange("brutalflyArmorToughness", "armorToughness", 5.0D, 0.0D, 100.0D,
            "Base armor toughness.").tomlDefault(4.0D);
    public static final DoubleOption BRUTALFLY_KNOCKBACK_RESISTANCE = BRUTALFLY.defineInRange("brutalflyKnockbackResistance", "knockbackResistance", 0.7D, 0.0D, 1.0D,
            "Base knockback resistance.");
    public static final DoubleOption BRUTALFLY_MOVEMENT_SPEED = BRUTALFLY.defineInRange("brutalflyMovementSpeed", "movementSpeed", 0.34D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption BRUTALFLY_FLYING_SPEED = BRUTALFLY.defineInRange("brutalflyFlyingSpeed", "flyingSpeed", 0.55D, 0.0D, 10.0D,
            "Base flying speed.");
    public static final DoubleOption GLIMMER_BRUTALFLY_HEALTH_MULTIPLIER = BRUTALFLY.defineInRange("glimmerBrutalflyHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Brutalfly summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_BRUTALFLY_DAMAGE_MULTIPLIER = BRUTALFLY.defineInRange("glimmerBrutalflyDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Brutalfly's attacks.");
    public static final DoubleOption GLIMMER_BRUTALFLY_COOLDOWN_MULTIPLIER = BRUTALFLY.defineInRange("glimmerBrutalflyCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer Brutalfly's spit and swipe cooldowns (lower = more often).");

    private static final Group MANTIS = mobs("mantis");
    public static final DoubleOption MANTIS_HEALTH = MANTIS.defineInRange("mantisHealth", "health", 50.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption MANTIS_ATTACK_DAMAGE = MANTIS.defineInRange("mantisAttackDamage", "attackDamage", 9.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption MANTIS_MOVEMENT_SPEED = MANTIS.defineInRange("mantisMovementSpeed", "movementSpeed", 0.42D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption MANTIS_FLYING_SPEED = MANTIS.defineInRange("mantisFlyingSpeed", "flyingSpeed", 0.77D, 0.0D, 10.0D, "Base flying speed.");
    public static final BooleanOption MANTIS_IGNORE_LIGHT_LEVEL = MANTIS.define("mantisIgnoreLightLevel", "ignoreLightLevel", false,
            "If false, mantises only spawn naturally in darkness (standard monster rules). If true, light level is ignored.");

    private static final Group ALPHA_MANTIS = mobs("alphaMantis");
    public static final DoubleOption ALPHA_MANTIS_HEALTH = ALPHA_MANTIS.defineInRange("alphaMantisHealth", "health", 420.0D, 1.0D, 32768.0D,
            "Base max health.");
    public static final DoubleOption ALPHA_MANTIS_ATTACK_DAMAGE = ALPHA_MANTIS.defineInRange("alphaMantisAttackDamage", "attackDamage", 18.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption ALPHA_MANTIS_MOVEMENT_SPEED = ALPHA_MANTIS.defineInRange("alphaMantisMovementSpeed", "movementSpeed", 0.546D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption ALPHA_MANTIS_FLYING_SPEED = ALPHA_MANTIS.defineInRange("alphaMantisFlyingSpeed", "flyingSpeed", 0.77D, 0.0D, 10.0D,
            "Base flying speed.");
    public static final IntOption ALPHA_MANTIS_SUMMON_INTERVAL_TICKS = ALPHA_MANTIS.defineInRange("alphaMantisSummonIntervalTicks", "summonIntervalTicks", 300, 20, 72000,
            "Ticks between mantis minion summons while in combat.");
    public static final IntOption ALPHA_MANTIS_MAX_MINIONS = ALPHA_MANTIS.defineInRange("alphaMantisMaxMinions", "maxMinions", 4, 0, 32,
            "Maximum summoned mantises alive near the alpha at once.");
    public static final DoubleOption ALPHA_MANTIS_DAMAGE_RANGE = ALPHA_MANTIS.defineInRange("alphaMantisDamageRange", "damageRange", 48.0D, 1.0D, 256.0D,
            "Attacker distance in blocks at which the Alpha Mantis takes full damage. Damage then falls off gradually and reaches zero at 5/3 of this distance.");
    public static final DoubleOption GLIMMER_ALPHA_MANTIS_HEALTH_MULTIPLIER = ALPHA_MANTIS.defineInRange("glimmerAlphaMantisHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Alpha Mantis summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_ALPHA_MANTIS_DAMAGE_MULTIPLIER = ALPHA_MANTIS.defineInRange("glimmerAlphaMantisDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Attack damage multiplier for the Glimmer Alpha Mantis.");
    public static final DoubleOption GLIMMER_ALPHA_MANTIS_COOLDOWN_MULTIPLIER = ALPHA_MANTIS.defineInRange("glimmerAlphaMantisCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Attack cooldown and minion summon interval multiplier for the Glimmer Alpha Mantis (lower = more often).");

    private static final Group ROLLY_POLLY = mobs("rollyPolly");
    public static final DoubleOption ROLLY_POLLY_HEALTH = ROLLY_POLLY.defineInRange("rollyPollyHealth", "health", 25.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption ROLLY_POLLY_MOVEMENT_SPEED = ROLLY_POLLY.defineInRange("rollyPollyMovementSpeed", "movementSpeed", 0.3D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption ROLLY_POLLY_ROLL_SPEED_MULTIPLIER = ROLLY_POLLY.defineInRange("rollyPollyRollSpeedMultiplier", "rollSpeedMultiplier", 2.2D, 0.1D, 20.0D,
            "Speed multiplier while rolled up.");
    public static final IntOption ROLLY_POLLY_TAME_CHANCE = ROLLY_POLLY.defineInRange("rollyPollyTameChance", "tameChance", 3, 1, 100,
            "Taming succeeds with a 1-in-N chance per food item.");
    public static final DoubleOption ROLLY_POLLY_BOWLING_DAMAGE = ROLLY_POLLY.defineInRange("rollyPollyBowlingDamage", "bowlingDamage", 3.0D, 0.0D, 1024.0D,
            "Damage dealt by a tamed rolly polly's rolling bowling attack.");
    public static final DoubleOption ROLLY_POLLY_BOWLING_KNOCKBACK = ROLLY_POLLY.defineInRange("rollyPollyBowlingKnockback", "bowlingKnockback", 0.8D, 0.0D, 20.0D,
            "Knockback strength of a tamed rolly polly's rolling bowling attack.");
    public static final DoubleOption ROLLY_POLLY_ARMOR = ROLLY_POLLY.defineInRange("rollyPollyArmor", "armor", 2.0D, 0.0D, 100.0D, "Base armor value.");
    public static final DoubleOption ROLLY_POLLY_ROLLED_ARMOR_BONUS = ROLLY_POLLY.defineInRange("rollyPollyRolledArmorBonus", "rolledArmorBonus", 16.0D, 0.0D, 100.0D,
            "Additional armor gained while rolled up.");

    private static final Group FLYTRAP = mobs("flytrap");
    public static final DoubleOption FLYTRAP_HEALTH = FLYTRAP.defineInRange("flytrapHealth", "health", 160.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(80.0D);
    public static final DoubleOption FLYTRAP_ATTACK_DAMAGE = FLYTRAP.defineInRange("flytrapAttackDamage", "attackDamage", 10.0D, 0.0D, 1024.0D,
            "Damage dealt by the sweep attack.");
    public static final DoubleOption FLYTRAP_GRAB_DAMAGE = FLYTRAP.defineInRange("flytrapGrabDamage", "grabDamage", 15.0D, 0.0D, 1024.0D,
            "Damage dealt by the grab attack.");
    public static final IntOption FLYTRAP_SWEEP_HIT_COOLDOWN_TICKS = FLYTRAP.defineInRange("flytrapSweepHitCooldownTicks", "sweepHitCooldownTicks", 10, 0, 200,
            "Ticks a given entity is immune to repeat sweep-attack damage attempts after being hit once, so shields/armor absorbing a hit can't be shredded by every tick of the sweep's active window.");

    private static final Group CATERPILLAR = mobs("caterpillar");
    public static final DoubleOption CATERPILLAR_HEALTH = CATERPILLAR.defineInRange("caterpillarHealth", "health", 6.0D, 0.1D, 32768.0D);
    public static final DoubleOption CATERPILLAR_MOVEMENT_SPEED = CATERPILLAR.defineInRange("caterpillarMovementSpeed", "movementSpeed", 0.24D, 0.0D, 10.0D);
    public static final DoubleOption CATERPILLAR_PUPATION_TIME_SECONDS = CATERPILLAR.defineInRange("caterpillarPupationTimeSeconds", "pupationTimeSeconds", 600.0D, 1.0D, 3600.0D,
            "Time in seconds before a caterpillar emerges from its chrysalis.");

    private static final Group FLYING_SQUIRREL = mobs("flyingSquirrel");
    public static final DoubleOption FLYING_SQUIRREL_HEALTH = FLYING_SQUIRREL.defineInRange("flyingSquirrelHealth", "health", 10.0D, 0.1D, 32768.0D);
    public static final DoubleOption FLYING_SQUIRREL_MOVEMENT_SPEED = FLYING_SQUIRREL.defineInRange("flyingSquirrelMovementSpeed", "movementSpeed", 0.35D, 0.0D, 10.0D);

    private static final Group BUTTERFLY = mobs("butterfly");
    public static final DoubleOption BUTTERFLY_HEALTH = BUTTERFLY.defineInRange("butterflyHealth", "health", 6.0D, 0.1D, 32768.0D);
    public static final DoubleOption BUTTERFLY_MOVEMENT_SPEED = BUTTERFLY.defineInRange("butterflyMovementSpeed", "movementSpeed", 0.3D, 0.0D, 10.0D);
    public static final DoubleOption BUTTERFLY_FLYING_SPEED = BUTTERFLY.defineInRange("butterflyFlyingSpeed", "flyingSpeed", 0.55D, 0.0D, 10.0D);

    private static final Group BED_BUG = mobs("bedBug");
    public static final DoubleOption BED_BUG_HEALTH = BED_BUG.defineInRange("bedBugHealth", "health", 18.0D, 0.1D, 32768.0D);
    public static final DoubleOption BED_BUG_ATTACK_DAMAGE = BED_BUG.defineInRange("bedBugAttackDamage", "attackDamage", 4.0D, 0.0D, 1024.0D);
    public static final DoubleOption BED_BUG_MOVEMENT_SPEED = BED_BUG.defineInRange("bedBugMovementSpeed", "movementSpeed", 0.24D, 0.0D, 10.0D);
    public static final DoubleOption BED_BUG_ARMOR = BED_BUG.defineInRange("bedBugArmor", "armor", 2.0D, 0.0D, 1024.0D);

    private static final Group STRATOSHARK = mobs("stratoshark");
    public static final DoubleOption STRATOSHARK_HEALTH = STRATOSHARK.defineInRange("stratosharkHealth", "health", 40.0D, 0.1D, 32768.0D);
    public static final DoubleOption STRATOSHARK_ATTACK_DAMAGE = STRATOSHARK.defineInRange("stratosharkAttackDamage", "attackDamage", 5.0D, 0.0D, 1024.0D);
    public static final DoubleOption STRATOSHARK_MOVEMENT_SPEED = STRATOSHARK.defineInRange("stratosharkMovementSpeed", "movementSpeed", 0.34D, 0.0D, 10.0D);
    public static final DoubleOption STRATOSHARK_FLYING_SPEED = STRATOSHARK.defineInRange("stratosharkFlyingSpeed", "flyingSpeed", 0.5D, 0.0D, 10.0D);
    public static final DoubleOption STRATOSHARK_KNOCKBACK_RESISTANCE = STRATOSHARK.defineInRange("stratosharkKnockbackResistance", "knockbackResistance", 0.2D, 0.0D, 1.0D);

    private static final Group MISSILE_SQUID = mobs("missileSquid");
    public static final DoubleOption MISSILE_SQUID_HEALTH = MISSILE_SQUID.defineInRange("missileSquidHealth", "health", 60.0D, 0.1D, 32768.0D);
    public static final DoubleOption MISSILE_SQUID_ATTACK_DAMAGE = MISSILE_SQUID.defineInRange("missileSquidAttackDamage", "attackDamage", 9.0D, 0.0D, 1024.0D);
    public static final DoubleOption MISSILE_SQUID_MOVEMENT_SPEED = MISSILE_SQUID.defineInRange("missileSquidMovementSpeed", "movementSpeed", 0.84D, 0.0D, 10.0D);
    public static final DoubleOption MISSILE_SQUID_FLYING_SPEED = MISSILE_SQUID.defineInRange("missileSquidFlyingSpeed", "flyingSpeed", 0.84D, 0.0D, 10.0D);
    public static final DoubleOption MISSILE_SQUID_KNOCKBACK_RESISTANCE = MISSILE_SQUID.defineInRange("missileSquidKnockbackResistance", "knockbackResistance", 0.15D, 0.0D, 1.0D);

    private static final Group MOLEWORM = mobs("moleworm");
    public static final DoubleOption MOLEWORM_HEALTH = MOLEWORM.defineInRange("molewormHealth", "health", 8.0D, 0.1D, 32768.0D);
    public static final DoubleOption MOLEWORM_ATTACK_DAMAGE = MOLEWORM.defineInRange("molewormAttackDamage", "attackDamage", 1.0D, 0.0D, 1024.0D);
    public static final DoubleOption MOLEWORM_MOVEMENT_SPEED = MOLEWORM.defineInRange("molewormMovementSpeed", "movementSpeed", 0.25D, 0.0D, 10.0D);

    private static final Group MOLEVORE = mobs("molevore");
    public static final DoubleOption MOLEVORE_HEALTH = MOLEVORE.defineInRange("molevoreHealth", "health", 140.0D, 0.1D, 32768.0D);
    public static final DoubleOption MOLEVORE_ATTACK_DAMAGE = MOLEVORE.defineInRange("molevoreAttackDamage", "attackDamage", 10.0D, 0.0D, 1024.0D);
    public static final IntOption MOLEVORE_SPIN_TICKS = MOLEVORE.defineInRange("molevoreSpinTicks", "spinTicks", 12, 0, 400);
    public static final IntOption MOLEVORE_COOLDOWN_TICKS = MOLEVORE.defineInRange("molevoreCooldownTicks", "cooldownTicks", 60, 0, 20000);
    public static final DoubleOption MOLEVORE_CHARGE_SPEED = MOLEVORE.defineInRange("molevoreChargeSpeed", "chargeSpeed", 1.15D, 0.0D, 10.0D);
    public static final DoubleOption MOLEVORE_BREAK_RANGE = MOLEVORE.defineInRange("molevoreBreakRange", "breakRange", 1.8D, 0.0D, 32.0D);
    public static final DoubleOption MOLEVORE_BREAK_VERTICAL_RANGE = MOLEVORE.defineInRange("molevoreBreakVerticalRange", "breakVerticalRange", 2.2D, 0.0D, 32.0D);
    public static final DoubleOption MOLEVORE_BREAK_HALF_WIDTH = MOLEVORE.defineInRange("molevoreBreakHalfWidth", "breakHalfWidth", 1.1D, 0.0D, 32.0D);

    private static final Group OCTOPUS_BOMB = mobs("octopusBomb");
    public static final DoubleOption OCTOPUS_BOMB_HEALTH = OCTOPUS_BOMB.defineInRange("octopusBombHealth", "health", 100.0D, 0.1D, 32768.0D);
    public static final DoubleOption OCTOPUS_BOMB_ATTACK_DAMAGE = OCTOPUS_BOMB.defineInRange("octopusBombAttackDamage", "attackDamage", 16.0D, 0.0D, 1024.0D);

    private static final Group ANT_DANCE = mobs("antDance");
    public static final DoubleOption ANT_DANCE_RADIUS = ANT_DANCE.defineInRange("antDanceRadius", "radius", 5.0D, 1.0D, 32.0D,
            "Radius in blocks where ants will dance around a playing jukebox.");

    private static final Group REVERIE = mobs("reverie");
    public static final DoubleOption REVERIE_HEALTH = REVERIE.defineInRange("reverieHealth", "health", 20.0D, 1.0D, 1024.0D, "Base max health.");
    public static final DoubleOption REVERIE_INTEREST_RADIUS = REVERIE.defineInRange("reverieInterestRadius", "interestRadius", 16.0D, 1.0D, 64.0D,
            "How far the Reverie notices and starts following a player.");
    public static final DoubleOption REVERIE_ABANDON_PLAYER_DISTANCE = REVERIE.defineInRange("reverieAbandonPlayerDistance", "abandonPlayerDistance", 24.0D, 1.0D, 96.0D,
            "Distance where the Reverie gives up and returns to ambient wandering.");
    public static final IntOption REVERIE_NOTICE_DURATION_TICKS = REVERIE.defineInRange("reverieNoticeDurationTicks", "noticeDurationTicks", 20, 1, 200,
            "Ticks the Reverie watches a player before becoming bound.");
    public static final IntOption REVERIE_INTEREST_DURATION_TICKS = REVERIE.defineInRange("reverieInterestDurationTicks", "interestDurationTicks", 360, 20, 7200,
            "Ticks the Reverie stays interested after a color/state change.");
    public static final IntOption REVERIE_REBIND_COOLDOWN_TICKS = REVERIE.defineInRange("reverieRebindCooldownTicks", "rebindCooldownTicks", 100, 0, 24000,
            "Ticks the Reverie waits after unbinding before it can bind again.");
    public static final IntOption REVERIE_DAMAGE_REACTION_DURATION_TICKS = REVERIE.defineInRange("reverieDamageReactionDurationTicks", "damageReactionDurationTicks", 60, 0, 24000,
            "Ticks the Reverie remains in its damage reaction state.");
    public static final DoubleOption REVERIE_DANGEROUS_FALL_DISTANCE = REVERIE.defineInRange("reverieDangerousFallDistance", "dangerousFallDistance", 4.0D, 0.0D, 64.0D,
            "Minimum fall distance before the Reverie considers its player in danger. Vanilla fall damage starts at 3.").tomlDefault(3.0D);
    public static final DoubleOption REVERIE_DANGEROUS_FALL_SPEED = REVERIE.defineInRange("reverieDangerousFallSpeed", "dangerousFallSpeed", 0.18D, 0.0D, 4.0D,
            "Minimum vertical speed before a dangerous fall triggers purple protection.");
    public static final DoubleOption REVERIE_WARNING_THREAT_RADIUS = REVERIE.defineInRange("reverieWarningThreatRadius", "warningThreatRadius", 10.0D, 1.0D, 64.0D,
            "Horizontal scan radius for hostiles that trigger red warning mode.");
    public static final DoubleOption REVERIE_WARNING_THREAT_VERTICAL_RANGE = REVERIE.defineInRange("reverieWarningThreatVerticalRange", "warningThreatVerticalRange", 5.0D, 1.0D, 32.0D,
            "Vertical scan range for hostiles that trigger red warning mode.");
    public static final IntOption REVERIE_DUPLICATION_COOLDOWN_TICKS = REVERIE.defineInRange("reverieDuplicationCooldownTicks", "duplicationCooldownTicks", 6000, 20, 24000,
            "Cooldown in ticks before Blood Crystal can duplicate the Reverie again.");

    private static final Group NIGHTMARE = mobs("nightmare");
    public static final DoubleOption NIGHTMARE_HEALTH = NIGHTMARE.defineInRange("nightmareHealth", "health", 380.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(180.0D);
    public static final DoubleOption NIGHTMARE_ATTACK_DAMAGE = NIGHTMARE.defineInRange("nightmareAttackDamage", "attackDamage", 16.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption NIGHTMARE_MOVEMENT_SPEED = NIGHTMARE.defineInRange("nightmareMovementSpeed", "movementSpeed", 0.28D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final IntOption NIGHTMARE_WEAKNESS_TICKS = NIGHTMARE.defineInRange("nightmareWeaknessTicks", "weaknessTicks", 100, 0, 20000,
            "Ticks the Weakness effect from Big Bertha's Nightmare-mode hit lasts.");
    public static final IntOption NIGHTMARE_DREAD_TICKS = NIGHTMARE.defineInRange("nightmareDreadTicks", "dreadTicks", 160, 0, 20000,
            "Ticks the Dread effect from Big Bertha's Nightmare-mode hit lasts.");

    private static final Group DIMENSIONAL_TEAR = mobs("dimensionalTear");
    public static final IntOption DIMENSIONAL_TEAR_LIFETIME_TICKS = DIMENSIONAL_TEAR.defineInRange("dimensionalTearLifetimeTicks", "lifetimeTicks", 24000, 1200, 240000,
            "Ticks before naturally generated linked Dimensional Tears collapse.");
    public static final IntOption DIMENSIONAL_TEAR_INVERTED_DURATION_TICKS = DIMENSIONAL_TEAR.defineInRange("dimensionalTearInvertedDurationTicks", "invertedDurationTicks", 2400, 0, 240000,
            "Ticks of Inverted applied to living entities exiting a Dimensional Tear.");
    public static final IntOption DIMENSIONAL_TEAR_EMERGENCE_MIN_INTERVAL_TICKS = DIMENSIONAL_TEAR.defineInRange("dimensionalTearEmergenceMinIntervalTicks", "emergenceMinIntervalTicks", 400, 20, 240000,
            "Minimum ticks between Nightmare/Lucid emergence events per tear.");
    public static final IntOption DIMENSIONAL_TEAR_EMERGENCE_MAX_INTERVAL_TICKS = DIMENSIONAL_TEAR.defineInRange("dimensionalTearEmergenceMaxIntervalTicks", "emergenceMaxIntervalTicks", 1200, 20, 240000,
            "Maximum ticks between Nightmare/Lucid emergence events per tear.");
    public static final FloatOption DIMENSIONAL_TEAR_LUCID_EVENT_CHANCE = DIMENSIONAL_TEAR.defineFloat("dimensionalTearLucidEventChance", "lucidEventChance", 0.65D, 0.0D, 1.0D,
            "Chance that an emergence event spawns a Lucid instead of a Nightmare.");
    public static final BooleanOption DIMENSIONAL_TEARS_SPAWN_NATURALLY = DIMENSIONAL_TEAR.define("dimensionalTearsSpawnNaturally", "spawnNaturally", true);

    private static final Group BASILISK = mobs("basilisk");
    public static final BooleanOption BASILISK_PETRIFYING_GAZE_ENABLED = BASILISK.define("basiliskPetrifyingGazeEnabled", "petrifyingGazeEnabled", true,
            "If false, the Basilisk will not use its petrifying gaze and will never apply the Paralyzed effect.");
    public static final IntOption BASILISK_SPAWN_MAX_LIGHT_LEVEL = BASILISK.defineInRange("basiliskSpawnMaxLightLevel", "spawnMaxLightLevel", 5, 0, 15,
            "Maximum local raw light level where basilisk natural spawning is allowed.");
    public static final DoubleOption BASILISK_HEALTH = BASILISK.defineInRange("basiliskHealth", "health", 320.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(150.0D);
    public static final DoubleOption BASILISK_ATTACK_DAMAGE = BASILISK.defineInRange("basiliskAttackDamage", "attackDamage", 36.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption BASILISK_MOVEMENT_SPEED = BASILISK.defineInRange("basiliskMovementSpeed", "movementSpeed", 0.18D, 0.0D, 10.0D,
            "Base movement speed.").tomlDefault(0.28D);
    public static final DoubleOption BASILISK_ARMOR = BASILISK.defineInRange("basiliskArmor", "armor", 6.0D, 0.0D, 1024.0D, "Base armor value.");
    public static final DoubleOption BASILISK_KNOCKBACK_RESISTANCE = BASILISK.defineInRange("basiliskKnockbackResistance", "knockbackResistance", 0.5D, 0.0D, 1.0D,
            "Base knockback resistance.");
    public static final DoubleOption BASILISK_FOLLOW_RANGE = BASILISK.defineInRange("basiliskFollowRange", "followRange", 28.0D, 1.0D, 128.0D,
            "Base follow range.");
    public static final IntOption BASILISK_XP_REWARD = BASILISK.defineInRange("basiliskXpReward", "xpReward", 50, 0, 100000, "Base experience reward.");
    public static final IntOption BASILISK_ATTACK_ANIM_TICKS = BASILISK.defineInRange("basiliskAttackAnimTicks", "attackAnimTicks", 18, 1, 400,
            "Ticks for the attack animation window.");
    public static final IntOption BASILISK_ATTACK_DAMAGE_TICK = BASILISK.defineInRange("basiliskAttackDamageTick", "attackDamageTick", 9, 0, 400,
            "Tick during the attack animation when damage is applied.");
    public static final IntOption BASILISK_HISS_COOLDOWN_TICKS = BASILISK.defineInRange("basiliskHissCooldownTicks", "hissCooldownTicks", 600, 0, 20000,
            "Ticks between petrifying gaze attempts.");
    public static final DoubleOption BASILISK_ATTACK_REACH = BASILISK.defineInRange("basiliskAttackReach", "attackReach", 3.0D, 0.0D, 128.0D,
            "Forward bite reach in blocks measured from the basilisk's center.");
    public static final DoubleOption BASILISK_GAZE_RANGE = BASILISK.defineInRange("basiliskGazeRange", "gazeRange", 12.0D, 0.0D, 128.0D,
            "Range in blocks for petrifying gaze checks.");
    public static final DoubleOption BASILISK_GAZE_DOT_THRESHOLD = BASILISK.defineInRange("basiliskGazeDotThreshold", "gazeDotThreshold", 0.64D, -1.0D, 1.0D,
            "Dot threshold for the player gaze check.");
    public static final DoubleOption BASILISK_GAZE_FACING_THRESHOLD = BASILISK.defineInRange("basiliskGazeFacingThreshold", "gazeFacingThreshold", 0.45D, -1.0D, 1.0D,
            "Dot threshold for the Basilisk facing check.");
    public static final IntOption BASILISK_HISS_CHARGE_TICKS = BASILISK.defineInRange("basiliskHissChargeTicks", "hissChargeTicks", 30, 0, 2000,
            "Ticks a player must keep looking to trigger petrification.");
    public static final IntOption BASILISK_PLAYER_PARALYZE_TICKS = BASILISK.defineInRange("basiliskPlayerParalyzeTicks", "playerParalyzeTicks", 50, 0, 20000,
            "Ticks the Paralyzed effect lasts on players.");
    public static final IntOption BASILISK_PREY_PETRIFY_COOLDOWN_TICKS = BASILISK.defineInRange("basiliskPreyPetrifyCooldownTicks", "preyPetrifyCooldownTicks", 500, 0, 20000,
            "Ticks between prey petrification checks.");
    public static final DoubleOption BASILISK_PREY_PETRIFY_RANGE = BASILISK.defineInRange("basiliskPreyPetrifyRange", "preyPetrifyRange", 8.0D, 0.0D, 128.0D,
            "Range in blocks for prey petrification checks.");
    public static final IntOption BASILISK_PREY_PETRIFY_TICKS = BASILISK.defineInRange("basiliskPreyPetrifyTicks", "preyPetrifyTicks", 200, 0, 20000,
            "Ticks the prey petrify effect lasts.");
    public static final DoubleOption BASILISK_STARE_RANGE = BASILISK.defineInRange("basiliskStareRange", "stareRange", 32.0D, 0.0D, 128.0D,
            "How far the petrifying stare reaches along its line of sight (the pink cone), in blocks.").when(AntarchyConfigVersion.BOSS_REWORK);
    public static final DoubleOption BASILISK_RUSH_DAMAGE = BASILISK.defineInRange("basiliskRushDamage", "rushDamage", 16.0D, 0.0D, 1024.0D,
            "Damage when the slither rush runs into you. The bite at the end of the rush uses attackDamage.").when(AntarchyConfigVersion.BOSS_REWORK);
    public static final DoubleOption BASILISK_SPIT_DAMAGE = BASILISK.defineInRange("basiliskSpitDamage", "spitDamage", 6.0D, 0.0D, 1024.0D,
            "Damage of a direct hit from the venom spit, on top of Poison II. Where it lands it leaves a small poison cloud.").when(AntarchyConfigVersion.BOSS_REWORK);
    public static final DoubleOption BASILISK_SWEEP_DAMAGE = BASILISK.defineInRange("basiliskSweepDamage", "sweepDamage", 18.0D, 0.0D, 1024.0D,
            "Damage of the tail sweep (second half of the fight).").when(AntarchyConfigVersion.BOSS_REWORK);

    private static final Group LUCID = mobs("lucid");
    public static final DoubleOption LUCID_ATTACK_RANGE = LUCID.defineInRange("lucidAttackRange", "attackRange", 9.0D, 1.0D, 32.0D,
            "Attack range in blocks. The Lucid fires its gravity blast when a target enters this radius.");
    public static final DoubleOption LUCID_PEARL_INVERTED_DURATION_SECONDS = LUCID.defineInRange("lucidPearlInvertedDurationSeconds", "pearlInvertedDurationSeconds", 6.0D, 0.0D, 3600.0D,
            "How long the Inverted effect from a Lucid pearl lasts, in seconds.");
    public static final DoubleOption LUCID_HEALTH = LUCID.defineInRange("lucidHealth", "health", 70.0D, 1.0D, 32768.0D, "Base max health.").tomlDefault(30.0D);
    public static final DoubleOption LUCID_ATTACK_DAMAGE = LUCID.defineInRange("lucidAttackDamage", "attackDamage", 4.0D, 0.0D, 1024.0D, "Base attack damage.");
    public static final DoubleOption LUCID_MOVEMENT_SPEED = LUCID.defineInRange("lucidMovementSpeed", "movementSpeed", 0.22D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption LUCID_FLYING_SPEED = LUCID.defineInRange("lucidFlyingSpeed", "flyingSpeed", 0.35D, 0.0D, 10.0D, "Base flying speed.");
    public static final DoubleOption LUCID_KNOCKBACK_RESISTANCE = LUCID.defineInRange("lucidKnockbackResistance", "knockbackResistance", 0.5D, 0.0D, 1.0D,
            "Base knockback resistance.");

    private static final Group VORTEX = mobs("vortex");
    public static final DoubleOption VORTEX_HEALTH = VORTEX.defineInRange("vortexHealth", "health", 70.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption VORTEX_ATTACK_DAMAGE = VORTEX.defineInRange("vortexAttackDamage", "attackDamage", 4.0D, 0.0D, 1024.0D,
            "Base attack damage.");
    public static final DoubleOption VORTEX_MOVEMENT_SPEED = VORTEX.defineInRange("vortexMovementSpeed", "movementSpeed", 0.22D, 0.0D, 10.0D,
            "Base movement speed.");
    public static final DoubleOption VORTEX_FLYING_SPEED = VORTEX.defineInRange("vortexFlyingSpeed", "flyingSpeed", 0.35D, 0.0D, 10.0D, "Base flying speed.");
    public static final IntOption VORTEX_MAX_ACTIVE_VORTEXES = VORTEX.defineInRange("vortexMaxActiveVortexes", "maxActiveVortexes", 3, 0, 32,
            "Maximum damaging wind vortexes one Vortex mob can maintain at once.");
    public static final IntOption WIND_VORTEX_DURATION_TICKS = VORTEX.defineInRange("windVortexDurationTicks", "windVortexDurationTicks", 240, 1, 1200,
            "Lifetime in ticks for wind vortexes spawned by Vortex charges or Vortex mobs.");
    public static final DoubleOption WIND_VORTEX_PULL_STRENGTH = VORTEX.defineInRange("windVortexPullStrength", "windVortexPullStrength", 0.32D, 0.0D, 4.0D,
            "How strongly wind vortexes pull entities toward their spiral path.");
    public static final DoubleOption WIND_VORTEX_LAUNCH_STRENGTH = VORTEX.defineInRange("windVortexLaunchStrength", "windVortexLaunchStrength", 1.0D, 0.0D, 4.0D,
            "Launch velocity multiplier applied when entities exit the top of a wind vortex.");
    public static final DoubleOption VORTEX_LENS_MIN_RADIUS = VORTEX.defineInRange("vortexLensMinRadius", "vortexLensMinRadius", 1.5D, 0.1D, 64.0D,
            "Top radius at signal strength 1 for Vortex Lens wind vortexes.");
    public static final DoubleOption VORTEX_LENS_MAX_RADIUS = VORTEX.defineInRange("vortexLensMaxRadius", "vortexLensMaxRadius", 10.0D, 0.1D, 128.0D,
            "Top radius at signal strength 15 for Vortex Lens wind vortexes.");
    public static final DoubleOption VORTEX_LENS_MIN_HEIGHT = VORTEX.defineInRange("vortexLensMinHeight", "vortexLensMinHeight", 3.0D, 0.5D, 128.0D,
            "Length at signal strength 1 for Vortex Lens wind vortexes.");
    public static final DoubleOption VORTEX_LENS_MAX_HEIGHT = VORTEX.defineInRange("vortexLensMaxHeight", "vortexLensMaxHeight", 20.0D, 0.5D, 256.0D,
            "Length at signal strength 15 for Vortex Lens wind vortexes.");
    public static final DoubleOption VORTEX_LENS_PULL_STRENGTH = VORTEX.defineInRange("vortexLensPullStrength", "vortexLensPullStrength", 0.65D, 0.0D, 8.0D,
            "How strongly redstone-powered Vortex Lens vortexes pull entities inward toward the lens.").tomlDefault(0.42D);
    public static final DoubleOption VORTEX_LENS_PUSH_STRENGTH = VORTEX.defineInRange("vortexLensPushStrength", "vortexLensPushStrength", 0.65D, 0.0D, 8.0D,
            "How strongly bluestone-powered Vortex Lens vortexes push entities outward from the lens.").tomlDefault(0.38D);
    public static final DoubleOption VORTEX_LENS_LAUNCH_STRENGTH = VORTEX.defineInRange("vortexLensLaunchStrength", "vortexLensLaunchStrength", 1.4D, 0.0D, 8.0D,
            "Launch velocity multiplier applied at the end of bluestone-powered Vortex Lens vortexes.").tomlDefault(1.15D);

    private static final Group DREAD_HALLUCINATION_SOUNDS = mobs("dread.hallucinationSounds");
    public static final BooleanOption DREAD_HALLUCINATION_SOUNDS_ENABLED = DREAD_HALLUCINATION_SOUNDS.define("dreadHallucinationSoundsEnabled", "enabled", true,
            "If false, the Dread effect will not play random hallucination sounds. Sound pool tag: data/antarchy/tags/sound_event/dread_hallucination_sounds.json");
    public static final DoubleOption DREAD_HALLUCINATION_SOUND_MIN_INTERVAL = DREAD_HALLUCINATION_SOUNDS.defineInRange("dreadHallucinationSoundMinInterval", "minIntervalSeconds", 3.0D, 0.1D, 300.0D,
            "Minimum seconds between hallucination sound triggers.");
    public static final DoubleOption DREAD_HALLUCINATION_SOUND_MAX_INTERVAL = DREAD_HALLUCINATION_SOUNDS.defineInRange("dreadHallucinationSoundMaxInterval", "maxIntervalSeconds", 10.0D, 0.1D, 300.0D,
            "Maximum seconds between hallucination sound triggers.");

    private static final Group DREAD_HALLUCINATION_MOBS = mobs("dread.hallucinationMobs");
    public static final BooleanOption DREAD_HALLUCINATION_MOBS_ENABLED = DREAD_HALLUCINATION_MOBS.define("dreadHallucinationMobsEnabled", "enabled", true,
            "If false, the Dread effect will not render apparitions.");
    public static final DoubleOption DREAD_HALLUCINATION_MOB_MIN_INTERVAL = DREAD_HALLUCINATION_MOBS.defineInRange("dreadHallucinationMobMinInterval", "minIntervalSeconds", 6.0D, 0.1D, 300.0D,
            "Minimum seconds between apparition spawns.");
    public static final DoubleOption DREAD_HALLUCINATION_MOB_MAX_INTERVAL = DREAD_HALLUCINATION_MOBS.defineInRange("dreadHallucinationMobMaxInterval", "maxIntervalSeconds", 16.0D, 0.1D, 300.0D,
            "Maximum seconds between apparition spawns.");

    private static final Group CRAWLING_BLIGHT = mobs("crawlingBlight");
    public static final DoubleOption CRAWLING_BLIGHT_HEALTH = CRAWLING_BLIGHT.defineInRange("crawlingBlightHealth", "health", 15.0D, 1.0D, 32768.0D,
            "Base max health.");
    public static final DoubleOption CRAWLING_BLIGHT_ATTACK_DAMAGE = CRAWLING_BLIGHT.defineInRange("crawlingBlightAttackDamage", "attackDamage", 6.0D, 0.0D, 1024.0D,
            "Base attack damage.");

    private static final Group SKULKING_FRIGHT = mobs("skulkingFright");
    public static final DoubleOption SKULKING_FRIGHT_HEALTH = SKULKING_FRIGHT.defineInRange("skulkingFrightHealth", "health", 15.0D, 1.0D, 32768.0D,
            "Base max health.");
    public static final DoubleOption SKULKING_FRIGHT_ATTACK_DAMAGE = SKULKING_FRIGHT.defineInRange("skulkingFrightAttackDamage", "attackDamage", 6.0D, 0.0D, 1024.0D,
            "Base attack damage.");

    private static final Group MANTICORE = mobs("manticore");
    public static final DoubleOption MANTICORE_HEALTH = MANTICORE.defineInRange("manticoreHealth", "health", 60.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption MANTICORE_ATTACK_DAMAGE = MANTICORE.defineInRange("manticoreAttackDamage", "attackDamage", 11.0D, 0.0D, 1024.0D,
            "Base attack damage for bites and stings.");
    public static final IntOption MANTICORE_STING_POISON_TICKS = MANTICORE.defineInRange("manticoreStingPoisonTicks", "stingPoisonTicks", 100, 0, 12000,
            "Poison duration in ticks applied by a Manticore sting.");
    public static final IntOption QUEEN_MANTICORE_CAP = MANTICORE.defineInRange("queenManticoreCap", "queenSummonCap", 15, 1, 200,
            "Maximum number of living Manticores a single Queen may keep summoned.").tomlDefault(6);
    public static final IntOption QUEEN_MANTICORE_SUMMON_COOLDOWN_TICKS = MANTICORE.defineInRange("queenManticoreSummonCooldownTicks", "queenSummonCooldownTicks", 800, 20, 200000,
            "Ticks between Queen Manticore summon attempts.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final IntOption QUEEN_MANTICORE_SUMMON_COUNT = MANTICORE.defineInRange("queenManticoreSummonCount", "queenSummonCount", 2, 1, 32,
            "Maximum Manticores created by one Queen summon attempt.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);
    public static final DoubleOption QUEEN_MANTICORE_SUMMON_RANGE = MANTICORE.defineInRange("queenManticoreSummonRange", "queenSummonRange", 24.0D, 4.0D, 128.0D,
            "Maximum horizontal distance from the Queen used for Manticore spawn positions.").when(AntarchyConfigVersion.OLD_QUEEN_ATTACKS);

    private static final Group JERRY = mobs("jerry");
    public static final DoubleOption JERRY_INFANT_HEALTH = JERRY.defineInRange("jerryInfantHealth", "infantHealth", 20.0D, 1.0D, 32768.0D,
            "Infant Jerry max health.");
    public static final DoubleOption JERRY_INFANT_ATTACK_DAMAGE = JERRY.defineInRange("jerryInfantAttackDamage", "infantAttackDamage", 2.0D, 0.0D, 1024.0D,
            "Infant Jerry damage per attached damage tick.");
    public static final DoubleOption JERRY_MATURE_HEALTH = JERRY.defineInRange("jerryMatureHealth", "matureHealth", 40.0D, 1.0D, 32768.0D,
            "Mature Jerry max health.");
    public static final DoubleOption JERRY_MATURE_ATTACK_DAMAGE = JERRY.defineInRange("jerryMatureAttackDamage", "matureAttackDamage", 3.5D, 0.0D, 1024.0D,
            "Mature Jerry damage per attached damage tick.");
    public static final DoubleOption JERRY_ALPHA_HEALTH = JERRY.defineInRange("jerryAlphaHealth", "alphaHealth", 60.0D, 1.0D, 32768.0D,
            "Alpha Jerry max health.");
    public static final DoubleOption JERRY_ALPHA_ATTACK_DAMAGE = JERRY.defineInRange("jerryAlphaAttackDamage", "alphaAttackDamage", 6.0D, 0.0D, 1024.0D,
            "Alpha Jerry attack damage.");
    public static final DoubleOption JERRY_GAMMA_HEALTH = JERRY.defineInRange("jerryGammaHealth", "gammaHealth", 60.0D, 1.0D, 32768.0D,
            "Gamma Jerry max health.");
    public static final DoubleOption JERRY_GAMMA_ATTACK_DAMAGE = JERRY.defineInRange("jerryGammaAttackDamage", "gammaAttackDamage", 7.0D, 0.0D, 1024.0D,
            "Gamma Jerry melee attack damage.");

    private static final Group CHEEP = mobs("cheep");
    public static final DoubleOption CHEEP_HEALTH = CHEEP.defineInRange("cheepHealth", "health", 8.0D, 1.0D, 32768.0D, "Base max health.");
    public static final DoubleOption CHEEP_ATTACK_DAMAGE = CHEEP.defineInRange("cheepAttackDamage", "attackDamage", 3.0D, 0.0D, 1024.0D, "Base attack damage.");

    private static final Group DORRIE = mobs("dorrie");
    public static final DoubleOption DORRIE_HEALTH = DORRIE.defineInRange("dorrieHealth", "health", 60.0D, 1.0D, 32768.0D, "Base max health.");

    private static final Group OURANWOOD_DEER = mobs("ouranwood_deer");
    public static final DoubleOption OURANWOOD_DEER_HEALTH = OURANWOOD_DEER.defineInRange("ouranwoodDeerHealth", "health", 20.0D, 1.0D, 32768.0D,
            "Base max health.");

    private static final Group GLIMMER = mobs("glimmer");
    public static final DoubleOption GLIMMER_HEALTH = GLIMMER.defineInRange("glimmerHealth", "health", 20.0D, 1.0D, 32768.0D, "Base max health.");

    private static final Group HERCULES_BEETLE = mobs("herculesBeetle");
    public static final DoubleOption HERCULES_BEETLE_HEALTH = HERCULES_BEETLE.defineInRange("herculesBeetleHealth", "health", AntarchyConfigVersion.HERCULES_BEETLE_HEALTH, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(AntarchyConfigVersion.HERCULES_BEETLE_HEALTH_TOML);
    public static final DoubleOption HERCULES_BEETLE_ATTACK_DAMAGE = HERCULES_BEETLE.defineInRange("herculesBeetleAttackDamage", "attackDamage", AntarchyConfigVersion.HERCULES_BEETLE_ATTACK_DAMAGE, 0.0D, 1024.0D,
            "Base melee damage for ground and flying attacks.");
    public static final DoubleOption HERCULES_BEETLE_CHARGE_DAMAGE = HERCULES_BEETLE.defineInRange("herculesBeetleChargeDamage", "chargeDamage", AntarchyConfigVersion.HERCULES_BEETLE_CHARGE_DAMAGE, 0.0D, 1024.0D,
            "AOE impact damage dealt when a charge collides.");
    public static final DoubleOption HERCULES_BEETLE_ARMOR_PIERCE = HERCULES_BEETLE.defineInRange("herculesBeetleArmorPierce", "armorPierce", 0.5D, 0.0D, 1.0D,
            "How much of the armor and Protection reduction the boss fight ignores. 0 leaves armor as it is, 1 ignores it.");
    public static final DoubleOption HERCULES_BEETLE_MOST_HEALTH_PER_HIT = HERCULES_BEETLE.defineInRange("herculesBeetleMostHealthPerHit", "mostHealthPerHit", 0.6D, 0.05D, 1.0D,
            "The largest share of a target's max health one hit can take, after armor. 1 turns the limit off.");
    public static final DoubleOption HERCULES_BEETLE_DAMAGE_RANGE = HERCULES_BEETLE.defineInRange("herculesBeetleDamageRange", "damageRange", 25.0D, 1.0D, 256.0D,
            "Range in blocks a player must be within for the Hercules Beetle to be able to take damage. Prevents cheesing it from outside its aggro range.");
    public static final DoubleOption GLIMMER_HERCULES_BEETLE_HEALTH_MULTIPLIER = HERCULES_BEETLE.defineInRange("glimmerHerculesBeetleHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Hercules Beetle summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_HERCULES_BEETLE_DAMAGE_MULTIPLIER = HERCULES_BEETLE.defineInRange("glimmerHerculesBeetleDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Hercules Beetle's attacks.");
    public static final DoubleOption GLIMMER_HERCULES_BEETLE_COOLDOWN_MULTIPLIER = HERCULES_BEETLE.defineInRange("glimmerHerculesBeetleCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Cooldown multiplier for the Glimmer Hercules Beetle's cry, attack and charge cooldowns (lower = more often).");

    private static final Group TORETERROR = mobs("toreterror");
    public static final DoubleOption TORETERROR_HEALTH = TORETERROR.defineInRange("toreterrorHealth", "health", 450.0D, 1.0D, 32768.0D,
            "Base max health.").tomlDefault(300.0D);
    public static final DoubleOption TORETERROR_DAMAGE_RANGE = TORETERROR.defineInRange("toreterrorDamageRange", "damageRange", 25.0D, 1.0D, 256.0D,
            "Range in blocks a player must be within for the Toreterror to be able to take damage. Prevents cheesing it from outside its aggro range.");
    public static final DoubleOption TORETERROR_JUMP_ATTACK_DAMAGE = TORETERROR.defineInRange("toreterrorJumpAttackDamage", "jumpAttackDamage", 14.0D, 0.0D, 1024.0D,
            "Damage dealt by the jump shockwave.");
    public static final DoubleOption TORETERROR_JUMP_ATTACK_KNOCKBACK = TORETERROR.defineInRange("toreterrorJumpAttackKnockback", "jumpAttackKnockback", 2.5D, 0.0D, 10.0D,
            "Knockback strength of the jump shockwave.");
    public static final DoubleOption TORETERROR_SPIN_DAMAGE = TORETERROR.defineInRange("toreterrorSpinDamage", "spinDamage", 6.0D, 0.0D, 1024.0D,
            "Damage per spin-attack tick.").tomlDefault(8.0D);
    public static final DoubleOption TORETERROR_SPIN_KNOCKBACK = TORETERROR.defineInRange("toreterrorSpinKnockback", "spinKnockback", 0.9D, 0.0D, 10.0D,
            "Knockback strength of the spin attack.").tomlDefault(1.5D);
    public static final DoubleOption TORETERROR_PROJECTILE_DAMAGE_MULTIPLIER = TORETERROR.defineInRange("toreterrorProjectileDamageMultiplier", "projectileDamageMultiplier", 0.5D, 0.0D, 1.0D,
            "Damage multiplier applied to projectile hits on the Toreterror (0.5 = half damage).");
    public static final DoubleOption GLIMMER_TORETERROR_HEALTH_MULTIPLIER = TORETERROR.defineInRange("glimmerToreterrorHealthMultiplier", "glimmerHealthMultiplier", 1.75D, 0.1D, 100.0D,
            "Max health multiplier for the Glimmer Toreterror summoned with a Glimmer Sigil.");
    public static final DoubleOption GLIMMER_TORETERROR_DAMAGE_MULTIPLIER = TORETERROR.defineInRange("glimmerToreterrorDamageMultiplier", "glimmerDamageMultiplier", 1.35D, 0.0D, 100.0D,
            "Damage multiplier for the Glimmer Toreterror's jump, spin, and water bomb attacks.");
    public static final DoubleOption GLIMMER_TORETERROR_COOLDOWN_MULTIPLIER = TORETERROR.defineInRange("glimmerToreterrorCooldownMultiplier", "glimmerCooldownMultiplier", 0.65D, 0.05D, 10.0D,
            "Attack cooldown multiplier for the Glimmer Toreterror (lower = attacks more often).");
    public static final DoubleOption WATER_BOMB_DAMAGE = TORETERROR.defineInRange("waterBombDamage", "waterBombDamage", 6.0D, 0.0D, 1024.0D,
            "Damage dealt by a Water Bomb hit.");
    public static final IntOption WATER_BOMB_LIFETIME_TICKS = TORETERROR.defineInRange("waterBombLifetimeTicks", "waterBombLifetimeTicks", 120, 1, 6000,
            "Ticks before a Water Bomb despawns.");
    public static final DoubleOption WATER_BOMB_GRAVITY = TORETERROR.defineInRange("waterBombGravity", "waterBombGravity", 0.12D, 0.0D, 2.0D,
            "Gravity applied to Water Bombs (higher = steeper arc).");
    public static final DoubleOption WATER_BOMB_KNOCKBACK = TORETERROR.defineInRange("waterBombKnockback", "waterBombKnockback", 1.2D, 0.0D, 10.0D,
            "Knockback strength when a Water Bomb hits an entity.");

    private static final Group MOB_GEAR = mobs("mobGear").when(AntarchyConfigVersion.MOB_GEAR);
    public static final BooleanOption MOB_GEAR_SCALING_ENABLED = MOB_GEAR.define("mobGearScalingEnabled", "scalingEnabled", false,
            "If true, zombies and skeletons spawn with iron, diamond, netherite or Ultimate gear to match the armor of nearby players.");
    public static final DoubleOption MOB_GEAR_HOVERBOARD_CHANCE = MOB_GEAR.defineInRange("mobGearHoverboardChance", "hoverboardChance", 0.08D, 0.0D, 1.0D,
            "Chance for a zombie or skeleton that gets scaled gear to spawn riding a hoverboard. Multiplied by the difficulty multiplier.");
    public static final DoubleOption MOB_GEAR_SLOT_CHANCE = MOB_GEAR.defineInRange("mobGearSlotChance", "slotChance", 0.6D, 0.0D, 1.0D,
            "Chance for each of the chestplate, leggings and boots slots to be filled. Rolled per slot.");
    public static final DoubleOption MOB_GEAR_HELMET_CHANCE = MOB_GEAR.defineInRange("mobGearHelmetChance", "helmetChance", 0.3D, 0.0D, 1.0D,
            "Chance for the helmet slot to be filled. Kept lower because helmets stop undead burning in daylight.");
    public static final DoubleOption MOB_GEAR_LOWER_TIER_CHANCE = MOB_GEAR.defineInRange("mobGearLowerTierChance", "lowerTierChance", 0.25D, 0.0D, 1.0D,
            "Chance for each piece to be one tier below the players' tier.");
    public static final DoubleOption MOB_GEAR_WEAPON_CHANCE = MOB_GEAR.defineInRange("mobGearWeaponChance", "weaponChance", 0.25D, 0.0D, 1.0D,
            "Chance for an unarmed zombie to spawn with a sword of the same tier. Never better than netherite.");
    public static final BooleanOption MOB_GEAR_ULTIMATE_ENCHANTED = MOB_GEAR.define("mobGearUltimateEnchanted", "ultimateEnchanted", true,
            "If true, Ultimate Armor on mobs has the same innate Protection as the player's. Does nothing if ultimateArmor.comesEnchanted is off.");
    public static final DoubleOption MOB_GEAR_EASY_CHANCE_MULTIPLIER = MOB_GEAR.defineInRange("mobGearEasyChanceMultiplier", "easyChanceMultiplier", 0.5D, 0.0D, 10.0D,
            "Multiplies every mob gear chance on Easy.");
    public static final DoubleOption MOB_GEAR_HARD_CHANCE_MULTIPLIER = MOB_GEAR.defineInRange("mobGearHardChanceMultiplier", "hardChanceMultiplier", 1.25D, 0.0D, 10.0D,
            "Multiplies every mob gear chance on Hard.");
    public static final DoubleOption MOB_GEAR_EXTREME_CHANCE_MULTIPLIER = MOB_GEAR.defineInRange("mobGearExtremeChanceMultiplier", "extremeChanceMultiplier", 1.5D, 0.0D, 10.0D,
            "Multiplies every mob gear chance when an addon sets a difficulty above Hard.");
    public static final DoubleOption MOB_GEAR_HARD_HIGHER_TIER_CHANCE = MOB_GEAR.defineInRange("mobGearHardHigherTierChance", "hardHigherTierChance", 0.1D, 0.0D, 1.0D,
            "Chance on Hard for each piece to be one tier above the players' tier.");
    public static final DoubleOption MOB_GEAR_EXTREME_HIGHER_TIER_CHANCE = MOB_GEAR.defineInRange("mobGearExtremeHigherTierChance", "extremeHigherTierChance", 0.25D, 0.0D, 1.0D,
            "Chance for each piece to be one tier above the players' tier when an addon sets a difficulty above Hard.");
    public static final DoubleOption MOB_GEAR_PLAYER_RANGE = MOB_GEAR.defineInRange("mobGearPlayerRange", "playerRange", 64.0D, 1.0D, 256.0D,
            "Players within this many blocks count. The least armored one sets the tier.");
    public static final DoubleOption MOB_GEAR_IRON_SCORE = MOB_GEAR.defineInRange("mobGearIronScore", "ironScore", 10.0D, 0.0D, 4096.0D,
            "Player armor plus armor toughness needed for iron gear. A full iron set is 15.");
    public static final DoubleOption MOB_GEAR_DIAMOND_SCORE = MOB_GEAR.defineInRange("mobGearDiamondScore", "diamondScore", 22.0D, 0.0D, 4096.0D,
            "Player armor plus armor toughness needed for diamond gear. A full diamond set is 28.");
    public static final DoubleOption MOB_GEAR_NETHERITE_SCORE = MOB_GEAR.defineInRange("mobGearNetheriteScore", "netheriteScore", 30.0D, 0.0D, 4096.0D,
            "Player armor plus armor toughness needed for netherite gear. A full netherite set is 32.");
    public static final DoubleOption MOB_GEAR_ULTIMATE_SCORE = MOB_GEAR.defineInRange("mobGearUltimateScore", "ultimateScore", 35.0D, 0.0D, 4096.0D,
            "Player armor plus armor toughness needed for Ultimate gear. A full Ultimate set is 36.");
    public static final BooleanOption TERMITES_FEAR_BLOCK_LIGHT = fabricOnly(MOBS, "termitesFearBlockLight", true);
    public static final DoubleOption AXE_BLACK_HOLE_RADIUS = fabricOnly(MOBS, "axeBlackHoleRadius", 28.0D);
    public static final IntOption AXE_BLACK_HOLE_ACTIVE_TICKS = fabricOnly(MOBS, "axeBlackHoleActiveTicks", 120);
    public static final DoubleOption AXE_BLACK_HOLE_PULL_STRENGTH = fabricOnly(MOBS, "axeBlackHolePullStrength", 0.16D);
    public static final IntOption AXE_BLACK_HOLE_BLOCK_SUCTION_CAP = fabricOnly(MOBS, "axeBlackHoleBlockSuctionCap", 160);

    private static final Group BASILISK_DAGGER = tools("basiliskDagger");
    public static final DoubleOption BASILISK_DAGGER_ATTACK_DAMAGE = BASILISK_DAGGER.defineInRange("basiliskDaggerAttackDamage", "attackDamage", 6.0D, 0.0D, 1024.0D,
            "Attack damage.");
    public static final DoubleOption BASILISK_DAGGER_ATTACK_SPEED = BASILISK_DAGGER.defineInRange("basiliskDaggerAttackSpeed", "attackSpeed", -1.8D, -10.0D, 10.0D,
            "Attack speed.");
    public static final IntOption BASILISK_DAGGER_POISON_DURATION_TICKS = BASILISK_DAGGER.defineInRange("basiliskDaggerPoisonDurationTicks", "poisonDurationTicks", 200, 0, 20000,
            "Poison duration applied on hit.");
    public static final IntOption BASILISK_DAGGER_POISON_AMPLIFIER = BASILISK_DAGGER.defineInRange("basiliskDaggerPoisonAmplifier", "poisonAmplifier", 2, 0, 10,
            "Poison level applied on hit (0 = I).");

    private static final Group ULTIMATE_TOOLS = tools("ultimateTools");
    public static final DoubleOption ULTIMATE_SWORD_ATTACK_DAMAGE = ULTIMATE_TOOLS.defineInRange("ultimateSwordAttackDamage", "swordAttackDamage", 34.0D, 0.0D, 1024.0D,
            "Attack damage of the Ultimate Sword.").tomlDefault(30.0D);
    public static final DoubleOption ULTIMATE_SWORD_ATTACK_SPEED = ULTIMATE_TOOLS.defineInRange("ultimateSwordAttackSpeed", "swordAttackSpeed", -2.4D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Sword.");
    public static final DoubleOption ULTIMATE_PICKAXE_ATTACK_DAMAGE = ULTIMATE_TOOLS.defineInRange("ultimatePickaxeAttackDamage", "pickaxeAttackDamage", 24.0D, 0.0D, 1024.0D,
            "Attack damage of the Ultimate Pickaxe.").tomlDefault(22.0D);
    public static final DoubleOption ULTIMATE_PICKAXE_ATTACK_SPEED = ULTIMATE_TOOLS.defineInRange("ultimatePickaxeAttackSpeed", "pickaxeAttackSpeed", -2.8D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Pickaxe.");
    public static final DoubleOption ULTIMATE_AXE_ATTACK_DAMAGE = ULTIMATE_TOOLS.defineInRange("ultimateAxeAttackDamage", "axeAttackDamage", 42.0D, 0.0D, 1024.0D,
            "Attack damage of the Ultimate Axe.").tomlDefault(38.0D);
    public static final DoubleOption ULTIMATE_AXE_ATTACK_SPEED = ULTIMATE_TOOLS.defineInRange("ultimateAxeAttackSpeed", "axeAttackSpeed", -3.0D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Axe.");
    public static final DoubleOption ULTIMATE_SHOVEL_ATTACK_DAMAGE = ULTIMATE_TOOLS.defineInRange("ultimateShovelAttackDamage", "shovelAttackDamage", 26.0D, 0.0D, 1024.0D,
            "Attack damage of the Ultimate Shovel.").tomlDefault(24.0D);
    public static final DoubleOption ULTIMATE_SHOVEL_ATTACK_SPEED = ULTIMATE_TOOLS.defineInRange("ultimateShovelAttackSpeed", "shovelAttackSpeed", -3.0D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Shovel.");
    public static final DoubleOption ULTIMATE_HOE_ATTACK_DAMAGE = ULTIMATE_TOOLS.defineInRange("ultimateHoeAttackDamage", "hoeAttackDamage", 8.0D, 0.0D, 1024.0D,
            "Attack damage of the Ultimate Hoe.");
    public static final DoubleOption ULTIMATE_HOE_ATTACK_SPEED = ULTIMATE_TOOLS.defineInRange("ultimateHoeAttackSpeed", "hoeAttackSpeed", 0.0D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Hoe.");
    public static final IntOption ULTIMATE_TOOL_ENCHANTABILITY = ULTIMATE_TOOLS.defineInRange("ultimateToolEnchantability", "toolEnchantability", 25, 0, 100,
            "Enchantability for all Ultimate tools.");
    public static final BooleanOption ULTIMATE_TOOLS_THREE_BY_THREE_ENABLED = ULTIMATE_TOOLS.define("ultimateToolsThreeByThreeEnabled", "threeByThreeEnabled", true,
            "If false, Ultimate pickaxe, axe, shovel, and hoe lose their 3x3 mining mode and tooltip.");
    public static final BooleanOption ULTIMATE_TOOLS_VEIN_MINING_ENABLED = ULTIMATE_TOOLS.define("ultimateToolsVeinMiningEnabled", "veinMiningEnabled", true,
            "If false, the Ultimate Pickaxe and Axe lose Vein Mining and the Battle Axe stops felling trees.");
    public static final IntOption ULTIMATE_TOOLS_VEIN_MINING_MAX_BLOCKS = ULTIMATE_TOOLS.defineInRange("ultimateToolsVeinMiningMaxBlocks", "veinMiningMaxBlocks", 64, 1, 1024,
            "Most extra blocks the Ultimate Pickaxe or Axe breaks in one Vein Mining swing. Logs use treeFellingMaxLogs instead.");
    public static final IntOption ULTIMATE_TOOLS_TREE_FELLING_MAX_LOGS = ULTIMATE_TOOLS.defineInRange("ultimateToolsTreeFellingMaxLogs", "treeFellingMaxLogs", 128, 1, 1024,
            "Most extra logs broken at once by Vein Mining on logs or by the Battle Axe.");

    private static final Group ULTIMATE_BOW = tools("ultimateBow");
    public static final DoubleOption ULTIMATE_BOW_ATTACK_DAMAGE = ULTIMATE_BOW.defineInRange("ultimateBowAttackDamage", "attackDamage", 18.0D, 0.0D, 1024.0D,
            "Damage dealt to non-player targets.");
    public static final DoubleOption ULTIMATE_BOW_PLAYER_HEAL = ULTIMATE_BOW.defineInRange("ultimateBowPlayerHeal", "playerHeal", 8.0D, 0.0D, 1024.0D,
            "Health restored to players hit by arrows from this bow.");
    public static final DoubleOption ULTIMATE_BOW_DRAW_SPEED_MULTIPLIER = ULTIMATE_BOW.defineInRange("ultimateBowDrawSpeedMultiplier", "drawSpeedMultiplier", 2.5D, 0.1D, 16.0D,
            "Draw speed relative to a normal bow. 2.5 = 2.5x as fast.");
    public static final BooleanOption ULTIMATE_BOW_COMES_ENCHANTED_WITH_FLAME = ULTIMATE_BOW.define("ultimateBowComesEnchantedWithFlame", "comesEnchantedWithFlame", true,
            "If true, Ultimate Bows are automatically given and keep the Flame enchant.");
    public static final IntOption ULTIMATE_BOW_ENCHANTABILITY = ULTIMATE_BOW.defineInRange("ultimateBowEnchantability", "enchantability", 20, 0, 100,
            "Enchantability of the Ultimate Bow.");

    private static final Group ULTIMATE_CROSSBOW = tools("ultimateCrossbow");
    public static final DoubleOption ULTIMATE_CROSSBOW_ATTACK_DAMAGE = ULTIMATE_CROSSBOW.defineInRange("ultimateCrossbowAttackDamage", "attackDamage", 8.0D, 0.0D, 1024.0D,
            "Damage dealt by projectiles fired from the Ultimate Crossbow.");
    public static final DoubleOption ULTIMATE_CROSSBOW_CHARGE_SPEED_MULTIPLIER = ULTIMATE_CROSSBOW.defineInRange("ultimateCrossbowChargeSpeedMultiplier", "chargeSpeedMultiplier", 0.25D, 0.01D, 16.0D,
            "Charge speed relative to a normal crossbow. Below 1.0 is slower.",
            "Default 0.25 means 4x slower (16-arrow full load ~5 s). Quick Charge still applies.");
    public static final IntOption ULTIMATE_CROSSBOW_ENCHANTABILITY = ULTIMATE_CROSSBOW.defineInRange("ultimateCrossbowEnchantability", "enchantability", 20, 0, 100,
            "Enchantability of the Ultimate Crossbow.");

    private static final Group ULTIMATE_MACE = tools("ultimateMace");
    public static final DoubleOption ULTIMATE_MACE_DAMAGE_MULTIPLIER = ULTIMATE_MACE.defineInRange("ultimateMaceDamageMultiplier", "damageMultiplier", 1.5D, 0.1D, 16.0D,
            "Multiplier on both base damage and smash bonus. 1.5 = 50% stronger than a normal mace.");
    public static final DoubleOption ULTIMATE_MACE_ATTACK_SPEED = ULTIMATE_MACE.defineInRange("ultimateMaceAttackSpeed", "attackSpeed", -3.4D, -10.0D, 10.0D,
            "Attack speed of the Ultimate Mace.");
    public static final IntOption ULTIMATE_MACE_ENCHANTABILITY = ULTIMATE_MACE.defineInRange("ultimateMaceEnchantability", "enchantability", 20, 0, 100,
            "Enchantability of the Ultimate Mace.");

    private static final Group ULTIMATE_ARMOR = tools("ultimateArmor");
    public static final BooleanOption ULTIMATE_ARMOR_COMES_ENCHANTED = ULTIMATE_ARMOR.define("ultimateArmorComesEnchanted", "comesEnchanted", true,
            "If true, newly crafted Ultimate Armor has Protection, Fire Protection, Projectile Protection, and Blast Protection.");
    public static final IntOption ULTIMATE_ARMOR_ENCHANTABILITY = ULTIMATE_ARMOR.defineInRange("ultimateArmorEnchantability", "enchantability", 10, 0, 100,
            "Enchantability for all Ultimate Armor pieces.");
    public static final IntOption ULTIMATE_HELMET_ARMOR_VALUE = ULTIMATE_ARMOR.defineInRange("ultimateHelmetArmorValue", "helmetArmor", 6, 0, 100,
            "Armor points of the Ultimate Helmet.").tomlDefault(4);
    public static final IntOption ULTIMATE_CHESTPLATE_ARMOR_VALUE = ULTIMATE_ARMOR.defineInRange("ultimateChestplateArmorValue", "chestplateArmor", 11, 0, 100,
            "Armor points of the Ultimate Chestplate.").tomlDefault(9);
    public static final IntOption ULTIMATE_LEGGINGS_ARMOR_VALUE = ULTIMATE_ARMOR.defineInRange("ultimateLeggingsArmorValue", "leggingsArmor", 9, 0, 100,
            "Armor points of the Ultimate Leggings.").tomlDefault(7);
    public static final IntOption ULTIMATE_BOOTS_ARMOR_VALUE = ULTIMATE_ARMOR.defineInRange("ultimateBootsArmorValue", "bootsArmor", 6, 0, 100,
            "Armor points of the Ultimate Boots.").tomlDefault(4);
    public static final DoubleOption ULTIMATE_HELMET_ARMOR_TOUGHNESS = ULTIMATE_ARMOR.defineInRange("ultimateHelmetArmorToughness", "helmetToughness", 4.5D, 0.0D, 100.0D,
            "Armor toughness of the Ultimate Helmet.").tomlDefault(3.0D);
    public static final DoubleOption ULTIMATE_CHESTPLATE_ARMOR_TOUGHNESS = ULTIMATE_ARMOR.defineInRange("ultimateChestplateArmorToughness", "chestplateToughness", 4.5D, 0.0D, 100.0D,
            "Armor toughness of the Ultimate Chestplate.").tomlDefault(3.0D);
    public static final DoubleOption ULTIMATE_LEGGINGS_ARMOR_TOUGHNESS = ULTIMATE_ARMOR.defineInRange("ultimateLeggingsArmorToughness", "leggingsToughness", 4.5D, 0.0D, 100.0D,
            "Armor toughness of the Ultimate Leggings.").tomlDefault(3.0D);
    public static final DoubleOption ULTIMATE_BOOTS_ARMOR_TOUGHNESS = ULTIMATE_ARMOR.defineInRange("ultimateBootsArmorToughness", "bootsToughness", 4.5D, 0.0D, 100.0D,
            "Armor toughness of the Ultimate Boots.").tomlDefault(3.0D);
    public static final DoubleOption ULTIMATE_ARMOR_KNOCKBACK_RESISTANCE = ULTIMATE_ARMOR.defineInRange("ultimateArmorKnockbackResistance", "knockbackResistance", 0.15D, 0.0D, 1.0D,
            "Knockback resistance granted by each Ultimate Armor piece.").tomlDefault(0.1D);

    private static final Group ROYAL_GEAR = tools("royalGear");
    public static final BooleanOption ROYAL_ARMOR_COMES_ENCHANTED = ROYAL_GEAR.define("royalArmorComesEnchanted", "comesEnchanted", true);
    public static final IntOption ROYAL_ARMOR_PROTECTION_LEVEL = ROYAL_GEAR.defineInRange("royalArmorProtectionLevel", "protectionLevel", 10, 0, 100);
    public static final IntOption ROYAL_ARMOR_ENCHANTABILITY = ROYAL_GEAR.defineInRange("royalArmorEnchantability", "enchantability", 30, 0, 100);
    public static final IntOption ROYAL_ARMOR_DURABILITY_MULTIPLIER = ROYAL_GEAR.defineInRange("royalArmorDurabilityMultiplier", "durabilityMultiplier", 93, 0, 1000);
    public static final IntOption ROYAL_GUARDIAN_HELMET_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalGuardianHelmetArmorValue", "guardianHelmetArmor", 5, 0, 100);
    public static final IntOption ROYAL_GUARDIAN_CHESTPLATE_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalGuardianChestplateArmorValue", "guardianChestplateArmor", 10, 0, 100);
    public static final IntOption ROYAL_GUARDIAN_LEGGINGS_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalGuardianLeggingsArmorValue", "guardianLeggingsArmor", 8, 0, 100);
    public static final IntOption ROYAL_GUARDIAN_BOOTS_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalGuardianBootsArmorValue", "guardianBootsArmor", 5, 0, 100);
    public static final DoubleOption ROYAL_GUARDIAN_ARMOR_TOUGHNESS = ROYAL_GEAR.defineInRange("royalGuardianArmorToughness", "guardianArmorToughness", 4.0D, 0.0D, 100.0D);
    public static final DoubleOption ROYAL_GUARDIAN_ARMOR_KNOCKBACK_RESISTANCE = ROYAL_GEAR.defineInRange("royalGuardianArmorKnockbackResistance", "guardianArmorKnockbackResistance", 0.15D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_GUARDIAN_HELMET_JUDGMENT_BONUS = ROYAL_GEAR.defineInRange("royalGuardianHelmetJudgmentBonus", "guardianHelmetJudgmentBonus", 0.06D, 0.0D, 10.0D);
    public static final DoubleOption ROYAL_GUARDIAN_CHESTPLATE_JUDGMENT_BONUS = ROYAL_GEAR.defineInRange("royalGuardianChestplateJudgmentBonus", "guardianChestplateJudgmentBonus", 0.08D, 0.0D, 10.0D);
    public static final DoubleOption ROYAL_GUARDIAN_LEGGINGS_JUDGMENT_BONUS = ROYAL_GEAR.defineInRange("royalGuardianLeggingsJudgmentBonus", "guardianLeggingsJudgmentBonus", 0.07D, 0.0D, 10.0D);
    public static final DoubleOption ROYAL_GUARDIAN_BOOTS_JUDGMENT_BONUS = ROYAL_GEAR.defineInRange("royalGuardianBootsJudgmentBonus", "guardianBootsJudgmentBonus", 0.05D, 0.0D, 10.0D);
    public static final IntOption ROYAL_GUARDIAN_JUDGMENT_DURATION_TICKS = ROYAL_GEAR.defineInRange("royalGuardianJudgmentDurationTicks", "guardianJudgmentDurationTicks", 160, 1, 72000);
    public static final IntOption ROYAL_ASSAILANT_HELMET_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalAssailantHelmetArmorValue", "assailantHelmetArmor", 5, 0, 100);
    public static final IntOption ROYAL_ASSAILANT_CHESTPLATE_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalAssailantChestplateArmorValue", "assailantChestplateArmor", 10, 0, 100);
    public static final IntOption ROYAL_ASSAILANT_LEGGINGS_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalAssailantLeggingsArmorValue", "assailantLeggingsArmor", 8, 0, 100);
    public static final IntOption ROYAL_ASSAILANT_BOOTS_ARMOR_VALUE = ROYAL_GEAR.defineInRange("royalAssailantBootsArmorValue", "assailantBootsArmor", 5, 0, 100);
    public static final DoubleOption ROYAL_ASSAILANT_ARMOR_TOUGHNESS = ROYAL_GEAR.defineInRange("royalAssailantArmorToughness", "assailantArmorToughness", 3.0D, 0.0D, 100.0D);
    public static final DoubleOption ROYAL_ASSAILANT_ARMOR_KNOCKBACK_RESISTANCE = ROYAL_GEAR.defineInRange("royalAssailantArmorKnockbackResistance", "assailantArmorKnockbackResistance", 0.15D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_ASSAILANT_HELMET_DOUBLE_DAMAGE_CHANCE = ROYAL_GEAR.defineInRange("royalAssailantHelmetDoubleDamageChance", "assailantHelmetDoubleDamageChance", 0.06D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_ASSAILANT_CHESTPLATE_DOUBLE_DAMAGE_CHANCE = ROYAL_GEAR.defineInRange("royalAssailantChestplateDoubleDamageChance", "assailantChestplateDoubleDamageChance", 0.08D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_ASSAILANT_LEGGINGS_DOUBLE_DAMAGE_CHANCE = ROYAL_GEAR.defineInRange("royalAssailantLeggingsDoubleDamageChance", "assailantLeggingsDoubleDamageChance", 0.07D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_ASSAILANT_BOOTS_DOUBLE_DAMAGE_CHANCE = ROYAL_GEAR.defineInRange("royalAssailantBootsDoubleDamageChance", "assailantBootsDoubleDamageChance", 0.05D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_ATTACK_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordAttackDamage", "guardianSwordAttackDamage", 111.0D, 0.0D, 4096.0D);
    public static final DoubleOption GIANT_FRYING_PAN_ATTACK_DAMAGE = ROYAL_GEAR.defineInRange("giantFryingPanAttackDamage", "giantFryingPanAttackDamage", 50.0D, 0.0D, 4096.0D).fabricSection(MOBS);
    public static final IntOption GIANT_FRYING_PAN_COOK_TIME_TICKS = ROYAL_GEAR.defineInRange("giantFryingPanCookTimeTicks", "giantFryingPanCookTimeTicks", 200, 1, 72000).fabricSection(MOBS);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_ATTACK_SPEED = ROYAL_GEAR.defineInRange("royalGuardianSwordAttackSpeed", "guardianSwordAttackSpeed", -2.5D, -10.0D, 10.0D);
    public static final IntOption ROYAL_GUARDIAN_SWORD_ELEMENTAL_COOLDOWN_TICKS = ROYAL_GEAR.defineInRange("royalGuardianSwordElementalCooldownTicks", "guardianSwordElementalCooldownTicks", 120, 0, 72000);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_FIRE_PRIMARY_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordFirePrimaryDamage", "guardianSwordFirePrimaryDamage", 22.0D, 0.0D, 4096.0D);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_FIRE_SPLASH_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordFireSplashDamage", "guardianSwordFireSplashDamage", 14.0D, 0.0D, 4096.0D);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_FROST_SPIKE_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordFrostSpikeDamage", "guardianSwordFrostSpikeDamage", 9.0D, 0.0D, 4096.0D);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_STORM_PRIMARY_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordStormPrimaryDamage", "guardianSwordStormPrimaryDamage", 16.0D, 0.0D, 4096.0D);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_STORM_JUMP_DAMAGE = ROYAL_GEAR.defineInRange("royalGuardianSwordStormJumpDamage", "guardianSwordStormJumpDamage", 14.0D, 0.0D, 4096.0D);
    public static final IntOption ROYAL_GUARDIAN_SWORD_STORM_MAX_JUMPS = ROYAL_GEAR.defineInRange("royalGuardianSwordStormMaxJumps", "guardianSwordStormMaxJumps", 4, 0, 64);
    public static final DoubleOption ROYAL_GUARDIAN_SWORD_STORM_JUMP_RANGE = ROYAL_GEAR.defineInRange("royalGuardianSwordStormJumpRange", "guardianSwordStormJumpRange", 9.0D, 0.0D, 128.0D);
    public static final DoubleOption ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_DAMAGE = ROYAL_GEAR.defineInRange("royalAssailantBattleAxeAttackDamage", "assailantBattleAxeAttackDamage", 151.0D, 0.0D, 4096.0D);
    public static final DoubleOption ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_SPEED = ROYAL_GEAR.defineInRange("royalAssailantBattleAxeAttackSpeed", "assailantBattleAxeAttackSpeed", -2.9D, -10.0D, 10.0D);
    public static final DoubleOption ROYAL_WEAPON_ATTACK_REACH_BONUS = ROYAL_GEAR.defineInRange("royalWeaponAttackReachBonus", "weaponAttackReachBonus", 3.2D, 0.0D, 32.0D);
    public static final DoubleOption ROYAL_WEAPON_ATTACK_KNOCKBACK_BONUS = ROYAL_GEAR.defineInRange("royalWeaponAttackKnockbackBonus", "weaponAttackKnockbackBonus", 1.0D, 0.0D, 32.0D);
    public static final IntOption ROYAL_WEAPON_DURABILITY = ROYAL_GEAR.defineInRange("royalWeaponDurability", "weaponDurability", 4608, 1, 100000);
    public static final IntOption ROYAL_WEAPON_ENCHANTABILITY = ROYAL_GEAR.defineInRange("royalWeaponEnchantability", "weaponEnchantability", 30, 0, 100);
    public static final IntOption ROYAL_GUARDIAN_SHIELD_DURABILITY = ROYAL_GEAR.defineInRange("royalGuardianShieldDurability", "guardianShieldDurability", 1008, 1, 100000);
    public static final DoubleOption ROYAL_GUARDIAN_MUSTER_RANGE = ROYAL_GEAR.defineInRange("royalGuardianMusterRange", "guardianMusterRange", 16.0D, 0.0D, 128.0D);
    public static final IntOption ROYAL_GUARDIAN_MUSTER_DURATION_TICKS = ROYAL_GEAR.defineInRange("royalGuardianMusterDurationTicks", "guardianMusterDurationTicks", 1200, 1, 72000);
    public static final IntOption ROYAL_GUARDIAN_MUSTER_COOLDOWN_TICKS = ROYAL_GEAR.defineInRange("royalGuardianMusterCooldownTicks", "guardianMusterCooldownTicks", 500, 0, 72000);
    public static final IntOption ROYAL_GUARDIAN_MUSTER_MOB_CAP = ROYAL_GEAR.defineInRange("royalGuardianMusterMobCap", "guardianMusterMobCap", 3, 0, 64);
    public static final DoubleOption ROYAL_GUARDIAN_MUSTER_DAMAGE_REDUCTION = ROYAL_GEAR.defineInRange("royalGuardianMusterDamageReduction", "guardianMusterDamageReduction", 0.40D, 0.0D, 1.0D);
    public static final DoubleOption ROYAL_GUARDIAN_MUSTER_ATTACK_BONUS = ROYAL_GEAR.defineInRange("royalGuardianMusterAttackBonus", "guardianMusterAttackBonus", 0.50D, 0.0D, 10.0D);
    public static final DoubleOption ROYAL_GUARDIAN_MUSTER_SPEED_BONUS = ROYAL_GEAR.defineInRange("royalGuardianMusterSpeedBonus", "guardianMusterSpeedBonus", 0.25D, 0.0D, 10.0D);
    public static final DoubleOption ROYAL_GUARDIAN_MUSTER_PASSIVE_DAMAGE_FLOOR = ROYAL_GEAR.defineInRange("royalGuardianMusterPassiveDamageFloor", "guardianMusterPassiveDamageFloor", 3.0D, 0.0D, 1024.0D);
    public static final DoubleOption ROYAL_GUARDIAN_BOUNDARY_RADIUS = ROYAL_GEAR.defineInRange("royalGuardianBoundaryRadius", "guardianBoundaryRadius", 9.0D, 0.5D, 128.0D);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_DURATION_TICKS = ROYAL_GEAR.defineInRange("royalGuardianBoundaryDurationTicks", "guardianBoundaryDurationTicks", 120, 1, 72000);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_COOLDOWN_TICKS = ROYAL_GEAR.defineInRange("royalGuardianBoundaryCooldownTicks", "guardianBoundaryCooldownTicks", 700, 0, 72000);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_STRENGTH_AMPLIFIER = ROYAL_GEAR.defineInRange("royalGuardianBoundaryStrengthAmplifier", "guardianBoundaryStrengthAmplifier", 1, 0, 255);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_ARREST_TICKS = ROYAL_GEAR.defineInRange("royalGuardianBoundaryArrestTicks", "guardianBoundaryArrestTicks", 20, 0, 1200);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_DROP_TICKS = ROYAL_GEAR.defineInRange("royalGuardianBoundaryDropTicks", "guardianBoundaryDropTicks", 8, 0, 1200);
    public static final IntOption ROYAL_GUARDIAN_BOUNDARY_PROJECTILE_CAP = ROYAL_GEAR.defineInRange("royalGuardianBoundaryProjectileCap", "guardianBoundaryProjectileCap", 64, 0, 4096);

    private static final Group BATTLE_AXE = tools("battleAxe");
    public static final DoubleOption BATTLE_AXE_ATTACK_DAMAGE = BATTLE_AXE.defineInRange("battleAxeAttackDamage", "attackDamage", 50.0D, 0.0D, 4096.0D,
            "Attack damage of the Battle Axe.").tomlDefault(46.0D);
    public static final DoubleOption BATTLE_AXE_ATTACK_SPEED = BATTLE_AXE.defineInRange("battleAxeAttackSpeed", "attackSpeed", -3.1D, -10.0D, 10.0D,
            "Attack speed of the Battle Axe.");

    private static final Group BIG_BERTHA = tools("bigBertha");
    public static final DoubleOption BIG_BERTHA_ATTACK_DAMAGE = BIG_BERTHA.defineInRange("bigBerthaAttackDamage", "attackDamage", 62.0D, 0.0D, 4096.0D,
            "Attack damage of Big Bertha.").tomlDefault(55.0D);
    public static final DoubleOption BIG_ANTONIA_ATTACK_DAMAGE = BIG_BERTHA.defineInRange("bigAntoniaAttackDamage", "antoniaAttackDamage", 136.0D, 0.0D, 4096.0D,
            "Attack damage of Big Antonia, the royal-tier Big Bertha made from Antzilla's pincer.").when(AntarchyConfigVersion.BOSS_REWORK);
    public static final DoubleOption BIG_BERTHA_REACH_BONUS = BIG_BERTHA.defineInRange("bigBerthaReachBonus", "reachBonus", 3.0D, 0.0D, 32.0D,
            "Extra attack range in blocks while held in main hand.");
    public static final DoubleOption BIG_BERTHA_ATTACK_SPEED = BIG_BERTHA.defineInRange("bigBerthaAttackSpeed", "attackSpeed", -3.0D, -10.0D, 10.0D,
            "Attack speed of Big Bertha.");
    public static final IntOption BIG_BERTHA_BASILISK_PARALYZE_DURATION_TICKS = BIG_BERTHA.defineInRange("bigBerthaBasiliskParalyzeDurationTicks", "basiliskParalyzeDurationTicks", 80, 0, 20000,
            "Paralyze duration used by Basilisk mode.");
    public static final IntOption BIG_BERTHA_KRAKEN_SLOW_TICKS = BIG_BERTHA.defineInRange("bigBerthaKrakenSlowTicks", "krakenSlowTicks", 80, 0, 20000,
            "Slow duration used by Kraken mode.");
    public static final DoubleOption BIG_BERTHA_BASILISK_COOLDOWN_SECONDS = BIG_BERTHA.defineInRange("bigBerthaBasiliskCooldownSeconds", "basiliskModeCooldownSeconds", 7.0D, 0.0D, 3600.0D,
            "Cooldown in seconds after using Basilisk mode's right-click paralyze.");
    public static final DoubleOption BIG_BERTHA_LUCID_INVERTED_DURATION_SECONDS = BIG_BERTHA.defineInRange("bigBerthaLucidInvertedDurationSeconds", "lucidModeInvertedDurationSeconds", 3.0D, 0.0D, 3600.0D,
            "How long Lucid mode's inversion lasts on a target, in seconds.");
    public static final DoubleOption BIG_BERTHA_LUCID_INVERTED_DAMAGE_BONUS_PERCENT = BIG_BERTHA.defineInRange("bigBerthaLucidInvertedDamageBonusPercent", "lucidModeInvertedDamageBonusPercent", 25.0D, 0.0D, 1000.0D,
            "Bonus damage percent from Lucid mode while the wielder is inverted.");
    public static final DoubleOption BIG_BERTHA_NONE_MODE_DAMAGE_BONUS_PERCENT = BIG_BERTHA.defineInRange("bigBerthaNoneModeDamageBonusPercent", "noneModeDamageBonusPercent", 15.0D, 0.0D, 1000.0D,
            "Bonus damage percent dealt while no boss mode is selected (the default mode).");
    public static final DoubleOption BIG_BERTHA_NIGHTMARE_DAMAGE_BONUS_PERCENT = BIG_BERTHA.defineInRange("bigBerthaNightmareDamageBonusPercent", "nightmareModeDamageBonusPercent", 30.0D, 0.0D, 1000.0D,
            "Bonus damage percent from Nightmare mode hits.");

    private static final Group ATTITUDE_ADJUSTER = tools("attitudeAdjuster");
    public static final DoubleOption ATTITUDE_ADJUSTER_BASE_DAMAGE = ATTITUDE_ADJUSTER.defineInRange("attitudeAdjusterBaseDamage", "baseDamage", 61.0D, 0.0D, 4096.0D,
            "Base attack damage of the Attitude Adjuster.");
    public static final BooleanOption ATTITUDE_ADJUSTER_BREAKS_BLOCKS = ATTITUDE_ADJUSTER.define("attitudeAdjusterBreaksBlocks", "breaksBlocks", true,
            "If true, player ground slams can break a small patch of blocks on impact.");

    private static final Group KRAKENS_GRASP = tools("krakensGrasp").fabricSection(MOBS);
    public static final DoubleOption KRAKENS_GRASP_ATTACK_DAMAGE = KRAKENS_GRASP.defineInRange("krakensGraspAttackDamage", "attackDamage", 40.0D, 0.0D, 4096.0D,
            "Melee attack damage of Kraken's Grasp.");
    public static final DoubleOption KRAKENS_GRASP_ATTACK_SPEED = KRAKENS_GRASP.defineInRange("krakensGraspAttackSpeed", "attackSpeed", -2.9D, -10.0D, 10.0D,
            "Attack speed of Kraken's Grasp.");
    public static final DoubleOption KRAKENS_GRASP_THROWN_DAMAGE = KRAKENS_GRASP.defineInRange("krakensGraspThrownDamage", "thrownDamage", 45.0D, 0.0D, 4096.0D,
            "Damage dealt when the thrown trident hits an entity.");
    public static final DoubleOption KRAKENS_GRASP_LIGHTNING_DAMAGE = KRAKENS_GRASP.defineInRange("krakensGraspLightningDamage", "lightningDamage", 6.0D, 0.0D, 4096.0D,
            "Bonus damage from the lightning strike on every hit.");
    public static final BooleanOption KRAKENS_GRASP_INNATE_LOYALTY = KRAKENS_GRASP.define("krakensGraspInnateLoyalty", "innateLoyalty", true,
            "Whether Kraken's Grasp automatically returns to its thrower like an enchanted Loyalty trident.");
    public static final IntOption KRAKENS_GRASP_INNATE_LOYALTY_LEVEL = KRAKENS_GRASP.defineInRange("krakensGraspInnateLoyaltyLevel", "innateLoyaltyLevel", 3, 1, 3,
            "Effective Loyalty level used for the innate return, from 1 to 3.");
    public static final IntOption KRAKENS_GRASP_TENTACLE_DURATION_TICKS = KRAKENS_GRASP.defineInRange("krakensGraspTentacleDurationTicks", "tentacleDurationTicks", 100, 1, 72000,
            "How long a summoned tentacle lasts, in ticks.");
    public static final DoubleOption KRAKENS_GRASP_TENTACLE_RADIUS = KRAKENS_GRASP.defineInRange("krakensGraspTentacleRadius", "tentacleRadius", 3.0D, 0.0D, 32.0D,
            "Radius in blocks around a tentacle that it can grab and slow.");
    public static final IntOption KRAKENS_GRASP_TENTACLE_SLOWNESS_AMPLIFIER = KRAKENS_GRASP.defineInRange("krakensGraspTentacleSlownessAmplifier", "tentacleSlownessAmplifier", 8, 0, 255,
            "Slowness amplifier applied to entities held by a tentacle (0 = Slowness I).");
    public static final IntOption KRAKENS_GRASP_TENTACLE_SLOWNESS_REFRESH_TICKS = KRAKENS_GRASP.defineInRange("krakensGraspTentacleSlownessRefreshTicks", "tentacleSlownessRefreshTicks", 5, 1, 2000,
            "How often, in ticks, a tentacle refreshes its slowness effect on nearby entities. Kept low so the effect fades quickly once an entity leaves.");

    private static final Group SCORPION_WHIP = tools("scorpionWhip");
    public static final DoubleOption SCORPION_WHIP_BASE_DAMAGE = SCORPION_WHIP.defineInRange("scorpionWhipBaseDamage", "baseDamage", 10.0D, 0.0D, 4096.0D,
            "Base lash damage of the Scorpion Stinger Whip.");
    public static final DoubleOption SCORPION_WHIP_REACH_BONUS = SCORPION_WHIP.defineInRange("scorpionWhipReachBonus", "reachBonus", 5.0D, 0.0D, 32.0D,
            "Extra entity interaction range in blocks while held in main hand.");
    public static final IntOption SCORPION_WHIP_POISON_DURATION_TICKS = SCORPION_WHIP.defineInRange("scorpionWhipPoisonDurationTicks", "poisonDurationTicks", 100, 0, 20000,
            "Poison duration applied on lash.");
    public static final DoubleOption SCORPION_WHIP_TETHER_MAX_RANGE = SCORPION_WHIP.defineInRange("scorpionWhipTetherMaxRange", "tetherMaxRange", 10.0D, 0.0D, 128.0D,
            "Maximum tether distance before it breaks.");
    public static final DoubleOption SCORPION_WHIP_SNAP_BONUS_DAMAGE = SCORPION_WHIP.defineInRange("scorpionWhipSnapBonusDamage", "snapBonusDamage", 6.0D, 0.0D, 4096.0D,
            "Bonus damage dealt when snapping the tether free.");
    public static final DoubleOption SCORPION_WHIP_PULL_STRENGTH = SCORPION_WHIP.defineInRange("scorpionWhipPullStrength", "pullStrength", 0.75D, 0.0D, 8.0D,
            "Pull strength applied to normal tethered targets.");
    public static final DoubleOption SCORPION_WHIP_HEAVY_PULL_MULTIPLIER = SCORPION_WHIP.defineInRange("scorpionWhipHeavyPullMultiplier", "heavyPullMultiplier", 0.25D, 0.0D, 8.0D,
            "Reduced pull strength applied to heavy targets.");
    public static final DoubleOption SCORPION_WHIP_SELF_PULL_MULTIPLIER = SCORPION_WHIP.defineInRange("scorpionWhipSelfPullMultiplier", "selfPullMultiplier", 0.45D, 0.0D, 8.0D,
            "Self-pull strength toward heavy tethered targets.");

    private static final Group BLOOD_CRYSTAL_KATANA = tools("bloodCrystalKatana");
    public static final IntOption BLOOD_CRYSTAL_KATANA_ATTACK_DAMAGE = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaAttackDamage", "attackDamage", 7, 0, 1024,
            "Attack damage of the Blood Crystal Katana.");
    public static final DoubleOption BLOOD_CRYSTAL_KATANA_LAUNCH_STRENGTH = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaLaunchStrength", "launchStrength", 1.1D, 0.0D, 8.0D,
            "Forward launch strength applied to the wielder when the katana hits.");
    public static final IntOption BLOOD_CRYSTAL_KATANA_TRAIL_DURATION_TICKS = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaTrailDurationTicks", "trailDurationTicks", 12, 0, 200,
            "How long the crimson trail lingers after a katana hit, in ticks.");
    public static final DoubleOption BLOOD_CRYSTAL_KATANA_REACH_BONUS = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaReachBonus", "reachBonus", 4.0D, 0.0D, 32.0D,
            "Extra entity interaction range in blocks while held in main hand. Lets a swing reach (and dash toward) a target you are looking at from farther away.");
    public static final IntOption BLOOD_CRYSTAL_KATANA_INVULN_TICKS = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaInvulnTicks", "invulnTicks", 8, 0, 200,
            "Full-immunity window granted after a full-strength swing dash, in ticks (0 disables).");
    public static final IntOption BLOOD_CRYSTAL_KATANA_DASH_COOLDOWN_TICKS = BLOOD_CRYSTAL_KATANA.defineInRange("bloodCrystalKatanaDashCooldownTicks", "dashCooldownTicks", 4, 0, 200,
            "Minimum ticks between katana dashes.");

    private static final Group NIGHTMARE_ARMOR = tools("nightmareArmor");
    public static final IntOption NIGHTMARE_HELMET_ARMOR_VALUE = NIGHTMARE_ARMOR.defineInRange("nightmareHelmetArmorValue", "helmetArmor", 4, 0, 100,
            "Armor points of the Nightmare Helmet. (Netherite default: 3)").tomlDefault(3);
    public static final IntOption NIGHTMARE_CHESTPLATE_ARMOR_VALUE = NIGHTMARE_ARMOR.defineInRange("nightmareChestplateArmorValue", "chestplateArmor", 9, 0, 100,
            "Armor points of the Nightmare Chestplate. (Netherite default: 8)").tomlDefault(8);
    public static final IntOption NIGHTMARE_LEGGINGS_ARMOR_VALUE = NIGHTMARE_ARMOR.defineInRange("nightmareLeggingsArmorValue", "leggingsArmor", 7, 0, 100,
            "Armor points of the Nightmare Leggings. (Netherite default: 6)").tomlDefault(6);
    public static final IntOption NIGHTMARE_BOOTS_ARMOR_VALUE = NIGHTMARE_ARMOR.defineInRange("nightmareBootsArmorValue", "bootsArmor", 4, 0, 100,
            "Armor points of the Nightmare Boots. (Netherite default: 3)").tomlDefault(3);
    public static final DoubleOption NIGHTMARE_HELMET_ARMOR_TOUGHNESS = NIGHTMARE_ARMOR.defineInRange("nightmareHelmetArmorToughness", "helmetToughness", 4.0D, 0.0D, 100.0D,
            "Armor toughness of the Nightmare Helmet.").tomlDefault(3.0D);
    public static final DoubleOption NIGHTMARE_CHESTPLATE_ARMOR_TOUGHNESS = NIGHTMARE_ARMOR.defineInRange("nightmareChestplateArmorToughness", "chestplateToughness", 4.0D, 0.0D, 100.0D,
            "Armor toughness of the Nightmare Chestplate.").tomlDefault(3.0D);
    public static final DoubleOption NIGHTMARE_LEGGINGS_ARMOR_TOUGHNESS = NIGHTMARE_ARMOR.defineInRange("nightmareLeggingsArmorToughness", "leggingsToughness", 4.0D, 0.0D, 100.0D,
            "Armor toughness of the Nightmare Leggings.").tomlDefault(3.0D);
    public static final DoubleOption NIGHTMARE_BOOTS_ARMOR_TOUGHNESS = NIGHTMARE_ARMOR.defineInRange("nightmareBootsArmorToughness", "bootsToughness", 4.0D, 0.0D, 100.0D,
            "Armor toughness of the Nightmare Boots.").tomlDefault(3.0D);
    public static final DoubleOption NIGHTMARE_ARMOR_KNOCKBACK_RESISTANCE = NIGHTMARE_ARMOR.defineInRange("nightmareArmorKnockbackResistance", "knockbackResistance", 0.1D, 0.0D, 1.0D,
            "Knockback resistance granted by each Nightmare Armor piece.").fabricSection(MOBS);
    public static final DoubleOption NIGHTMARE_HELMET_DOUBLE_DAMAGE_CHANCE = NIGHTMARE_ARMOR.defineInRange("nightmareHelmetDoubleDamageChance", "helmetDoubleDamageChance", 0.05D, 0.0D, 1.0D,
            "Chance for the Nightmare Helmet to double an incoming hit's damage.").tomlDefault(0.04D);
    public static final DoubleOption NIGHTMARE_CHESTPLATE_DOUBLE_DAMAGE_CHANCE = NIGHTMARE_ARMOR.defineInRange("nightmareChestplateDoubleDamageChance", "chestplateDoubleDamageChance", 0.07D, 0.0D, 1.0D,
            "Chance for the Nightmare Chestplate to double an incoming hit's damage.").tomlDefault(0.06D);
    public static final DoubleOption NIGHTMARE_LEGGINGS_DOUBLE_DAMAGE_CHANCE = NIGHTMARE_ARMOR.defineInRange("nightmareLeggingsDoubleDamageChance", "leggingsDoubleDamageChance", 0.07D, 0.0D, 1.0D,
            "Chance for the Nightmare Leggings to double an incoming hit's damage.").tomlDefault(0.05D);
    public static final DoubleOption NIGHTMARE_BOOTS_DOUBLE_DAMAGE_CHANCE = NIGHTMARE_ARMOR.defineInRange("nightmareBootsDoubleDamageChance", "bootsDoubleDamageChance", 0.05D, 0.0D, 1.0D,
            "Chance for the Nightmare Boots to double an incoming hit's damage.").tomlDefault(0.03D);
    public static final DoubleOption PRIMORDIAL_ARMOR_KNOCKBACK_PER_PIECE = NIGHTMARE_ARMOR.defineInRange("primordialArmorKnockbackPerPiece", "primordialArmorKnockbackPerPiece", 0.5D, 0.0D, 16.0D,
            "Attack knockback added by each Primordial Armor piece.");

    private static final Group NIGHTMARE_SWORD = tools("nightmareSword");
    public static final DoubleOption NIGHTMARE_SWORD_BASE_DAMAGE = NIGHTMARE_SWORD.defineInRange("nightmareSwordBaseDamage", "baseDamage", 18.0D, 0.0D, 1024.0D,
            "Base attack damage. Also the minimum damage at full health.",
            "Formula: damage = baseDamage * (1 + missingHealthFraction * scalingFactor)").tomlDefault(15.0D);
    public static final DoubleOption NIGHTMARE_SWORD_ATTACK_SPEED = NIGHTMARE_SWORD.defineInRange("nightmareSwordAttackSpeed", "attackSpeed", -2.4D, -10.0D, 10.0D,
            "Attack speed of the Nightmare Sword.");
    public static final DoubleOption NIGHTMARE_SWORD_SCALING_FACTOR = NIGHTMARE_SWORD.defineInRange("nightmareSwordScalingFactor", "scalingFactor", 1.5D, 0.0D, 100.0D,
            "How much damage scales with missing health.",
            "At 1.0 and 0 HP remaining: damage doubles. At full health: always baseDamage.");

    private static final Group FALLEN_KING_CROWN = tools("fallenKingCrown");
    public static final IntOption FALLEN_KING_CROWN_ARMOR_VALUE = FALLEN_KING_CROWN.defineInRange("fallenKingCrownArmorValue", "armorValue", 2, 0, 100,
            "Armor value of the Fallen King's Crown. Default: 2 (gold helmet).");
    public static final DoubleOption FALLEN_KING_CROWN_ARMOR_TOUGHNESS = FALLEN_KING_CROWN.defineInRange("fallenKingCrownArmorToughness", "armorToughness", 0.0D, 0.0D, 100.0D,
            "Armor toughness of the Fallen King's Crown. Default: 0.0 (gold helmet).");

    private static final Group BLOOD_CRYSTAL_ARMOR = tools("bloodCrystalArmor");
    public static final IntOption BLOOD_CRYSTAL_ARMOR_SHIELD_RECHARGE_TICKS = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalArmorShieldRechargeTicks", "armorShieldRechargeTicks", 600, 1, 72000,
            "Ticks (20/s) for each armor Bloodglass Shield to recharge after shattering. Default: 600 (30s).");
    public static final IntOption BLOOD_CRYSTAL_APPLE_SHIELD_COUNT = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalAppleShieldCount", "appleShieldCount", 2, 1, 8,
            "Number of Bloodglass Shields granted by a Blood Crystal Apple (Bloodglass Ward level). Default: 2.");
    public static final IntOption BLOOD_CRYSTAL_APPLE_DURATION_TICKS = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalAppleDurationTicks", "appleDurationTicks", 2400, 1, 144000,
            "Duration in ticks of the Bloodglass Ward effect from a Blood Crystal Apple. Default: 2400 (120s).");
    public static final IntOption BLOOD_CRYSTAL_APPLE_SHIELD_RECHARGE_TICKS = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalAppleShieldRechargeTicks", "appleShieldRechargeTicks", 600, 1, 72000,
            "Ticks for each apple Bloodglass Shield to recharge while Bloodglass Ward is active. Default: 600 (30s).");
    public static final IntOption BLOOD_CRYSTAL_HARD_MAX_SHIELDS = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalHardMaxShields", "hardMaxShields", 10, 1, 20,
            "Hard cap on total Bloodglass Shields from all sources combined. Default: 8.").tomlDefault(8);
    public static final IntOption BLOOD_CRYSTAL_HELMET_DEFENSE = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalHelmetDefense", "helmetDefense", 3, 0, 30,
            "Armor defense value for Blood Crystal Helmet. Default: 2 (iron).").tomlDefault(2);
    public static final IntOption BLOOD_CRYSTAL_CHESTPLATE_DEFENSE = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalChestplateDefense", "chestplateDefense", 7, 0, 30,
            "Armor defense value for Blood Crystal Chestplate. Default: 6 (iron).").tomlDefault(6);
    public static final IntOption BLOOD_CRYSTAL_LEGGINGS_DEFENSE = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalLeggingsDefense", "leggingsDefense", 6, 0, 30,
            "Armor defense value for Blood Crystal Leggings. Default: 5 (iron).").tomlDefault(5);
    public static final IntOption BLOOD_CRYSTAL_BOOTS_DEFENSE = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalBootsDefense", "bootsDefense", 3, 0, 30,
            "Armor defense value for Blood Crystal Boots. Default: 2 (iron).").tomlDefault(2);
    public static final DoubleOption BLOOD_CRYSTAL_ARMOR_TOUGHNESS = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalArmorToughness", "armorToughness", 2.0D, 0.0D, 20.0D,
            "Armor toughness for all Blood Crystal armor pieces. Default: 0.0 (iron).").tomlDefault(0.0D);
    public static final IntOption BLOOD_CRYSTAL_HELMET_DURABILITY = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalHelmetDurability", "helmetDurability", 92, 1, 2000,
            "Max durability of Blood Crystal Helmet. Default: 92.");
    public static final IntOption BLOOD_CRYSTAL_CHESTPLATE_DURABILITY = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalChestplateDurability", "chestplateDurability", 134, 1, 2000,
            "Max durability of Blood Crystal Chestplate. Default: 134.");
    public static final IntOption BLOOD_CRYSTAL_LEGGINGS_DURABILITY = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalLeggingsDurability", "leggingsDurability", 126, 1, 2000,
            "Max durability of Blood Crystal Leggings. Default: 126.");
    public static final IntOption BLOOD_CRYSTAL_BOOTS_DURABILITY = BLOOD_CRYSTAL_ARMOR.defineInRange("bloodCrystalBootsDurability", "bootsDurability", 109, 1, 2000,
            "Max durability of Blood Crystal Boots. Default: 109.");

    private static final Group SQUIDZOOKA = tools("squidzooka");
    public static final DoubleOption SQUIDZOOKA_COOLDOWN_SECONDS = SQUIDZOOKA.defineInRange("squidzookaCooldownSeconds", "cooldownSeconds", 1.0D, 0.0D, 3600.0D,
            "Cooldown in seconds after firing. Set to 0 to disable.");
    public static final DoubleOption SQUIDZOOKA_LAUNCH_VELOCITY = SQUIDZOOKA.defineInRange("squidzookaLaunchVelocity", "launchVelocity", 2.1D, 0.1D, 20.0D,
            "Initial launch velocity applied to the Missile Squid.");

    private static final Group RPO_LAUNCHER = tools("rpoLauncher").fabricSection(MOBS);
    public static final DoubleOption RPO_LAUNCHER_COOLDOWN_SECONDS = RPO_LAUNCHER.defineInRange("rpoLauncherCooldownSeconds", "cooldownSeconds", 1.0D, 0.0D, 3600.0D,
            "Cooldown in seconds after firing. Set to 0 to disable.");
    public static final DoubleOption RPO_LAUNCHER_LAUNCH_VELOCITY = RPO_LAUNCHER.defineInRange("rpoLauncherLaunchVelocity", "launchVelocity", 1.8D, 0.1D, 20.0D,
            "Initial launch velocity applied to the Octopus Bomb.").tomlDefault(2.1D);
    public static final DoubleOption RPO_LAUNCHER_EXPLOSION_DAMAGE = RPO_LAUNCHER.defineInRange("rpoLauncherExplosionDamage", "explosionDamage", 34.0D, 0.0D, 4096.0D,
            "Max damage dealt at the center of the ink explosion.").tomlDefault(14.0D);
    public static final DoubleOption RPO_LAUNCHER_EXPLOSION_RADIUS = RPO_LAUNCHER.defineInRange("rpoLauncherExplosionRadius", "explosionRadius", 14.0D, 0.5D, 32.0D,
            "Radius in blocks of the ink explosion.").tomlDefault(4.0D);

    private static final Group ANVIL_CANNON = tools("anvilCannon").fabricSection(MOBS);
    public static final DoubleOption ANVIL_CANNON_COOLDOWN_SECONDS = ANVIL_CANNON.defineInRange("anvilCannonCooldownSeconds", "cooldownSeconds", 2.5D, 0.0D, 3600.0D,
            "Cooldown in seconds after firing. Set to 0 to disable.");
    public static final DoubleOption ANVIL_CANNON_LAUNCH_VELOCITY = ANVIL_CANNON.defineInRange("anvilCannonLaunchVelocity", "launchVelocity", 2.2D, 0.1D, 20.0D,
            "Initial launch velocity applied to the fired anvil.");
    public static final DoubleOption ANVIL_CANNON_IMPACT_DAMAGE = ANVIL_CANNON.defineInRange("anvilCannonImpactDamage", "impactDamage", 30.0D, 0.0D, 4096.0D,
            "Damage dealt by a fired anvil hitting an entity at launch speed.");
    public static final DoubleOption ANVIL_CANNON_IMPACT_KNOCKBACK = ANVIL_CANNON.defineInRange("anvilCannonImpactKnockback", "impactKnockback", 1.5D, 0.0D, 20.0D,
            "Knockback strength applied to an entity hit by a fired anvil.");
    public static final DoubleOption ANVIL_CANNON_RECOIL_STRENGTH = ANVIL_CANNON.defineInRange("anvilCannonRecoilStrength", "recoilStrength", 0.8D, 0.0D, 10.0D,
            "How hard the shooter is pushed backwards when firing.");
    public static final BooleanOption ANVIL_CANNON_DEGRADE_ON_IMPACT = ANVIL_CANNON.define("anvilCannonDegradeOnImpact", "degradeOnImpact", true,
            "Whether a fired anvil lands one damage stage worse (anvil, chipped, damaged, destroyed).");

    private static final Group SIZE_RAYS = tools("sizeRays");
    public static final BooleanOption SIZE_CHANGING_RAYS_ENABLED = SIZE_RAYS.define("sizeChangingRaysEnabled", "enabled", true,
            "If false, shrink and grow rays cannot be fired by players or dispensers.",
            "Immune entities tag: data/antarchy/tags/entity_types/size_changing_immune.json");
    public static final DoubleOption SIZE_RAY_COOLDOWN_SECONDS = SIZE_RAYS.defineInRange("sizeRayCooldownSeconds", "cooldownSeconds", 1.0D, 0.0D, 3600.0D,
            "Cooldown in seconds after firing. Set to 0 to disable.");
    public static final DoubleOption SIZE_RAY_MIN_SCALE = SIZE_RAYS.defineInRange("sizeRayMinScale", "minScale", 0.1D, 0.01D, 64.0D,
            "Minimum entity scale the shrink ray can reach. 1.0 is normal size.");
    public static final DoubleOption SIZE_RAY_MAX_SCALE = SIZE_RAYS.defineInRange("sizeRayMaxScale", "maxScale", 10.0D, 0.01D, 64.0D,
            "Maximum entity scale the growth ray can reach. 1.0 is normal size.").tomlDefault(5.0D);
    public static final DoubleOption SIZE_RAY_DELTA_PER_HIT = SIZE_RAYS.defineInRange("sizeRayDeltaPerHit", "deltaPerHit", 0.25D, 0.001D, 64.0D,
            "Scale delta per projectile hit. 0.25 changes scale by 25% of normal per hit.");
    public static final DoubleOption SHRINKING_POTION_DELTA = SIZE_RAYS.defineInRange("shrinkingPotionDelta", "shrinkingPotionDelta", 0.3D, 0.001D, 64.0D,
            "Scale delta per level of Shrinking Potion. Level II applies double this value.");
    public static final DoubleOption GROWTH_POTION_DELTA = SIZE_RAYS.defineInRange("growthPotionDelta", "growthPotionDelta", 0.5D, 0.001D, 64.0D,
            "Scale delta per level of Growth Potion. Level II applies double this value.");

    private static final Group GRAVITY_GUN = tools("gravityGun");
    public static final BooleanOption GRAVITY_GUN_ENABLED = GRAVITY_GUN.define("gravityGunEnabled", "enabled", true, "Master toggle for the Gravity Gun.");
    public static final BooleanOption GRAVITY_GUN_BLOCKS_ENABLED = GRAVITY_GUN.define("gravityGunBlocksEnabled", "blocksEnabled", true,
            "If false, the Gravity Gun cannot grab blocks.");
    public static final BooleanOption GRAVITY_GUN_ENTITIES_ENABLED = GRAVITY_GUN.define("gravityGunEntitiesEnabled", "entitiesEnabled", true,
            "If false, the Gravity Gun cannot grab entities.");
    public static final DoubleOption GRAVITY_GUN_RANGE = GRAVITY_GUN.defineInRange("gravityGunRange", "range", 16.0D, 1.0D, 64.0D,
            "Search range for a target in blocks.");
    public static final DoubleOption GRAVITY_GUN_THROW_STRENGTH = GRAVITY_GUN.defineInRange("gravityGunThrowStrength", "throwStrength", 1.8D, 0.1D, 10.0D,
            "Velocity multiplier when throwing a held target.");
    public static final DoubleOption GRAVITY_GUN_BLAST_STRENGTH = GRAVITY_GUN.defineInRange("gravityGunBlastStrength", "blastStrength", 1.4D, 0.1D, 10.0D,
            "Velocity multiplier for the push blast.");
    public static final DoubleOption GRAVITY_GUN_COOLDOWN_SECONDS = GRAVITY_GUN.defineInRange("gravityGunCooldownSeconds", "cooldownSeconds", 0.35D, 0.0D, 10.0D,
            "Cooldown in seconds after any Gravity Gun action.");
    public static final DoubleOption GRAVITY_GUN_MAX_HOLD_DISTANCE = GRAVITY_GUN.defineInRange("gravityGunMaxHoldDistance", "maxHoldDistance", 10.0D, 1.5D, 64.0D,
            "Maximum distance a held target can be pushed from the player, in blocks.");

    private static final Group EYE_OF_THE_STORM = tools("eyeOfTheStorm").fabricSection(MOBS);
    public static final BooleanOption EYE_OF_THE_STORM_ENABLED = EYE_OF_THE_STORM.define("eyeOfTheStormEnabled", "enabled", true);
    public static final IntOption EYE_OF_THE_STORM_UPDRAFT_COOLDOWN_TICKS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormUpdraftCooldownTicks", "updraftCooldownTicks", 40, 0, 20000);
    public static final DoubleOption EYE_OF_THE_STORM_UPDRAFT_LAUNCH_STRENGTH = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormUpdraftLaunchStrength", "updraftLaunchStrength", 1.15D, 0.0D, 16.0D);
    public static final DoubleOption EYE_OF_THE_STORM_UPDRAFT_HEIGHT = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormUpdraftHeight", "updraftHeight", 4.0D, 0.0D, 128.0D);
    public static final DoubleOption EYE_OF_THE_STORM_UPDRAFT_RADIUS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormUpdraftRadius", "updraftRadius", 1.3D, 0.0D, 64.0D);
    public static final IntOption EYE_OF_THE_STORM_UPDRAFT_DURATION_TICKS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormUpdraftDurationTicks", "updraftDurationTicks", 32, 0, 20000);
    public static final IntOption EYE_OF_THE_STORM_SURGE_COOLDOWN_TICKS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgeCooldownTicks", "surgeCooldownTicks", 70, 0, 20000);
    public static final IntOption EYE_OF_THE_STORM_SURGE_DURATION_TICKS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgeDurationTicks", "surgeDurationTicks", 300, 0, 20000);
    public static final DoubleOption EYE_OF_THE_STORM_SURGE_RADIUS = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgeRadius", "surgeRadius", 4.0D, 0.0D, 128.0D);
    public static final DoubleOption EYE_OF_THE_STORM_SURGE_HEIGHT = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgeHeight", "surgeHeight", 6.0D, 0.0D, 128.0D);
    public static final DoubleOption EYE_OF_THE_STORM_SURGE_PULL_STRENGTH = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgePullStrength", "surgePullStrength", 0.85D, 0.0D, 16.0D);
    public static final DoubleOption EYE_OF_THE_STORM_SURGE_RETURN_STRENGTH = EYE_OF_THE_STORM.defineInRange("eyeOfTheStormSurgeReturnStrength", "surgeReturnStrength", 1.4D, 0.0D, 16.0D);
    public static final FloatOption EYE_OF_THE_STORM_SURGE_DAMAGE = EYE_OF_THE_STORM.defineFloat("eyeOfTheStormSurgeDamage", "surgeDamage", 5.0D, 0.0D, 1024.0D);

    private static final Group CRITTER_CAGE = tools("critterCage");
    public static final DoubleOption CRITTER_CAGE_MAX_CAPTURABLE_WIDTH = CRITTER_CAGE.defineInRange("critterCageMaxCapturableWidth", "maxCapturableWidth", 1.65D, 0.1D, 64.0D,
            "Maximum capturable entity width/depth based on the live hitbox, in blocks.");
    public static final DoubleOption CRITTER_CAGE_MAX_CAPTURABLE_HEIGHT = CRITTER_CAGE.defineInRange("critterCageMaxCapturableHeight", "maxCapturableHeight", 1.65D, 0.1D, 64.0D,
            "Maximum capturable entity height based on the live hitbox, in blocks.");

    private static final Group DUCT_TAPE = tools("ductTape");
    public static final DoubleOption DUCT_TAPE_REPAIR_PERCENT_PER_USE = DUCT_TAPE.defineInRange("ductTapeRepairPercentPerUse", "repairPercentPerUse", 0.25D, 0.0D, 1.0D,
            "Fraction of max durability repaired per use. 0.25 = 25% per application.");

    private static final Group POTENT_NYXITE = tools("potentNyxite");
    public static final DoubleOption POTENT_NYXITE_INVERTED_DURATION_SECONDS = POTENT_NYXITE.defineInRange("potentNyxiteInvertedDurationSeconds", "invertedDurationSeconds", 60.0D, 0.0D, 3600.0D,
            "How long the Inverted effect from Potent Nyxite eruptions lasts, in seconds.");

    private static final Group CORNEA_EAR = tools("corneaEar");
    public static final IntOption CORNEA_EAR_NIGHT_VISION_SECONDS = CORNEA_EAR.defineInRange("corneaEarNightVisionSeconds", "nightVisionSeconds", 15, 0, 600,
            "How long Cornea Ear grants Night Vision after being eaten, in seconds.");

    private static final Group AMERICAN = tools("american");
    public static final BooleanOption AMERICANIZING_ENABLED = AMERICAN.define("americanizingEnabled", "enabled", true,
            "If false, foods cannot be Americanized with High Fructose Corn Syrup.");
    public static final IntOption AMERICAN_BONUS_NUTRITION = AMERICAN.defineInRange("americanBonusNutrition", "bonusNutrition", 2, 0, 100,
            "Extra hunger points restored when eating an Americanized food.");
    public static final DoubleOption AMERICAN_BONUS_SATURATION = AMERICAN.defineInRange("americanBonusSaturation", "bonusSaturation", 1.0D, 0.0D, 100.0D,
            "Extra saturation restored when eating an Americanized food.");
    public static final IntOption AMERICAN_REGENERATION_DURATION_TICKS = AMERICAN.defineInRange("americanRegenerationDurationTicks", "regenerationDurationTicks", 60, 0, 72000,
            "Duration of the Regeneration effect granted when eating an Americanized food, in ticks.");
    public static final IntOption AMERICAN_REGENERATION_AMPLIFIER = AMERICAN.defineInRange("americanRegenerationAmplifier", "regenerationAmplifier", 0, 0, 10,
            "Amplifier of the Regeneration effect granted when eating an Americanized food (0 = I).");

    private static final Group MOGGLES = tools("moggles");
    public static final DoubleOption MOGGLES_VISION_RADIUS = MOGGLES.defineInRange("mogglesVisionRadius", "visionRadius", 20.0D, 1.0D, 128.0D,
            "Search radius (in blocks) used by Moggles cave detection.");
    public static final DoubleOption TEMPORAL_TUNER_MIN_RATE = fabricOnly(TOOLS, "temporalTunerMinRate", 0.1D);
    public static final DoubleOption TEMPORAL_TUNER_MAX_RATE = fabricOnly(TOOLS, "temporalTunerMaxRate", 3.0D);

    private static final Group ELYTHIA = misc("elythia");
    public static final BooleanOption ELYTHIA_FIREFLY_PARTICLES_ENABLED = ELYTHIA.define("elythiaFireflyParticlesEnabled", "fireflyParticlesEnabled", true,
            "Whether firefly ambient particles appear at night in the Elythia dimension.");
    public static final BooleanOption ELYTHIA_FOG_ENABLED = ELYTHIA.define("elythiaFogEnabled", "fogEnabled", true,
            "Whether Elythia uses its denser atmospheric fog. Client-side visual only.");
    public static final BooleanOption ELYTHIA_GRASS_WIND_ENABLED = ELYTHIA.define("elythiaGrassWindEnabled", "grassWindEnabled", true);
    public static final IntOption PRIMORDIAL_GRASS_DRAW_DISTANCE = ELYTHIA.defineInRange("primordialGrassDrawDistance", "grassDrawDistance", 40, 16, 128).clamped();
    public static final BooleanOption PRIMORDIAL_GRASS_DYNAMIC = ELYTHIA.define("primordialGrassDynamic", "grassDynamic", true,
            "Animated grass drawn by its own renderer. Off draws it as an ordinary static block. Also in Video Settings.");
    public static final IntOption PRIMORDIAL_GRASS_QUALITY = ELYTHIA.defineInRange("primordialGrassQuality", "grassQuality", 1, 0, 2,
            "Animated grass detail: 0 low, 1 medium, 2 high. Also in Video Settings.").clamped();
    public static final BooleanOption ELYTHIA_WIND_SOUNDS_ENABLED = ELYTHIA.define("elythiaWindSoundsEnabled", "windSoundsEnabled", true);
    public static final BooleanOption ELYTHIA_WIND_LINES_ENABLED = ELYTHIA.define("elythiaWindLinesEnabled", "windLinesEnabled", true);
    public static final BooleanOption ELYTHIA_GROUND_MIST_ENABLED = ELYTHIA.define("elythiaGroundMistEnabled", "groundMistEnabled", true,
            "Whether low ground mist drifts over Elythia meadows in the mornings. Client-side visual only.");
    public static final BooleanOption ELYTHIA_SOFT_CLOUDS_ENABLED = ELYTHIA.define("elythiaSoftCloudsEnabled", "softCloudsEnabled", true,
            "Whether the low, mid and towering Elythia clouds use soft translucent clouds instead of solid blocky ones. Client-side visual only.");
    public static final BooleanOption ELYTHIA_DREAM_SHADOWS_ENABLED = ELYTHIA.define("elythiaDreamShadowsEnabled", "dreamShadowsEnabled", true,
            "Whether shadows, caves, and nights in Elythia are tinted lavender instead of fading to black. Client-side visual only.").fabricSection(MOBS);
    public static final DoubleOption ELYTHIA_DREAM_SHADOWS_STRENGTH = ELYTHIA.defineInRange("elythiaDreamShadowsStrength", "dreamShadowsStrength", 1.0D, 0.0D, 1.0D,
            "Strength of the Elythia lavender shadow tint, from 0.0 to 1.0.").fabricSection(MOBS);
    public static final BooleanOption ELYTHIA_ALREADY_DREAMING = ELYTHIA.define("elythiaAlreadyDreaming", "alreadyDreaming", true,
            "Whether beds in Elythia set your spawn and let you lie down during the day. Lying down by day never skips time; sleeping at night does.").fabricSection(MOBS);
    public static final BooleanOption ELYTHIA_CLEAR_WATER = ELYTHIA.define("elythiaClearWater", "clearWater", true,
            "Whether water in Elythia is clearer and tinted turquoise. Client-side visual only.").fabricSection(MOBS);
    public static final BooleanOption BROWN_ANT_DESCENT = ELYTHIA.define("brownAntDescent", "brownAntDescent", true,
            "Whether brown ant trips to Elythia play the Descent, sinking into a void and gliding down from the sky, and trips home play the Waking.").fabricSection(MOBS);
    public static final BooleanOption RED_ANT_FLIP = ELYTHIA.define("redAntFlip", "redAntFlip", true,
            "Whether red ant trips to and from Thoraxis play the Flip, where you fall upward as the world rolls over.").fabricSection(MOBS);
    public static final BooleanOption TERMITE_BURROW = ELYTHIA.define("termiteBurrow", "termiteBurrow", true,
            "Whether termite trips to and from Cavaryn play the Burrow, crumbling through the ground or bursting back out.").fabricSection(MOBS);
    public static final BooleanOption RAINBOW_ANT_PRISM = ELYTHIA.define("rainbowAntPrism", "rainbowAntPrism", true,
            "Whether rainbow ant trips to and from Infinity dimensions play the Prism, splitting the world into color.").fabricSection(MOBS);
    public static final BooleanOption ELYTHIA_ECHOES = ELYTHIA.define("elythiaEchoes", "echoes", true,
            "Whether a faint echo of yourself sometimes replays where you walked a few minutes earlier. Client-side visual only.").fabricSection(MOBS);
    public static final BooleanOption ELYTHIA_EVENTS = ELYTHIA.define("elythiaEvents", "events", true,
            "Whether Elythia rolls sky, weather, and creature events such as auroras, meteor showers, lumen rain, towering clouds, and deer migrations.").fabricSection(MOBS);
    public static final BooleanOption ELYTHIA_RAIN_GROWTH = ELYTHIA.define("elythiaRainGrowth", "rainGrowth", true,
            "Whether rain in Elythia makes exposed crops and saplings grow faster. Lumen rain doubles the effect.").fabricSection(MOBS);
    public static final BooleanOption THORAXIS_EVENTS = ELYTHIA.define("thoraxisEvents", "thoraxisEvents", true,
            "Whether Thoraxis rolls events such as weightlessness, temporal bubbles, upward antiwater rain, the watching eyes, blind skies, and dreamstorms.").fabricSection(MOBS);

    private static final Group ELYTHIA_THROWBACK_ZONES = misc("elythia.throwbackZones").fabricSection(MOBS);
    public static final BooleanOption THROWBACK_ZONES_ENABLED = ELYTHIA_THROWBACK_ZONES.define("throwbackZonesEnabled", "enabled", true,
            "Whether Remembrance Torches create Throwback Zones.");
    public static final IntOption THROWBACK_TORCH_RADIUS = ELYTHIA_THROWBACK_ZONES.defineInRange("throwbackTorchRadius", "torchRadius", 24, 1, 128,
            "How many blocks a placed or structure Remembrance Torch reaches. Nerd pole torches use wildZoneMinRadius and wildZoneMaxRadius instead.");
    public static final IntOption THROWBACK_WILD_ZONE_MIN_RADIUS = ELYTHIA_THROWBACK_ZONES.defineInRange("throwbackWildZoneMinRadius", "wildZoneMinRadius", 48, 1, 128,
            "Smallest radius in blocks for a nerd pole torch. Applies to newly generated poles.");
    public static final IntOption THROWBACK_WILD_ZONE_MAX_RADIUS = ELYTHIA_THROWBACK_ZONES.defineInRange("throwbackWildZoneMaxRadius", "wildZoneMaxRadius", 72, 1, 128,
            "Largest radius in blocks for a nerd pole torch. Applies to newly generated poles. Treated as the minimum if set lower than it.");
    public static final DoubleOption THROWBACK_WILD_ZONE_CHANCE = ELYTHIA_THROWBACK_ZONES.defineInRange("throwbackWildZoneChance", "wildZoneChance", 0.25D, 0.0D, 1.0D,
            "Chance that each 320x320 block region of Elythia contains a free-standing Throwback Zone.");
    public static final BooleanOption THROWBACK_NO_ATTACK_COOLDOWN = ELYTHIA_THROWBACK_ZONES.define("throwbackNoAttackCooldown", "noAttackCooldown", true,
            "Whether players inside a Throwback Zone have no attack cooldown.");
    public static final BooleanOption THROWBACK_CLASSIC_HURT_SOUND = ELYTHIA_THROWBACK_ZONES.define("throwbackClassicHurtSound", "classicHurtSound", true,
            "Whether players inside a Throwback Zone use the classic hurt sound.");
    public static final BooleanOption THROWBACK_CLASSIC_FOOD = ELYTHIA_THROWBACK_ZONES.define("throwbackClassicFood", "classicFood", true,
            "Whether hunger is hidden and paused inside a Throwback Zone, with food healing hearts directly like pre-Beta 1.8.");
    public static final BooleanOption THROWBACK_CLASSIC_MUSIC = ELYTHIA_THROWBACK_ZONES.define("throwbackClassicMusic", "classicMusic", true,
            "Whether classic music plays inside a Throwback Zone.");
    public static final BooleanOption THROWBACK_DENSE_FOG = ELYTHIA_THROWBACK_ZONES.define("throwbackDenseFog", "denseFog", true,
            "Whether fog closes in inside a Throwback Zone.");
    public static final BooleanOption THROWBACK_DREAM_HAZE = ELYTHIA_THROWBACK_ZONES.define("throwbackDreamHaze", "dreamHaze", true,
            "Whether the dream post effect and Elythia color grade are rendered.");
    public static final DoubleOption THROWBACK_DREAM_STRENGTH = ELYTHIA_THROWBACK_ZONES.defineInRange("throwbackDreamStrength", "dreamStrength", 1.0D, 0.0D, 1.0D,
            "Strength of the dream post effect inside Throwback Zones, from 0.0 to 1.0.");
    public static final BooleanOption THROWBACK_AFTERIMAGES = ELYTHIA_THROWBACK_ZONES.define("throwbackAfterimages", "afterimages", true,
            "Whether the very faint afterimage part of the dream effect is rendered.");

    private static final Group GIANT_LILY_PAD = misc("giantLilyPad");
    public static final DoubleOption GIANT_LILY_PAD_LAUNCH_DISTANCE = GIANT_LILY_PAD.defineInRange("giantLilyPadLaunchDistance", "giantLilyPadLaunchDistance", 4.0D, 0.0D, 32.0D,
            "Roughly how many blocks a Giant Lily Pad launches players and everything else on it when a player jumps from it.");

    private static final Group ICHOR = misc("ichor");
    public static final BooleanOption ICHOR_WITHER_ENABLED = ICHOR.define("ichorWitherEnabled", "witherEnabled", true,
            "If true, players submerged in ichor receive a Wither effect.");

    private static final Group HUSHWEED = misc("hushweed");
    public static final DoubleOption HUSHWEED_SPORE_LIFETIME_SECONDS = HUSHWEED.defineInRange("hushweedSporeLifetimeSeconds", "sporeLifetimeSeconds", 5.0D, 0.1D, 120.0D,
            "How long (in seconds) a Hushweed spore projectile stays alive before disappearing.");

    private static final Group INFINITY_DIMENSIONS = misc("infinityDimensions");
    public static final BooleanOption DISABLE_INFINITY_BOOK_PORTAL_CREATION = INFINITY_DIMENSIONS.define("disableInfinityBookPortalCreation", "disableInfinityBookPortalCreation", true,
            "If true, book and quills cannot be thrown into nether portals to create random dimensions.");
    public static final BooleanOption RAINBOW_ANTS_LEAD_TO_INFINITY_DIMENSIONS = INFINITY_DIMENSIONS.define("rainbowAntsLeadToInfinityDimensions", "rainbowAntsLeadToInfinityDimensions", true,
            "Whether rainbow ants open randomly generated Infinity dimensions.",
            "Only works if the Infinite Dimensions mod is installed.");
    public static final DoubleOption RAINBOW_ANT_INFINITY_EASTER_EGG_CHANCE = INFINITY_DIMENSIONS.defineInRange("rainbowAntInfinityEasterEggChance", "rainbowAntInfinityEasterEggChance", 0.01D, 0.0D, 1.0D,
            "Chance for a rainbow ant Infinity destination roll to select an Infinity easter egg dimension instead of a normal generated one.",
            "0.01 = 1%, 0 disables easter egg rolls.").fabricSection(MOBS);

    private static final Group PERMANENT_PORTALS = misc("permanentPortals");
    public static final BooleanOption PERMANENT_PORTALS_ENABLED = PERMANENT_PORTALS.define("permanentPortalsEnabled", "permanentPortalsEnabled", true,
            "Master toggle for sacrifice-activated permanent portals.");
    public static final BooleanOption PERMANENT_PORTALS_FLINT_AND_STEEL_ENABLED = PERMANENT_PORTALS.define("permanentPortalsFlintAndSteelEnabled", "permanentPortalsFlintAndSteelEnabled", false,
            "Whether flint and steel can ignite permanent portal frames.");
    public static final BooleanOption ELYTHIA_PORTAL_ENABLED = PERMANENT_PORTALS.define("elythiaPortalEnabled", "elythiaPortalEnabled", true,
            "Whether mossy ouranwood wood portals to Elythia can activate and function.");
    public static final BooleanOption THORAXIS_PORTAL_ENABLED = PERMANENT_PORTALS.define("thoraxisPortalEnabled", "thoraxisPortalEnabled", true,
            "Whether Nyxite portals to Thoraxis can activate and function.");
    public static final BooleanOption CAVARYN_PORTAL_ENABLED = PERMANENT_PORTALS.define("cavarynPortalEnabled", "cavarynPortalEnabled", true,
            "Whether Myrmite portals to Cavaryn can activate and function.");

    private static final Group PORTAL_GUN = misc("portalGun");
    public static final BooleanOption PORTAL_GUN_CAN_FIRE_THROUGH_GLASS = PORTAL_GUN.define("portalGunCanFireThroughGlass", "canFireThroughGlass", false);
    public static final BooleanOption PORTAL_GUN_CAN_FIRE_THROUGH_LIQUID = PORTAL_GUN.define("portalGunCanFireThroughLiquid", "canFireThroughLiquid", false);
    public static final BooleanOption PORTAL_GUN_CAN_PORTALS_RESIZE_WHEN_CREATED = PORTAL_GUN.define("portalGunCanPortalsResizeWhenCreated", "canPortalsResizeWhenCreated", true);
    public static final BooleanOption PORTAL_GUN_CAN_PORTAL_PROJECTILES_CHUNKLOAD = PORTAL_GUN.define("portalGunCanPortalProjectilesChunkload", "canPortalProjectilesChunkload", true);
    public static final BooleanOption PORTAL_GUN_CAN_PORTALS_CHUNKLOAD = PORTAL_GUN.define("portalGunCanPortalsChunkload", "canPortalsChunkload", true,
            "Linked portal gun portals keep their chunks loaded so they work at any distance within a dimension. Disable to reduce server load.");
    public static final BooleanOption PORTAL_GUN_SEE_THROUGH_PORTALS = PORTAL_GUN.define("portalGunSeeThroughPortals", "seeThroughPortals", true);
    public static final BooleanOption PORTAL_GUN_FANCY_PORTALS = PORTAL_GUN.define("portalGunFancyPortals", "fancyPortals", true);
    public static final IntOption PORTAL_GUN_MAX_SHOOT_DISTANCE = PORTAL_GUN.defineInRange("portalGunMaxShootDistance", "maxShootDistance", 10000, 1, Integer.MAX_VALUE).clamped();
    public static final IntOption PORTAL_GUN_MAX_LIVE_VIEWS = PORTAL_GUN.defineInRange("portalGunMaxLiveViews", "maxLiveViews", 8, 0, 32,
            "How many portals can show a live see-through view at once. Each one re-renders the world, so higher values cost frame rate. 0 shows only the animated surface.").clamped();
    public static final DoubleOption PORTAL_GUN_MIN_FLOOR_EXIT_SPEED = PORTAL_GUN.defineInRange("portalGunMinFloorExitSpeed", "minFloorExitSpeed", 0.6D, 0.0D, 4.0D,
            "Minimum speed in blocks/tick when leaving an upward-facing portal, so the traveller clears it. 0 disables.").clamped();
    public static final DoubleOption PORTAL_GUN_MAX_EXIT_SPEED = PORTAL_GUN.defineInRange("portalGunMaxExitSpeed", "maxExitSpeed", 0.0D, 0.0D, 100.0D,
            "Maximum speed in blocks/tick when leaving a portal. 0 keeps momentum uncapped.").clamped();
    public static final BooleanOption PORTAL_GUN_MOON_PULLS_BLOCKS = PORTAL_GUN.define("portalGunMoonPullsBlocks", "moonPullsBlocks", true,
            "Whether a portal opened by shooting the moon rips blocks loose and pulls them into space.");
    public static final IntOption PORTAL_GUN_MOON_PORTAL_SECONDS = PORTAL_GUN.defineInRange("portalGunMoonPortalSeconds", "moonPortalSeconds", 10, 1, 120,
            "How long a moon portal stays open, in seconds.").clamped();
    public static final IntOption PORTAL_GUN_MOON_BLOCK_CAP = PORTAL_GUN.defineInRange("portalGunMoonBlockCap", "moonBlockCap", 500, 0, 2000,
            "Maximum number of blocks a single moon portal can pull in.").clamped();

    private static final Group DIAMOND_MINECART = misc("diamondMinecart");
    public static final BooleanOption DIAMOND_MINECART_ENABLED = DIAMOND_MINECART.define("diamondMinecartEnabled", "enabled", true,
            "Master toggle for the diamond minecart's custom propulsion and rail-laying behavior.");
    public static final BooleanOption DIAMOND_MINECART_PLACES_RAILS = DIAMOND_MINECART.define("diamondMinecartPlacesRails", "placesRails", true,
            "Whether the cart automatically places normal rails from the rider's inventory.");
    public static final DoubleOption DIAMOND_MINECART_CRUISE_SPEED = DIAMOND_MINECART.defineInRange("diamondMinecartCruiseSpeed", "cruiseSpeed", 0.0D, 0.0D, 2.0D,
            "Minimum maintained speed while ridden without holding W. Set to 0 for manual control.");
    public static final DoubleOption DIAMOND_MINECART_MAX_SPEED = DIAMOND_MINECART.defineInRange("diamondMinecartMaxSpeed", "maxSpeed", 0.55D, 0.05D, 2.0D,
            "Maximum speed in blocks/tick when W is held. Vanilla rideable minecarts cap at 0.4.");
    public static final DoubleOption DIAMOND_MINECART_ACCELERATION = DIAMOND_MINECART.defineInRange("diamondMinecartAcceleration", "acceleration", 0.02D, 0.001D, 0.5D,
            "Speed gained per tick while accelerating.");
    public static final DoubleOption DIAMOND_MINECART_DECELERATION = DIAMOND_MINECART.defineInRange("diamondMinecartDeceleration", "deceleration", 0.05D, 0.001D, 0.5D,
            "Speed lost per tick while S is held (active braking).");
    public static final DoubleOption DIAMOND_MINECART_COAST_DECELERATION = DIAMOND_MINECART.defineInRange("diamondMinecartCoastDeceleration", "coastDeceleration", 0.02D, 0.001D, 0.5D,
            "Speed lost per tick when neither W nor S is held.");
    public static final BooleanOption DIAMOND_MINECART_MOB_DAMAGE_ENABLED = DIAMOND_MINECART.define("diamondMinecartMobDamageEnabled", "mobDamageEnabled", false,
            "Whether the cart damages mobs it hits while moving.");
    public static final DoubleOption DIAMOND_MINECART_MAX_MOB_DAMAGE = DIAMOND_MINECART.defineInRange("diamondMinecartMaxMobDamage", "maxMobDamage", 4.0D, 0.0D, 200.0D,
            "Maximum collision damage dealt at full speed if mob damage is enabled.");

    private static final Group HOVERBOARD = misc("hoverboard");
    public static final DoubleOption HOVERBOARD_MAX_SPEED = HOVERBOARD.defineInRange("hoverboardMaxSpeed", "maxSpeed", 6.0D, 0.05D, 12.0D,
            "Maximum hoverboard speed in blocks/tick while moving forward.");
    public static final DoubleOption HOVERBOARD_ACCELERATION = HOVERBOARD.defineInRange("hoverboardAcceleration", "acceleration", 0.05D, 0.001D, 1.0D,
            "Hoverboard speed gained per tick while moving forward. Lower values take longer to reach top speed.");

    private static final Group WORLD = misc("world");
    public static final BooleanOption DUPLICATOR_TREE_ENABLED = WORLD.define("duplicatorTreeEnabled", "duplicatorTreeEnabled", true,
            "If false, duplicator trees do not generate and duplicator saplings produce nothing.");
    public static final BooleanOption FOSSILS_ENABLED = WORLD.define("fossilsEnabled", "fossilsEnabled", true, AntarchyConfigVersion.FOSSILS_ENABLED_COMMENT);
    public static final StringOption FOSSIL_ENTITY_BLACKLIST = WORLD.defineList("fossilEntityBlacklist", "fossilEntityBlacklist", AntarchyConfigVersion.FOSSIL_ENTITY_BLACKLIST_DEFAULT,
            AntarchyConfigVersion.FOSSIL_ENTITY_BLACKLIST_COMMENT);
    public static final BooleanOption GLOW_VINES_UNDER_LEAVES = WORLD.define("glowVinesUnderLeaves", "glowVinesUnderLeaves", true,
            "Whether glow vines can be placed and survive when attached under leaf blocks.");
    public static final BooleanOption SWING_THROUGH_GRASS_ENABLED = WORLD.define("swingThroughGrassEnabled", "swingThroughGrassEnabled", true,
            "If true, empty collision plants like grass do not block melee target picking.");
    public static final BooleanOption ANT_END_POEM = WORLD.define("antEndPoem", "antEndPoem", true,
            "If true, the End poem is a conversation between two ants.");
    public static final BooleanOption ALEXS_CAVES_BIOMES = WORLD.define("alexsCavesBiomes", "alexsCavesBiomes", true,
            "If true and Alex's Caves is installed, its biomes also generate in Antarchy's dimensions.");
    public static final BooleanOption FABRIC_KEYBINDING_CONFLICT_FIX_ENABLED = WORLD.define("fabricKeybindingConflictFixEnabled", "fabricKeybindingConflictFixEnabled", true);
    public static final BooleanOption EXPERIMENTAL_SETTINGS_POPUP_DISABLED = WORLD.define("experimentalSettingsPopupDisabled", "experimentalSettingsPopupDisabled", true);
    public static final BooleanOption ENTITY_SPECIFIC_FIRE_OVERLAY_ENABLED = WORLD.define("entitySpecificFireOverlayEnabled", "entitySpecificFireOverlayEnabled", true,
            "If true, burning entities use soul fire / dream fire overlays where appropriate.");
    public static final BooleanOption BOATS_CLIMB_WATER_STEPS = fabricOnly(MISC, "boatsClimbWaterSteps", true);
    public static final DoubleOption BOAT_WATER_STEP_MAX_HEIGHT = fabricOnly(MISC, "boatWaterStepMaxHeight", 1.0D);

    private static final List<ConfigOption<?>> OPTIONS = ALL.stream().filter(ConfigOption::present).toList();

    private AntarchyOptions() {
    }

    public static List<ConfigOption<?>> options() {
        return OPTIONS;
    }

    private static Group mobs(String path) {
        return new Group(MOBS, path, MOBS, true);
    }

    private static Group tools(String path) {
        return new Group(TOOLS, path, TOOLS, true);
    }

    private static Group misc(String path) {
        return new Group(MISC, path, MISC, true);
    }

    private static BooleanOption fabricOnly(Section section, String name, boolean defaultValue) {
        return add(new BooleanOption(name, section, null, defaultValue, NO_COMMENT));
    }

    private static IntOption fabricOnly(Section section, String name, int defaultValue) {
        return add(new IntOption(name, section, null, defaultValue, Integer.MIN_VALUE, Integer.MAX_VALUE, NO_COMMENT));
    }

    private static DoubleOption fabricOnly(Section section, String name, double defaultValue) {
        return add(new DoubleOption(name, section, null, defaultValue, -Double.MAX_VALUE, Double.MAX_VALUE, NO_COMMENT));
    }

    private static <O extends ConfigOption<O>> O add(O option) {
        ALL.add(option);
        return option;
    }

    private static final class Group {
        private final Section section;
        private final List<String> path;
        private final Section fabricSection;
        private final boolean present;

        private Group(Section section, String path, Section fabricSection, boolean present) {
            this(section, path.isEmpty() ? List.of() : List.of(path.split("\\.")), fabricSection, present);
        }

        private Group(Section section, List<String> path, Section fabricSection, boolean present) {
            this.section = section;
            this.path = path;
            this.fabricSection = fabricSection;
            this.present = present;
        }

        private Group fabricSection(Section fabricSection) {
            return new Group(section, path, fabricSection, present);
        }

        private Group when(boolean present) {
            return new Group(section, path, fabricSection, present);
        }

        private BooleanOption define(String name, String key, boolean defaultValue, String... comment) {
            return place(new BooleanOption(name, section, keyPath(key), defaultValue, comment));
        }

        private IntOption defineInRange(String name, String key, int defaultValue, int min, int max, String... comment) {
            return place(new IntOption(name, section, keyPath(key), defaultValue, min, max, comment));
        }

        private DoubleOption defineInRange(String name, String key, double defaultValue, double min, double max, String... comment) {
            return place(new DoubleOption(name, section, keyPath(key), defaultValue, min, max, comment));
        }

        private FloatOption defineFloat(String name, String key, double defaultValue, double min, double max, String... comment) {
            return place(new FloatOption(name, section, keyPath(key), defaultValue, min, max, comment));
        }

        private StringOption defineId(String name, String key, String defaultValue, String... comment) {
            return place(new StringOption(name, section, keyPath(key), defaultValue, false, comment));
        }

        private StringOption defineList(String name, String key, String defaultValue, String... comment) {
            return place(new StringOption(name, section, keyPath(key), defaultValue, true, comment));
        }

        private List<String> keyPath(String key) {
            List<String> keyPath = new ArrayList<>(path);
            keyPath.add(key);
            return List.copyOf(keyPath);
        }

        private <O extends ConfigOption<O>> O place(O option) {
            return add(option.fabricSection(fabricSection).when(present));
        }
    }
}
