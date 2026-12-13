package com.craisinlord.antarchy.config;

final class AntarchyConfigVersion {
    static final boolean MOB_GEAR = false;
    static final boolean BEAM_VOLLEY_GAPS = false;
    static final boolean EASTER_BUNNY_NATURAL_SPAWNS = true;
    static final boolean ANTZILLA = false;
    static final boolean OLD_QUEEN_ATTACKS = true;
    static final boolean BOSS_REWORK = false;
    static final double KRAKEN_HEALTH = 1800.0D;
    static final double KRAKEN_HEALTH_TOML = 1500.0D;
    static final double HERCULES_BEETLE_HEALTH = 650.0D;
    static final double HERCULES_BEETLE_ATTACK_DAMAGE = 30.0D;
    static final double HERCULES_BEETLE_CHARGE_DAMAGE = 40.0D;
    static final double HERCULES_BEETLE_HEALTH_TOML = 500.0D;
    static final double KRAKEN_ATTACK_DAMAGE = 45.0D;
    static final double KING_ATTACK_DAMAGE = 50.0D;
    static final double QUEEN_ATTACK_DAMAGE = 45.0D;
    static final double ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER = 0.10D;
    static final double QUEEN_BEAM_DAMAGE = 45.0D;
    static final double KING_BEAM_DAMAGE = 50.0D;
    static final double KING_FIREBALL_DAMAGE = 48.0D;
    static final double KING_ICEBALL_DAMAGE = 18.0D;
    static final double KING_ICE_SPIKE_DAMAGE = 24.0D;
    static final String FOSSILS_ENABLED_COMMENT =
            "If false, Myrmite and Broodstone fossils no longer generate. Existing fossils still smelt into spawn eggs.";
    static final String FOSSIL_ENTITY_BLACKLIST_COMMENT =
            "Entity ids fossils can never contain. Use modid:* to exclude every entity from a mod. Fossils that already hold a blacklisted entity are rerolled to an allowed one.";

    static final String FOSSIL_ENTITY_BLACKLIST_DEFAULT = "minecraft:ender_dragon,minecraft:wither,minecraft:elder_guardian,minecraft:warden,antarchy:alpha_mantis,antarchy:brutalfly,antarchy:emperor_scorpion,antarchy:hercules_beetle,antarchy:kraken,antarchy:toreterror,antarchy:king,antarchy:queen,antarchy:prince,antarchy:princess";

    private AntarchyConfigVersion() {
    }
}
