package com.craisinlord.antarchy.config;

final class AntarchyConfigVersion {
    static final boolean MOB_GEAR = true;
    static final boolean BEAM_VOLLEY_GAPS = true;
    static final boolean EASTER_BUNNY_NATURAL_SPAWNS = false;
    static final boolean ANTZILLA = true;
    static final boolean OLD_QUEEN_ATTACKS = false;
    static final boolean BOSS_REWORK = true;
    static final double KRAKEN_HEALTH = 1500.0D;
    static final double KRAKEN_HEALTH_TOML = 1500.0D;
    static final double HERCULES_BEETLE_HEALTH = 1000.0D;
    static final double HERCULES_BEETLE_ATTACK_DAMAGE = 45.0D;
    static final double HERCULES_BEETLE_CHARGE_DAMAGE = 60.0D;
    static final double HERCULES_BEETLE_HEALTH_TOML = 1000.0D;
    static final double KRAKEN_ATTACK_DAMAGE = 10.0D;
    static final double KING_ATTACK_DAMAGE = 8.0D;
    static final double QUEEN_ATTACK_DAMAGE = 9.0D;
    static final double ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER = 0.0D;
    static final double QUEEN_BEAM_DAMAGE = 14.0D;
    static final double KING_BEAM_DAMAGE = 10.0D;
    static final double KING_FIREBALL_DAMAGE = 10.0D;
    static final double KING_ICEBALL_DAMAGE = 12.0D;
    static final double KING_ICE_SPIKE_DAMAGE = 12.0D;
    static final String FOSSILS_ENABLED_COMMENT =
            "If false, Crystallized Amber no longer generates in Cavaryn.";
    static final String FOSSIL_ENTITY_BLACKLIST_COMMENT =
            "Entity ids that never appear in a fossil pool. Use modid:* to exclude every entity from a mod. The entity tag antarchy:fossil_blacklist also removes mobs from every pool.";

    static final String FOSSIL_ENTITY_BLACKLIST_DEFAULT = "";

    private AntarchyConfigVersion() {
    }
}
