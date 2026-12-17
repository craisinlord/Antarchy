package com.craisinlord.antarchy.config;

import java.util.Map;

final class AntarchyConfigVersion {
    static final double KRAKEN_HEALTH = 1500.0D;
    static final double HERCULES_BEETLE_HEALTH = 1000.0D;
    static final double HERCULES_BEETLE_ATTACK_DAMAGE = 45.0D;
    static final double HERCULES_BEETLE_CHARGE_DAMAGE = 60.0D;
    static final double KRAKEN_ATTACK_DAMAGE = 10.0D;
    static final double KING_ATTACK_DAMAGE = 8.0D;
    static final double QUEEN_ATTACK_DAMAGE = 9.0D;
    static final double ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER = 0.0D;
    static final double KING_BEAM_DAMAGE = 10.0D;
    static final double KING_FIREBALL_DAMAGE = 10.0D;
    static final double KING_ICEBALL_DAMAGE = 12.0D;
    static final double KING_ICE_SPIKE_DAMAGE = 12.0D;
    static final String FOSSILS_ENABLED_COMMENT =
            "If false, Crystallized Amber no longer generates in Cavaryn.";
    static final Map<String, Double> OLD_TOML_DEFAULTS = Map.ofEntries(
            Map.entry("royalGuardianArmorToughness", 4.0D),
            Map.entry("antzillaHealth", 3000.0D),
            Map.entry("bigAntoniaAttackDamage", 136.0D),
            Map.entry("queenAttackDamage", 45.0D),
            Map.entry("brutalflyHealth", 200.0D),
            Map.entry("herculesBeetleHealth", 500.0D),
            Map.entry("herculesBeetleAttackDamage", 30.0D),
            Map.entry("herculesBeetleChargeDamage", 40.0D),
            Map.entry("krakenAttackDamage", 45.0D),
            Map.entry("kingAttackDamage", 50.0D),
            Map.entry("royalBossDamagePerAdditionalPlayer", 0.1D),
            Map.entry("kingBeamDamage", 50.0D),
            Map.entry("kingFireballDamage", 48.0D),
            Map.entry("kingIceballDamage", 18.0D),
            Map.entry("kingIceSpikeDamage", 24.0D));
    static final Map<String, Double> OLD_FABRIC_DEFAULTS = Map.ofEntries(
            Map.entry("royalGuardianArmorToughness", 4.0D),
            Map.entry("antzillaHealth", 3000.0D),
            Map.entry("bigAntoniaAttackDamage", 136.0D),
            Map.entry("krakenHealth", 1800.0D),
            Map.entry("toreterrorHealth", 450.0D),
            Map.entry("queenAttackDamage", 45.0D),
            Map.entry("brutalflyHealth", 500.0D),
            Map.entry("herculesBeetleHealth", 650.0D),
            Map.entry("herculesBeetleAttackDamage", 30.0D),
            Map.entry("herculesBeetleChargeDamage", 40.0D),
            Map.entry("krakenAttackDamage", 45.0D),
            Map.entry("kingAttackDamage", 50.0D),
            Map.entry("royalBossDamagePerAdditionalPlayer", 0.1D),
            Map.entry("kingBeamDamage", 50.0D),
            Map.entry("kingFireballDamage", 48.0D),
            Map.entry("kingIceballDamage", 18.0D),
            Map.entry("kingIceSpikeDamage", 24.0D));

    private AntarchyConfigVersion() {
    }
}
