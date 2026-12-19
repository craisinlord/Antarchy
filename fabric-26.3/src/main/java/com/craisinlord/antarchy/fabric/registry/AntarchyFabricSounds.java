package com.craisinlord.antarchy.fabric.registry;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

public final class AntarchyFabricSounds {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, Antarchy.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SQUIDZOOKA_FIRE = registerSoundEvent("squidzooka_fire");

    public static final DeferredHolder<SoundEvent, SoundEvent> SHRINK_RAY_CHARGE = registerSoundEvent("shrink_ray_charge");

    public static final DeferredHolder<SoundEvent, SoundEvent> SHRINK_RAY_LOOP = registerSoundEvent("shrink_ray_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> GROWTH_RAY_CHARGE = registerSoundEvent("growth_ray_charge");

    public static final DeferredHolder<SoundEvent, SoundEvent> GROWTH_RAY_LOOP = registerSoundEvent("growth_ray_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> SIZE_RAY_WEAKSHOT = registerSoundEvent("size_ray_weakshot");

    public static final DeferredHolder<SoundEvent, SoundEvent> SIZE_RAY_MEDIUMSHOT = registerSoundEvent("size_ray_mediumshot");

    public static final DeferredHolder<SoundEvent, SoundEvent> SIZE_RAY_CRITSHOT = registerSoundEvent("size_ray_critshot");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_AMBIENT = registerSoundEvent("ant_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_IDLE = registerSoundEvent("ant_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_HURT = registerSoundEvent("ant_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_BITE = registerSoundEvent("ant_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_GATHER = registerSoundEvent("ant_gather");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_NEST = registerSoundEvent("ant_nest");

    public static final DeferredHolder<SoundEvent, SoundEvent> STRATOSHARK_BITE = registerSoundEvent("stratoshark_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> STRATOSHARK_IDLE = registerSoundEvent("stratoshark_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> STRATOSHARK_HURT = registerSoundEvent("stratoshark_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> STRATOSHARK_DEATH = registerSoundEvent("stratoshark_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> STRATOSHARK_FLY = registerSoundEvent("stratoshark_fly");

    public static final DeferredHolder<SoundEvent, SoundEvent> CATERPILLAR_IDLE = registerSoundEvent("caterpillar_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> CATERPILLAR_HURT = registerSoundEvent("caterpillar_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> CATERPILLAR_CRAWL = registerSoundEvent("caterpillar_crawl");

    public static final DeferredHolder<SoundEvent, SoundEvent> BUTTERFLY_HURT = registerSoundEvent("butterfly_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_IDLE = registerSoundEvent("brutalfly_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_DEATH = registerSoundEvent("brutalfly_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> ELYTHIA_FIREFLY_AMBIENT = registerSoundEvent("ambient.elythia.firefly");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELYTHIA_GRASS_WIND = registerSoundEvent("ambient.elythia.grass_wind");

    public static final DeferredHolder<SoundEvent, SoundEvent> ELYTHIA_OURANWOOD_FOREST_AMBIENT = registerSoundEvent("ambient.elythia.ouranwood_forest");

    public static final DeferredHolder<SoundEvent, SoundEvent> MISSILE_SQUID_AMBIENT = registerSoundEvent("missile_squid_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> MISSILE_SQUID_HURT = registerSoundEvent("missile_squid_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> MISSILE_SQUID_DEATH = registerSoundEvent("missile_squid_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> MISSILE_SQUID_ATTACK = registerSoundEvent("missile_squid_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_FLYING_LOOP = registerSoundEvent("kraken_flying_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_FLYING_SIDEWAYS_LOOP = registerSoundEvent("kraken_flying_sideways_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_ATTACK = registerSoundEvent("kraken_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_SPIN = registerSoundEvent("kraken_spin");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_ROAR = registerSoundEvent("kraken_roar");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_SUMMON = registerSoundEvent("kraken_summon");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_HURT = registerSoundEvent("kraken_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_DEATH = registerSoundEvent("kraken_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_IDLE_LOOP = registerSoundEvent("basilisk_idle_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_SLITHER_LOOP = registerSoundEvent("basilisk_slither_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_BITE = registerSoundEvent("basilisk_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_HISS = registerSoundEvent("basilisk_hiss");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_HURT = registerSoundEvent("basilisk_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> BASILISK_DEATH = registerSoundEvent("basilisk_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_NIGHTMARE_WASTES_AMBIENT = registerSoundEvent("thoraxis_nightmare_wastes_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_NIGHTMARE_WASTES_ADDITIONS = registerSoundEvent("thoraxis_nightmare_wastes_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_NIGHTMARE_WASTES_BIOME_ADDITIONS = registerSoundEvent("thoraxis_nightmare_wastes_biome_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_NIGHTMARE_WASTES_MOOD = registerSoundEvent("thoraxis_nightmare_wastes_mood");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_DREAM_DUNES_AMBIENT = registerSoundEvent("thoraxis_dream_dunes_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_DREAM_DUNES_ADDITIONS = registerSoundEvent("thoraxis_dream_dunes_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_DREAM_DUNES_BIOME_ADDITIONS = registerSoundEvent("thoraxis_dream_dunes_biome_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_DREAM_DUNES_MOOD = registerSoundEvent("thoraxis_dream_dunes_mood");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_LUCID_POOLS_AMBIENT = registerSoundEvent("thoraxis_lucid_pools_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_LUCID_POOLS_ADDITIONS = registerSoundEvent("thoraxis_lucid_pools_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_LUCID_POOLS_BIOME_ADDITIONS = registerSoundEvent("thoraxis_lucid_pools_biome_additions");

    public static final DeferredHolder<SoundEvent, SoundEvent> THORAXIS_LUCID_POOLS_MOOD = registerSoundEvent("thoraxis_lucid_pools_mood");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_LULLABY = registerSoundEvent("lucid_lullaby");

    public static final DeferredHolder<SoundEvent, SoundEvent> WHISTLING_VOID = registerSoundEvent("whistling_void");

    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_GAME_THORAXIS = registerSoundEvent("music.game.thoraxis");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIMENSIONAL_TEAR_OPEN = registerSoundEvent("dimensional_tear_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIMENSIONAL_TEAR_IDLE = registerSoundEvent("dimensional_tear_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIMENSIONAL_TEAR_CREATURE_LEAVES = registerSoundEvent("dimensional_tear_creature_leaves");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIMENSIONAL_TEAR_CLOSE = registerSoundEvent("dimensional_tear_close");

    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_GAME_CAVARYN = registerSoundEvent("music.game.cavaryn");

    public static final DeferredHolder<SoundEvent, SoundEvent> WISTFUL_WANDERINGS = registerSoundEvent("wistful_wanderings");

    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_GAME_ELYTHIA = registerSoundEvent("music.game.elythia");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_AMBIENT = registerSoundEvent("lucid_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_FLYING = registerSoundEvent("lucid_flying");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_ATTACK = registerSoundEvent("lucid_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_BOLT_SOUND = registerSoundEvent("lucid_bolt");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_HURT = registerSoundEvent("lucid_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> LUCID_DEATH = registerSoundEvent("lucid_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_IDLE = registerSoundEvent("reverie_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_HURT = registerSoundEvent("reverie_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_WORRY = registerSoundEvent("reverie_worry");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_SAVE = registerSoundEvent("reverie_save");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_JOIN_PLAYER = registerSoundEvent("reverie_join_player");

    public static final DeferredHolder<SoundEvent, SoundEvent> REVERIE_ALERT = registerSoundEvent("reverie_alert");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_IDLE = registerSoundEvent("flying_squirrel_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_BEG = registerSoundEvent("flying_squirrel_beg");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_NUT = registerSoundEvent("flying_squirrel_nut");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_GLIDE_LOOP = registerSoundEvent("flying_squirrel_glide_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_HURT = registerSoundEvent("flying_squirrel_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYING_SQUIRREL_DEATH = registerSoundEvent("flying_squirrel_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_IDLE = registerSoundEvent("nightmare_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_HURT = registerSoundEvent("nightmare_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_ROAR = registerSoundEvent("nightmare_roar");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_DEATH = registerSoundEvent("nightmare_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_BITE = registerSoundEvent("nightmare_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_FLAP = registerSoundEvent("nightmare_flap");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_ATTACK = registerSoundEvent("flytrap_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_GRAB = registerSoundEvent("flytrap_grab");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_HURT = registerSoundEvent("flytrap_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_DEATH = registerSoundEvent("flytrap_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_HISS = registerSoundEvent("flytrap_hiss");

    public static final DeferredHolder<SoundEvent, SoundEvent> FLYTRAP_GROWL = registerSoundEvent("flytrap_growl");

    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_LUNGE = registerSoundEvent("alpha_mantis_lunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_SNAP = registerSoundEvent("alpha_mantis_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_CRUNCH = registerSoundEvent("alpha_mantis_crunch");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_CALL = registerSoundEvent("alpha_mantis_call");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_RAGE = registerSoundEvent("alpha_mantis_rage");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_AMBIENT = registerSoundEvent("mantis_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_HURT = registerSoundEvent("mantis_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_ATTACK = registerSoundEvent("mantis_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_WINGS = registerSoundEvent("alpha_mantis_wings");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_WINGS = registerSoundEvent("mantis_wings");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_FLY_LOOP = registerSoundEvent("mantis_fly_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTICORE_IDLE = registerSoundEvent("manticore_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTICORE_WALK = registerSoundEvent("manticore_walk");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTICORE_FLY = registerSoundEvent("manticore_fly");

    public static final DeferredHolder<SoundEvent, SoundEvent> MANTICORE_BITE = registerSoundEvent("manticore_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_GUN_PICKUP = registerSoundEvent("gravity_gun_pickup");

    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_GUN_DROP = registerSoundEvent("gravity_gun_drop");

    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_GUN_HOLD_LOOP = registerSoundEvent("gravity_gun_hold_loop");

    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_GUN_LAUNCH = registerSoundEvent("gravity_gun_launch");

    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_GUN_DRYFIRE = registerSoundEvent("gravity_gun_dryfire");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_GUN_FIRE_BLUE = registerSoundEvent("portal_gun_fire_blue");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_GUN_FIRE_ORANGE = registerSoundEvent("portal_gun_fire_orange");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_GUN_INVALID_SURFACE = registerSoundEvent("portal_gun_invalid_surface");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_OPEN_BLUE = registerSoundEvent("portal_open_blue");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_OPEN_ORANGE = registerSoundEvent("portal_open_orange");

    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_FIZZLE = registerSoundEvent("portal_fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_ENTER = registerSoundEvent("portal_enter");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_EXIT = registerSoundEvent("portal_exit");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_AMBIENT = registerSoundEvent("portal_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> BED_BUG_AMBIENT = registerSoundEvent("bed_bug_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> BED_BUG_HURT = registerSoundEvent("bed_bug_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> BED_BUG_ATTACK = registerSoundEvent("bed_bug_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> WASP_IDLE = registerSoundEvent("wasp_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> WASP_HURT = registerSoundEvent("wasp_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> WASP_ATTACK = registerSoundEvent("wasp_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> WASP_DEATH = registerSoundEvent("wasp_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_AMBIENT = registerSoundEvent("scorpion_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_HURT = registerSoundEvent("scorpion_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_ATTACK = registerSoundEvent("scorpion_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> EMPEROR_SCORPION_AMBIENT = registerSoundEvent("emperor_scorpion_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> EMPEROR_SCORPION_HURT = registerSoundEvent("emperor_scorpion_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> EMPEROR_SCORPION_ATTACK = registerSoundEvent("emperor_scorpion_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> EMPEROR_SCORPION_ROAR = registerSoundEvent("emperor_scorpion_roar");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEWORM_AMBIENT = registerSoundEvent("moleworm_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEWORM_HURT = registerSoundEvent("moleworm_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEWORM_ATTACK = registerSoundEvent("moleworm_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEWORM_DIG = registerSoundEvent("moleworm_dig");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEVORE_AMBIENT = registerSoundEvent("molevore_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEVORE_HURT = registerSoundEvent("molevore_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEVORE_ATTACK = registerSoundEvent("molevore_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> MOLEVORE_DIG = registerSoundEvent("molevore_dig");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOMBER_WALK = registerSoundEvent("bomber_walk");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOMBER_KNOCK = registerSoundEvent("bomber_knock");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOMBER_EXPLODE = registerSoundEvent("bomber_explode");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_IDLE = registerSoundEvent("toreterror_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_HURT = registerSoundEvent("toreterror_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_DEATH = registerSoundEvent("toreterror_death");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_BOMBER_FIRE = registerSoundEvent("toreterror_bomber_fire");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_SPIN = registerSoundEvent("toreterror_spin");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_RICOCHET = registerSoundEvent("toreterror_ricochet");

    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_CANNON_FIRE = registerSoundEvent("water_cannon_fire");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_JUMP_UP = registerSoundEvent("toreterror_jump_up");

    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_JUMP_LAND = registerSoundEvent("toreterror_jump_land");

    public static final DeferredHolder<SoundEvent, SoundEvent> STINKY_FLY_SOUND = registerSoundEvent("stinky_fly");

    public static final DeferredHolder<SoundEvent, SoundEvent> STINK_BUG_FART = registerSoundEvent("stink_bug_fart");

    public static final DeferredHolder<SoundEvent, SoundEvent> STINK_BUG_IDLE = registerSoundEvent("stink_bug_idle");

    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HEARTBEAT = registerSoundEvent("cavaryn_heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HIVE_ANSWER = registerSoundEvent("cavaryn_hive_answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HIVE_STIR = registerSoundEvent("cavaryn_hive_stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HIVE_HUNT = registerSoundEvent("cavaryn_hive_hunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HIVE_SWARM = registerSoundEvent("cavaryn_hive_swarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_WAKE = registerSoundEvent("brood_womb_wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_THRESHOLD = registerSoundEvent("brood_womb_threshold");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_RUPTURE = registerSoundEvent("brood_womb_rupture");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_CLEARED = registerSoundEvent("brood_womb_cleared");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_GULP = registerSoundEvent("brood_womb_gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_WOMB_WARNING = registerSoundEvent("brood_womb_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVARYN_HIVE_RETREAT = registerSoundEvent("cavaryn_hive_retreat");

    public static final DeferredHolder<SoundEvent, SoundEvent> VENENATUS = registerSoundEvent("venenatus");

    public static final DeferredHolder<SoundEvent, SoundEvent> ROLLY_POLLY_IDLE = registerSoundEvent("rolly_polly_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROLLY_POLLY_WHEEL_MODE = registerSoundEvent("rolly_polly_wheel_mode");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROLLY_POLLY_NORMAL_MODE = registerSoundEvent("rolly_polly_normal_mode");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROLLY_POLLY_ROLL = registerSoundEvent("rolly_polly_roll");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_YOUNG_IDLE = registerSoundEvent("jerry_young_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_YOUNG_HURT = registerSoundEvent("jerry_young_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_YOUNG_DEATH = registerSoundEvent("jerry_young_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_YOUNG_ATTACK = registerSoundEvent("jerry_young_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_ADULT_IDLE = registerSoundEvent("jerry_adult_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_ADULT_HURT = registerSoundEvent("jerry_adult_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_ADULT_DEATH = registerSoundEvent("jerry_adult_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERRY_ADULT_ATTACK = registerSoundEvent("jerry_adult_attack");

    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLING_BLIGHT_GROWL = registerSoundEvent("crawling_blight_growl");

    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLING_BLIGHT_HURT = registerSoundEvent("crawling_blight_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLING_BLIGHT_BITE = registerSoundEvent("crawling_blight_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> SKULKING_FRIGHT_SNARL = registerSoundEvent("skulking_fright_snarl");

    public static final DeferredHolder<SoundEvent, SoundEvent> SKULKING_FRIGHT_HURT = registerSoundEvent("skulking_fright_hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> SKULKING_FRIGHT_BITE = registerSoundEvent("skulking_fright_bite");

    public static final DeferredHolder<SoundEvent, SoundEvent> SKULKING_FRIGHT_FLY_LOOP = registerSoundEvent("skulking_fright_fly_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKULKING_FRIGHT_HUSH = registerSoundEvent("skulking_fright_hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_IDLE = registerSoundEvent("hercules_beetle_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_HURT = registerSoundEvent("hercules_beetle_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_ATTACK = registerSoundEvent("hercules_beetle_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_CRY = registerSoundEvent("hercules_beetle_cry");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_CHARGE_START = registerSoundEvent("hercules_beetle_charge_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_KNOCKED_DOWN = registerSoundEvent("hercules_beetle_knocked_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_DEATH = registerSoundEvent("hercules_beetle_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_STEP = registerSoundEvent("hercules_beetle_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_FLY = registerSoundEvent("hercules_beetle_fly");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERCULES_BEETLE_WING_QUIRK = registerSoundEvent("hercules_beetle_wing_quirk");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRINGBUG_IDLE = registerSoundEvent("springbug_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIT_BUG_IDLE = registerSoundEvent("spit_bug_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRINGBUG_HURT = registerSoundEvent("springbug_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRINGBUG_JUMP = registerSoundEvent("springbug_jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIT_BUG_HURT = registerSoundEvent("spit_bug_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIT_BUG_SPIT = registerSoundEvent("spit_bug_spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SPIT = registerSoundEvent("brutalfly_spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SCREECH = registerSoundEvent("brutalfly_screech");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_THEME_INTRO = registerSoundEvent("brutalfly_theme_intro");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_THEME_LOOP = registerSoundEvent("brutalfly_theme_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_THEME_INTRO = registerSoundEvent("antzilla_theme_intro");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_THEME_LOOP = registerSoundEvent("antzilla_theme_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_HURT = registerSoundEvent("brutalfly_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_CHARGE = registerSoundEvent("brutalfly_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SPLAT = registerSoundEvent("brutalfly_splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SLAM = registerSoundEvent("brutalfly_slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SKITTER = registerSoundEvent("brutalfly_skitter");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_RATTLE = registerSoundEvent("brutalfly_rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_HISS = registerSoundEvent("brutalfly_hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_TEAR = registerSoundEvent("brutalfly_tear");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_BURST = registerSoundEvent("brutalfly_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_WINGS = registerSoundEvent("brutalfly_wings");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_CLICK = registerSoundEvent("brutalfly_click");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_WHOOSH = registerSoundEvent("brutalfly_whoosh");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_WHIRL = registerSoundEvent("brutalfly_whirl");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_THROW = registerSoundEvent("brutalfly_throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_GLOP = registerSoundEvent("brutalfly_glop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_THUMP = registerSoundEvent("brutalfly_thump");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_HEARTBEAT = registerSoundEvent("brutalfly_heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_SPIN = registerSoundEvent("brutalfly_spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTALFLY_CRACK = registerSoundEvent("brutalfly_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATERKILLER_AMBIENT = registerSoundEvent("caterkiller_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATERKILLER_HURT = registerSoundEvent("caterkiller_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATERKILLER_DEATH = registerSoundEvent("caterkiller_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATERKILLER_STEP = registerSoundEvent("caterkiller_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATERKILLER_SPIT = registerSoundEvent("caterkiller_spit");

    public static final DeferredHolder<SoundEvent, SoundEvent> DUCT_TAPE_USE = registerSoundEvent("duct_tape_use");

    public static final DeferredHolder<SoundEvent, SoundEvent> POTENT_NYXITE_HYPNOTIC_GAS = registerSoundEvent("potent_nyxite_hypnotic_gas");

    public static final DeferredHolder<SoundEvent, SoundEvent> POTENT_NYXITE_GEYSER_ERUPTION_START = registerSoundEvent("potent_nyxite_geyser_eruption_start");

    public static final DeferredHolder<SoundEvent, SoundEvent> POTENT_NYXITE_GEYSER_ERUPTION_ACTIVE = registerSoundEvent("potent_nyxite_geyser_eruption_active");

    public static final DeferredHolder<SoundEvent, SoundEvent> POTENT_NYXITE_GEYSER_CONTINUOUS_START = registerSoundEvent("potent_nyxite_geyser_continuous_start");

    public static final DeferredHolder<SoundEvent, SoundEvent> POTENT_NYXITE_GEYSER_CONTINUOUS_ACTIVE = registerSoundEvent("potent_nyxite_geyser_continuous_active");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_UNDERSIDE = registerSoundEvent("music_disc_underside");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_QUEEN = registerSoundEvent("the_queen");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_THEME_LOOP = registerSoundEvent("queen_theme_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_VERDANCE = registerSoundEvent("music_disc_verdance");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_GROTESQUE = registerSoundEvent("music_disc_grotesque");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORM_HOOK_FLYING = registerSoundEvent("worm_hook_flying");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_CRYSTAL_KATANA_DASH = registerSoundEvent("blood_crystal_katana_dash");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_CRYSTAL_ARMOR_EQUIP = registerSoundEvent("blood_crystal_armor_equip");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOODGLASS_WARD_HEART_BREAK = registerSoundEvent("bloodglass_ward_heart_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOODGLASS_WARD_HEART_REGEN = registerSoundEvent("bloodglass_ward_heart_regen");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANTIMETAL_PLACE = registerSoundEvent("antimetal_place");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTIMETAL_STEP = registerSoundEvent("antimetal_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTIMETAL_SCAFFOLD = registerSoundEvent("antimetal_scaffold");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOAM_PLACE = registerSoundEvent("loam_place");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRIMORDIAL_LOAM_PLACE = registerSoundEvent("primordial_loam_place");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRIMORDIAL_LOAM_STEP = registerSoundEvent("primordial_loam_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDERTRIAL_DETECT_PLAYER1 = registerSoundEvent("undertrial_detect_player1");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDERTRIAL_DETECT_PLAYER2 = registerSoundEvent("undertrial_detect_player2");

    public static final DeferredHolder<SoundEvent, SoundEvent> KING_IDLE = registerSoundEvent("king_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_WALK = registerSoundEvent("king_walk");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_FLY_LOOP = registerSoundEvent("king_fly_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_WING_FLAP = registerSoundEvent("king_wing_flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_BITE = registerSoundEvent("king_bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_STOMP = registerSoundEvent("king_stomp");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_ROAR = registerSoundEvent("king_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_HURT = registerSoundEvent("king_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_DEATH = registerSoundEvent("king_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_BEAM_SHOOT = registerSoundEvent("king_beam_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_FIREBALL_SHOOT = registerSoundEvent("king_fireball_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_ICE_SPIKES = registerSoundEvent("king_ice_spikes");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_DECREE_CAST = registerSoundEvent("king_decree_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_DECREE = registerSoundEvent("king_decree");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_SUCCESS = registerSoundEvent("king_success");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_JUDGEMENT = registerSoundEvent("king_judgement");

    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_IDLE = registerSoundEvent("queen_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_WALK = registerSoundEvent("queen_walk");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_FLY_LOOP = registerSoundEvent("queen_fly_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_WING_FLAP = registerSoundEvent("queen_wing_flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BITE = registerSoundEvent("queen_bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_STOMP = registerSoundEvent("queen_stomp");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_ROAR = registerSoundEvent("queen_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_HURT = registerSoundEvent("queen_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_DEATH = registerSoundEvent("queen_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BEAM_SHOOT = registerSoundEvent("queen_beam_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BEAM_START = registerSoundEvent("queen_beam_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BEAM_LOOP = registerSoundEvent("queen_beam_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BEAM_END = registerSoundEvent("queen_beam_end");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_BLACK_HOLE_SHOOT = registerSoundEvent("queen_black_hole_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEEN_CAST_SHOOT = registerSoundEvent("queen_cast_shoot");

    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCE_IDLE = registerSoundEvent("prince_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCE_BITE = registerSoundEvent("prince_bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCE_SHOOT = registerSoundEvent("prince_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCE_FLY = registerSoundEvent("prince_fly");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCE_STEP = registerSoundEvent("prince_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCESS_IDLE = registerSoundEvent("princess_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCESS_BITE = registerSoundEvent("princess_bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCESS_SHOOT = registerSoundEvent("princess_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCESS_FLY = registerSoundEvent("princess_fly");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRINCESS_STEP = registerSoundEvent("princess_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVERBOARD_MOUNT = registerSoundEvent("hoverboard_mount");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVERBOARD_DISMOUNT = registerSoundEvent("hoverboard_dismount");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVERBOARD_IDLE = registerSoundEvent("hoverboard_idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_HURT_CLASSIC = registerSoundEvent("entity.player.hurt_classic");
    public static final DeferredHolder<SoundEvent, SoundEvent> THROWBACK_MUSIC = registerSoundEvent("music.throwback");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_STEP = registerSoundEvent("antzilla_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_AMBIENT = registerSoundEvent("antzilla_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_GROWL = registerSoundEvent("antzilla_growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_SHIFT = registerSoundEvent("antzilla_shift");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_DIG = registerSoundEvent("antzilla_dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_CREAK = registerSoundEvent("antzilla_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_SLAM_CREAK = registerSoundEvent("antzilla_slam_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_SWIPE = registerSoundEvent("antzilla_swipe");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_CLICK = registerSoundEvent("antzilla_click");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_PATTER = registerSoundEvent("antzilla_patter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_RATTLE = registerSoundEvent("antzilla_rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_POP = registerSoundEvent("antzilla_pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_INHALE = registerSoundEvent("antzilla_inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_HEAVE = registerSoundEvent("antzilla_heave");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_THUMP = registerSoundEvent("antzilla_thump");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_SCREAM = registerSoundEvent("antzilla_scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_METEOR = registerSoundEvent("antzilla_meteor");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_DUD = registerSoundEvent("antzilla_dud");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_LAND = registerSoundEvent("antzilla_land");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_FIZZ = registerSoundEvent("antzilla_fizz");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_CLANG = registerSoundEvent("antzilla_clang");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_CRACK = registerSoundEvent("antzilla_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_WHINE = registerSoundEvent("antzilla_whine");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_BEAM = registerSoundEvent("antzilla_beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_MISFIRE = registerSoundEvent("antzilla_misfire");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_HEARTBEAT = registerSoundEvent("antzilla_heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_MELTDOWN = registerSoundEvent("antzilla_meltdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_ROAR = registerSoundEvent("antzilla_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_HURT = registerSoundEvent("antzilla_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_HURT_OPEN = registerSoundEvent("antzilla_hurt_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_DEATH = registerSoundEvent("antzilla_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_EMERGE = registerSoundEvent("antzilla_emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_RIB_RISE = registerSoundEvent("antzilla_rib_rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTZILLA_RIB_CRUMBLE = registerSoundEvent("antzilla_rib_crumble");

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBER_CRACK = registerSoundEvent("amber_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBER_SHATTER = registerSoundEvent("amber_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_WINDUP = registerSoundEvent("toreterror_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_SKID = registerSoundEvent("toreterror_skid");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_LOAD = registerSoundEvent("toreterror_load");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_SPLASH = registerSoundEvent("toreterror_splash");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_FALL = registerSoundEvent("toreterror_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_CRASH = registerSoundEvent("toreterror_crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_CLANK = registerSoundEvent("toreterror_clank");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_SPUTTER = registerSoundEvent("toreterror_sputter");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORETERROR_RUMBLE = registerSoundEvent("toreterror_rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBER_BREAK = registerSoundEvent("amber_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBER_STEP = registerSoundEvent("amber_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_CHATTER = registerSoundEvent("alpha_mantis_chatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_TAP = registerSoundEvent("alpha_mantis_tap");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_STEP = registerSoundEvent("alpha_mantis_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_LOCK = registerSoundEvent("alpha_mantis_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_SLASH = registerSoundEvent("alpha_mantis_slash");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_WING_OPEN = registerSoundEvent("alpha_mantis_wing_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_WING_CUT = registerSoundEvent("alpha_mantis_wing_cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_SWALLOW = registerSoundEvent("alpha_mantis_swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_STAMP = registerSoundEvent("alpha_mantis_stamp");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_SCREAM = registerSoundEvent("alpha_mantis_scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_HURT = registerSoundEvent("alpha_mantis_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_HURT_OPEN = registerSoundEvent("alpha_mantis_hurt_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_LAND = registerSoundEvent("alpha_mantis_land");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_SKID = registerSoundEvent("alpha_mantis_skid");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_STAB = registerSoundEvent("alpha_mantis_stab");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_STRAIN = registerSoundEvent("alpha_mantis_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_BIG_SWING = registerSoundEvent("alpha_mantis_big_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_CRACK = registerSoundEvent("alpha_mantis_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_DIVE = registerSoundEvent("alpha_mantis_dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_WING_BURST = registerSoundEvent("alpha_mantis_wing_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_THROW = registerSoundEvent("alpha_mantis_throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALPHA_MANTIS_DEFEAT = registerSoundEvent("alpha_mantis_defeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_STRIKE = registerSoundEvent("mantis_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_SQUEAL = registerSoundEvent("mantis_squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTIS_DEATH = registerSoundEvent("mantis_death");

    private static DeferredHolder<SoundEvent, SoundEvent> registerSoundEvent(String path) {
        return SOUND_EVENTS.register(path,
                () -> SoundEvent.createVariableRangeEvent(Antarchy.id(path)));
    }

}
