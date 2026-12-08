package com.craisinlord.antarchy.config;

import static com.craisinlord.antarchy.config.AntarchyOptions.*;

import com.craisinlord.antarchy.config.ConfigOption.StringOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class AntarchySettings {
    private static List<String> fossilEntityBlacklistEntries = parseEntryList(FOSSIL_ENTITY_BLACKLIST.get());
    private static ResourceKey<Level> brownAntDestinationDimension = dimensionKey(BROWN_ANT_DESTINATION_DIMENSION.get());
    private static ResourceKey<Level> redAntDestinationDimension = dimensionKey(RED_ANT_DESTINATION_DIMENSION.get());
    private static ResourceKey<Level> termiteDestinationDimension = dimensionKey(TERMITE_DESTINATION_DIMENSION.get());
    private static ResourceKey<Level> rainbowAntNonInfinityFallbackDimension = dimensionKey(RAINBOW_ANT_NON_INFINITY_FALLBACK_DIMENSION.get());

    private static final double  reveriePreferredFollowMinDistance = 2.5D;
    private static final double  reveriePreferredFollowMaxDistance = 2.5D;
    private static final double  reverieCatchUpDistance           = 12.0D;
    private static final int     reverieWarningApproachTicks      = 8;
    private static final int     reverieWarningHoverTicks         = 6;
    private static final int     reverieWarningReturnTicks        = 8;
    private static final int     reverieWarningPlayerHoverTicks   = 10;
    private static final double  reverieAmbientTargetMinRadius    = 1.2D;
    private static final double  reverieAmbientTargetMaxRadius    = 4.4D;
    private static final double  reverieAmbientTargetVerticalRange = 1.8D;
    private static final int     reverieAmbientTargetMaxAgeTicks  = 40;
    private static final int     reverieAmbientPulseIntervalMinTicks = 12;
    private static final int     reverieAmbientPulseIntervalMaxTicks = 19;
    private static double molevoreMovementSpeed = 0.27D;
    private static double molevoreArmor = 6.0D;
    private static double molevoreKnockbackResistance = 0.65D;
    private static double molevoreFollowRange = 28.0D;
    private static int molevoreXpReward = 20;
    private static double nightmareFlyingSpeed = 0.3D;
    private static double nightmareFollowRange = 48.0D;
    private static double nightmareKnockbackResistance = 0.75D;
    private static double nightmareArmor = 8.0D;
    private static int nightmareXpReward = 25;
    private static int nightmareAttackTotalTicks = 18;
    private static int nightmareAttackDamageTick = 9;
    private static int nightmareIntroRoarTicks = 32;
    private static int nightmareCombatRoarTicks = 24;
    private static int nightmareDeathTicks = 36;
    private static int nightmareTargetResetTicks = 60;
    private static int nightmareBedBugEggSearchInterval = 30;
    private static Runnable primordialGrassSaver = () -> {};

    private static double lucidArmorToughness = 2.0D;
    private static double flytrapArmorToughness = 3.0D;
    private static double basiliskArmorToughness = 5.0D;
    private static double nightmareMobArmorToughness = 5.0D;
    private static double alphaMantisArmorToughness = 4.0D;
    private static double herculesBeetleArmorToughness = 4.0D;
    private static double krakenArmorToughness = 6.0D;
    private static double nightmareMobArmor = 10.0D;

    private static double bossMagicPerHitCapFraction = 0.12D;
    private static int bossMagicWindowTicks = 20;
    private static double bossMagicWindowCapFraction = 0.20D;
    private static double bossMagicWardReductionFraction = 0.5D;
    private static int bossMagicWardDurationTicks = 60;
    private static int bossMagicWardTriggerBreaches = 2;
    private static List<String> magicBurstDamageNamespaces = new ArrayList<>(List.of("irons_spellbooks"));

    static {
        trackDimension(BROWN_ANT_DESTINATION_DIMENSION, key -> brownAntDestinationDimension = key);
        trackDimension(RED_ANT_DESTINATION_DIMENSION, key -> redAntDestinationDimension = key);
        trackDimension(TERMITE_DESTINATION_DIMENSION, key -> termiteDestinationDimension = key);
        trackDimension(RAINBOW_ANT_NON_INFINITY_FALLBACK_DIMENSION, key -> rainbowAntNonInfinityFallbackDimension = key);
        FOSSIL_ENTITY_BLACKLIST.onChange(value -> fossilEntityBlacklistEntries = parseEntryList(value));
    }

    private AntarchySettings() {
    }

    private static ResourceKey<Level> dimensionKey(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id));
    }

    private static void trackDimension(StringOption option, Consumer<ResourceKey<Level>> target) {
        option.normalize(id -> dimensionKey(id).location().toString());
        option.onChange(id -> target.accept(dimensionKey(id)));
    }

    public static boolean disableInfinityBookPortalCreation() {
        return DISABLE_INFINITY_BOOK_PORTAL_CREATION.get();
    }

    public static boolean easterBunnyEnabled() {
        return EASTER_BUNNY_ENABLED.get();
    }

    public static int easterBunnyMinLayCooldownSeconds() {
        return EASTER_BUNNY_MIN_LAY_COOLDOWN_SECONDS.get();
    }

    public static int easterBunnyMaxLayCooldownSeconds() {
        return Math.max(EASTER_BUNNY_MIN_LAY_COOLDOWN_SECONDS.get(), EASTER_BUNNY_MAX_LAY_COOLDOWN_SECONDS.get());
    }

    public static boolean rainbowAntsLeadToInfinityDimensions() {
        return RAINBOW_ANTS_LEAD_TO_INFINITY_DIMENSIONS.get();
    }

    public static double rainbowAntInfinityEasterEggChance() {
        return RAINBOW_ANT_INFINITY_EASTER_EGG_CHANCE.get();
    }

    public static boolean brownAntRightClickDimension() {
        return BROWN_ANT_RIGHT_CLICK_DIMENSION.get();
    }

    public static boolean redAntRightClickDimension() {
        return RED_ANT_RIGHT_CLICK_DIMENSION.get();
    }

    public static boolean rainbowAntRightClickDimension() {
        return RAINBOW_ANT_RIGHT_CLICK_DIMENSION.get();
    }

    public static boolean termiteRightClickDimension() {
        return TERMITE_RIGHT_CLICK_DIMENSION.get();
    }

    public static boolean brownAntRequiresReagent() {
        return BROWN_ANT_REQUIRES_REAGENT.get();
    }

    public static boolean redAntRequiresReagent() {
        return RED_ANT_REQUIRES_REAGENT.get();
    }

    public static boolean rainbowAntRequiresReagent() {
        return RAINBOW_ANT_REQUIRES_REAGENT.get();
    }

    public static boolean termiteRequiresReagent() {
        return TERMITE_REQUIRES_REAGENT.get();
    }

    public static boolean termitesFearBlockLight() {
        return TERMITES_FEAR_BLOCK_LIGHT.get();
    }

    public static boolean antsStealFromChests() {
        return ANTS_STEAL_FROM_CHESTS.get();
    }

    public static boolean duplicatorTreeEnabled() {
        return DUPLICATOR_TREE_ENABLED.get();
    }

    public static boolean fossilsEnabled() {
        return FOSSILS_ENABLED.get();
    }

    public static String fossilEntityBlacklist() {
        return FOSSIL_ENTITY_BLACKLIST.get();
    }

    public static List<String> fossilEntityBlacklistEntries() {
        return fossilEntityBlacklistEntries;
    }

    public static String defaultFossilEntityBlacklist() {
        return FOSSIL_ENTITY_BLACKLIST.defaultValue();
    }

    public static boolean glowVinesUnderLeaves() {
        return GLOW_VINES_UNDER_LEAVES.get();
    }

    public static boolean alexsCavesBiomes() {
        return ALEXS_CAVES_BIOMES.get();
    }

    public static void setAlexsCavesBiomes(boolean value) {
        ALEXS_CAVES_BIOMES.set(value);
    }

    public static boolean antEndPoem() {
        return ANT_END_POEM.get();
    }

    public static boolean swingThroughGrassEnabled() {
        return SWING_THROUGH_GRASS_ENABLED.get();
    }

    public static boolean fabricKeybindingConflictFixEnabled() {
        return FABRIC_KEYBINDING_CONFLICT_FIX_ENABLED.get();
    }

    public static boolean experimentalSettingsPopupDisabled() {
        return EXPERIMENTAL_SETTINGS_POPUP_DISABLED.get();
    }

    public static boolean sizeChangingRaysEnabled() {
        return SIZE_CHANGING_RAYS_ENABLED.get();
    }

    public static double sizeRayMinScale() {
        return SIZE_RAY_MIN_SCALE.get();
    }

    public static double sizeRayMaxScale() {
        return SIZE_RAY_MAX_SCALE.get();
    }

    public static double sizeRayDeltaPerHit() {
        return SIZE_RAY_DELTA_PER_HIT.get();
    }

    public static double temporalTunerMinRate() {
        return TEMPORAL_TUNER_MIN_RATE.get();
    }

    public static double temporalTunerMaxRate() {
        return TEMPORAL_TUNER_MAX_RATE.get();
    }

    public static double shrinkingPotionDelta() {
        return SHRINKING_POTION_DELTA.get();
    }

    public static double growthPotionDelta() {
        return GROWTH_POTION_DELTA.get();
    }

    public static double antDanceRadius() {
        return ANT_DANCE_RADIUS.get();
    }

    public static double brownAntHealth() {
        return BROWN_ANT_HEALTH.get();
    }

    public static double redAntHealth() {
        return RED_ANT_HEALTH.get();
    }

    public static double rainbowAntHealth() {
        return RAINBOW_ANT_HEALTH.get();
    }

    public static double termiteHealth() {
        return TERMITE_HEALTH.get();
    }

    public static double redAntAttackDamage() {
        return RED_ANT_ATTACK_DAMAGE.get();
    }

    public static double ultimateSwordAttackDamage() {
        return ULTIMATE_SWORD_ATTACK_DAMAGE.get();
    }

    public static double ultimatePickaxeAttackDamage() {
        return ULTIMATE_PICKAXE_ATTACK_DAMAGE.get();
    }

    public static double ultimateAxeAttackDamage() {
        return ULTIMATE_AXE_ATTACK_DAMAGE.get();
    }

    public static double ultimateShovelAttackDamage() {
        return ULTIMATE_SHOVEL_ATTACK_DAMAGE.get();
    }

    public static double ultimateHoeAttackDamage() {
        return ULTIMATE_HOE_ATTACK_DAMAGE.get();
    }

    public static double ultimateBowAttackDamage() {
        return ULTIMATE_BOW_ATTACK_DAMAGE.get();
    }

    public static double ultimateBowPlayerHeal() {
        return ULTIMATE_BOW_PLAYER_HEAL.get();
    }

    public static double ultimateBowDrawSpeedMultiplier() {
        return ULTIMATE_BOW_DRAW_SPEED_MULTIPLIER.get();
    }

    public static boolean ultimateBowComesEnchantedWithFlame() {
        return ULTIMATE_BOW_COMES_ENCHANTED_WITH_FLAME.get();
    }

    public static double ultimateCrossbowAttackDamage() {
        return ULTIMATE_CROSSBOW_ATTACK_DAMAGE.get();
    }

    public static double ultimateCrossbowChargeSpeedMultiplier() {
        return ULTIMATE_CROSSBOW_CHARGE_SPEED_MULTIPLIER.get();
    }

    public static double ultimateMaceDamageMultiplier() {
        return ULTIMATE_MACE_DAMAGE_MULTIPLIER.get();
    }

    public static double battleAxeAttackDamage() {
        return BATTLE_AXE_ATTACK_DAMAGE.get();
    }

    public static double bigBerthaAttackDamage() {
        return BIG_BERTHA_ATTACK_DAMAGE.get();
    }

    public static double bigBerthaReachBonus() {
        return BIG_BERTHA_REACH_BONUS.get();
    }

    public static double bigBerthaAttackSpeed() {
        return BIG_BERTHA_ATTACK_SPEED.get();
    }

    public static double attitudeAdjusterBaseDamage() {
        return ATTITUDE_ADJUSTER_BASE_DAMAGE.get();
    }

    public static boolean attitudeAdjusterBreaksBlocks() {
        return ATTITUDE_ADJUSTER_BREAKS_BLOCKS.get();
    }

    public static double bigBerthaBasiliskCooldownSeconds() {
        return BIG_BERTHA_BASILISK_COOLDOWN_SECONDS.get();
    }

    public static double bigBerthaLucidInvertedDurationSeconds() {
        return BIG_BERTHA_LUCID_INVERTED_DURATION_SECONDS.get();
    }

    public static double bigBerthaLucidInvertedDamageBonusPercent() {
        return BIG_BERTHA_LUCID_INVERTED_DAMAGE_BONUS_PERCENT.get();
    }

    public static double bigBerthaNoneModeDamageBonusPercent() {
        return BIG_BERTHA_NONE_MODE_DAMAGE_BONUS_PERCENT.get();
    }

    public static double bigBerthaNightmareDamageBonusPercent() {
        return BIG_BERTHA_NIGHTMARE_DAMAGE_BONUS_PERCENT.get();
    }

    public static double krakensGraspLightningDamage() { return KRAKENS_GRASP_LIGHTNING_DAMAGE.get(); }

    public static double potentNyxiteInvertedDurationSeconds() {
        return POTENT_NYXITE_INVERTED_DURATION_SECONDS.get();
    }

    public static boolean dimensionalTearsSpawnNaturally() {
        return DIMENSIONAL_TEARS_SPAWN_NATURALLY.get();
    }

    public static void setDimensionalTearsSpawnNaturally(boolean value) {
        DIMENSIONAL_TEARS_SPAWN_NATURALLY.set(value);
    }

    public static int dimensionalTearLifetimeTicks() {
        return DIMENSIONAL_TEAR_LIFETIME_TICKS.get();
    }

    public static void setDimensionalTearLifetimeTicks(int value) {
        DIMENSIONAL_TEAR_LIFETIME_TICKS.set(value);
    }

    public static int dimensionalTearInvertedDurationTicks() {
        return DIMENSIONAL_TEAR_INVERTED_DURATION_TICKS.get();
    }

    public static void setDimensionalTearInvertedDurationTicks(int value) {
        DIMENSIONAL_TEAR_INVERTED_DURATION_TICKS.set(value);
    }

    public static int dimensionalTearEmergenceMinIntervalTicks() {
        return DIMENSIONAL_TEAR_EMERGENCE_MIN_INTERVAL_TICKS.get();
    }

    public static void setDimensionalTearEmergenceMinIntervalTicks(int value) {
        DIMENSIONAL_TEAR_EMERGENCE_MIN_INTERVAL_TICKS.set(value);
    }

    public static int dimensionalTearEmergenceMaxIntervalTicks() {
        return DIMENSIONAL_TEAR_EMERGENCE_MAX_INTERVAL_TICKS.get();
    }

    public static void setDimensionalTearEmergenceMaxIntervalTicks(int value) {
        DIMENSIONAL_TEAR_EMERGENCE_MAX_INTERVAL_TICKS.set(value);
    }

    public static float dimensionalTearLucidEventChance() {
        return DIMENSIONAL_TEAR_LUCID_EVENT_CHANCE.get();
    }

    public static void setDimensionalTearLucidEventChance(float value) {
        DIMENSIONAL_TEAR_LUCID_EVENT_CHANCE.set(value);
    }

    public static int ultimateToolEnchantability() {
        return ULTIMATE_TOOL_ENCHANTABILITY.get();
    }

    public static int ultimateArmorEnchantability() {
        return ULTIMATE_ARMOR_ENCHANTABILITY.get();
    }

    public static int ultimateBowEnchantability() {
        return ULTIMATE_BOW_ENCHANTABILITY.get();
    }

    public static int ultimateCrossbowEnchantability() {
        return ULTIMATE_CROSSBOW_ENCHANTABILITY.get();
    }

    public static int ultimateMaceEnchantability() {
        return ULTIMATE_MACE_ENCHANTABILITY.get();
    }

    public static boolean ultimateToolsThreeByThreeEnabled() {
        return ULTIMATE_TOOLS_THREE_BY_THREE_ENABLED.get();
    }

    public static boolean ultimateToolsVeinMiningEnabled() {
        return ULTIMATE_TOOLS_VEIN_MINING_ENABLED.get();
    }

    public static int ultimateToolsVeinMiningMaxBlocks() {
        return ULTIMATE_TOOLS_VEIN_MINING_MAX_BLOCKS.get();
    }

    public static int ultimateToolsTreeFellingMaxLogs() {
        return ULTIMATE_TOOLS_TREE_FELLING_MAX_LOGS.get();
    }

    public static boolean ultimateArmorComesEnchanted() {
        return ULTIMATE_ARMOR_COMES_ENCHANTED.get();
    }

    public static int ultimateHelmetArmorValue() {
        return ULTIMATE_HELMET_ARMOR_VALUE.get();
    }

    public static int ultimateChestplateArmorValue() {
        return ULTIMATE_CHESTPLATE_ARMOR_VALUE.get();
    }

    public static int ultimateLeggingsArmorValue() {
        return ULTIMATE_LEGGINGS_ARMOR_VALUE.get();
    }

    public static int ultimateBootsArmorValue() {
        return ULTIMATE_BOOTS_ARMOR_VALUE.get();
    }

    public static double ultimateHelmetArmorToughness() {
        return ULTIMATE_HELMET_ARMOR_TOUGHNESS.get();
    }

    public static double ultimateChestplateArmorToughness() {
        return ULTIMATE_CHESTPLATE_ARMOR_TOUGHNESS.get();
    }

    public static double ultimateLeggingsArmorToughness() {
        return ULTIMATE_LEGGINGS_ARMOR_TOUGHNESS.get();
    }

    public static double ultimateBootsArmorToughness() {
        return ULTIMATE_BOOTS_ARMOR_TOUGHNESS.get();
    }

    public static ResourceKey<Level> brownAntDestinationDimension() {
        return brownAntDestinationDimension;
    }

    public static ResourceKey<Level> redAntDestinationDimension() {
        return redAntDestinationDimension;
    }

    public static ResourceKey<Level> termiteDestinationDimension() {
        return termiteDestinationDimension;
    }

    public static ResourceKey<Level> rainbowAntNonInfinityFallbackDimension() {
        return rainbowAntNonInfinityFallbackDimension;
    }

    public static double krakenHealth() {
        return KRAKEN_HEALTH.get();
    }

    public static double krakenAttackDamage() {
        return KRAKEN_ATTACK_DAMAGE.get();
    }

    public static double krakensGraspAttackDamage() { return KRAKENS_GRASP_ATTACK_DAMAGE.get(); }
    public static double krakensGraspAttackSpeed() { return KRAKENS_GRASP_ATTACK_SPEED.get(); }
    public static double krakensGraspThrownDamage() { return KRAKENS_GRASP_THROWN_DAMAGE.get(); }
    public static boolean krakensGraspInnateLoyalty() { return KRAKENS_GRASP_INNATE_LOYALTY.get(); }
    public static int krakensGraspInnateLoyaltyLevel() { return KRAKENS_GRASP_INNATE_LOYALTY_LEVEL.get(); }
    public static int krakensGraspTentacleDurationTicks() { return KRAKENS_GRASP_TENTACLE_DURATION_TICKS.get(); }
    public static double krakensGraspTentacleRadius() { return KRAKENS_GRASP_TENTACLE_RADIUS.get(); }
    public static int krakensGraspTentacleSlownessAmplifier() { return KRAKENS_GRASP_TENTACLE_SLOWNESS_AMPLIFIER.get(); }
    public static int krakensGraspTentacleSlownessRefreshTicks() { return KRAKENS_GRASP_TENTACLE_SLOWNESS_REFRESH_TICKS.get(); }

    public static double octopusBombHealth() {
        return OCTOPUS_BOMB_HEALTH.get();
    }

    public static void setOctopusBombHealth(double value) { OCTOPUS_BOMB_HEALTH.set(value); }

    public static double octopusBombAttackDamage() {
        return OCTOPUS_BOMB_ATTACK_DAMAGE.get();
    }

    public static void setOctopusBombAttackDamage(double value) { OCTOPUS_BOMB_ATTACK_DAMAGE.set(value); }

    public static double brutalflyHealth() {
        return BRUTALFLY_HEALTH.get();
    }

    public static double brutalflySwipeDamage() {
        return BRUTALFLY_SWIPE_DAMAGE.get();
    }

    public static double brutalflySpitDamage() {
        return BRUTALFLY_SPIT_DAMAGE.get();
    }

    public static double mantisHealth() {
        return MANTIS_HEALTH.get();
    }

    public static double mantisAttackDamage() {
        return MANTIS_ATTACK_DAMAGE.get();
    }

    public static double mantisMovementSpeed() {
        return MANTIS_MOVEMENT_SPEED.get();
    }

    public static double mantisFlyingSpeed() {
        return MANTIS_FLYING_SPEED.get();
    }

    public static boolean mantisIgnoreLightLevel() {
        return MANTIS_IGNORE_LIGHT_LEVEL.get();
    }

    public static void setMantisIgnoreLightLevel(boolean value) {
        MANTIS_IGNORE_LIGHT_LEVEL.set(value);
    }

    public static double alphaMantisHealth() {
        return ALPHA_MANTIS_HEALTH.get();
    }

    public static double alphaMantisAttackDamage() {
        return ALPHA_MANTIS_ATTACK_DAMAGE.get();
    }

    public static double alphaMantisMovementSpeed() {
        return ALPHA_MANTIS_MOVEMENT_SPEED.get();
    }

    public static double alphaMantisFlyingSpeed() {
        return ALPHA_MANTIS_FLYING_SPEED.get();
    }

    public static int alphaMantisSummonIntervalTicks() {
        return ALPHA_MANTIS_SUMMON_INTERVAL_TICKS.get();
    }

    public static int alphaMantisMaxMinions() {
        return ALPHA_MANTIS_MAX_MINIONS.get();
    }

    public static double rollyPollyHealth() {
        return ROLLY_POLLY_HEALTH.get();
    }

    public static double rollyPollyMovementSpeed() {
        return ROLLY_POLLY_MOVEMENT_SPEED.get();
    }

    public static double rollyPollyRollSpeedMultiplier() {
        return ROLLY_POLLY_ROLL_SPEED_MULTIPLIER.get();
    }

    public static int rollyPollyTameChance() {
        return ROLLY_POLLY_TAME_CHANCE.get();
    }

    public static double rollyPollyBowlingDamage() {
        return ROLLY_POLLY_BOWLING_DAMAGE.get();
    }

    public static double rollyPollyBowlingKnockback() {
        return ROLLY_POLLY_BOWLING_KNOCKBACK.get();
    }

    public static double rollyPollyArmor() {
        return ROLLY_POLLY_ARMOR.get();
    }

    public static double rollyPollyRolledArmorBonus() {
        return ROLLY_POLLY_ROLLED_ARMOR_BONUS.get();
    }

    public static double waspHealth() {
        return WASP_HEALTH.get();
    }

    public static double waspAttackDamage() {
        return WASP_ATTACK_DAMAGE.get();
    }

    public static double waspMovementSpeed() {
        return WASP_MOVEMENT_SPEED.get();
    }

    public static void setWaspMovementSpeed(double value) {
        WASP_MOVEMENT_SPEED.set(value);
    }

    public static double bomberHealth() {
        return BOMBER_HEALTH.get();
    }

    public static double bomberAttackDamage() {
        return BOMBER_ATTACK_DAMAGE.get();
    }

    public static double bomberExplosionDamage() {
        return BOMBER_EXPLOSION_DAMAGE.get();
    }

    public static double bomberExplosionRadius() {
        return BOMBER_EXPLOSION_RADIUS.get();
    }

    public static boolean krakenSquidSpawnEnabled() {
        return KRAKEN_SQUID_SPAWN_ENABLED.get();
    }

    public static boolean krakenMassSpawnEnabled() {
        return KRAKEN_MASS_SPAWN_ENABLED.get();
    }

    public static boolean krakenRequireBadOmenToSummon() {
        return KRAKEN_REQUIRE_BAD_OMEN_TO_SUMMON.get();
    }

    public static boolean krakenRitualEnabled() {
        return KRAKEN_RITUAL_ENABLED.get();
    }

    public static int krakenRitualInkCost() {
        return KRAKEN_RITUAL_INK_COST.get();
    }

    public static double squidzookaCooldownSeconds() {
        return SQUIDZOOKA_COOLDOWN_SECONDS.get();
    }

    public static double squidzookaLaunchVelocity() {
        return SQUIDZOOKA_LAUNCH_VELOCITY.get();
    }

    public static double rpoLauncherCooldownSeconds() { return RPO_LAUNCHER_COOLDOWN_SECONDS.get(); }
    public static double rpoLauncherLaunchVelocity() { return RPO_LAUNCHER_LAUNCH_VELOCITY.get(); }
    public static double rpoLauncherExplosionDamage() { return RPO_LAUNCHER_EXPLOSION_DAMAGE.get(); }
    public static double rpoLauncherExplosionRadius() { return RPO_LAUNCHER_EXPLOSION_RADIUS.get(); }
    public static double anvilCannonCooldownSeconds() { return ANVIL_CANNON_COOLDOWN_SECONDS.get(); }
    public static double anvilCannonLaunchVelocity() { return ANVIL_CANNON_LAUNCH_VELOCITY.get(); }
    public static double anvilCannonImpactDamage() { return ANVIL_CANNON_IMPACT_DAMAGE.get(); }
    public static double anvilCannonImpactKnockback() { return ANVIL_CANNON_IMPACT_KNOCKBACK.get(); }
    public static double anvilCannonRecoilStrength() { return ANVIL_CANNON_RECOIL_STRENGTH.get(); }
    public static boolean anvilCannonDegradeOnImpact() { return ANVIL_CANNON_DEGRADE_ON_IMPACT.get(); }

    public static double sizeRayCooldownSeconds() {
        return SIZE_RAY_COOLDOWN_SECONDS.get();
    }

    public static boolean gravityGunEnabled() {
        return GRAVITY_GUN_ENABLED.get();
    }

    public static boolean gravityGunBlocksEnabled() {
        return GRAVITY_GUN_BLOCKS_ENABLED.get();
    }

    public static boolean gravityGunEntitiesEnabled() {
        return GRAVITY_GUN_ENTITIES_ENABLED.get();
    }

    public static double gravityGunRange() {
        return GRAVITY_GUN_RANGE.get();
    }

    public static double gravityGunThrowStrength() {
        return GRAVITY_GUN_THROW_STRENGTH.get();
    }

    public static double gravityGunBlastStrength() {
        return GRAVITY_GUN_BLAST_STRENGTH.get();
    }

    public static double gravityGunCooldownSeconds() {
        return GRAVITY_GUN_COOLDOWN_SECONDS.get();
    }

    public static double gravityGunMaxHoldDistance() {
        return GRAVITY_GUN_MAX_HOLD_DISTANCE.get();
    }

    public static double critterCageMaxCapturableWidth() {
        return CRITTER_CAGE_MAX_CAPTURABLE_WIDTH.get();
    }

    public static double critterCageMaxCapturableHeight() {
        return CRITTER_CAGE_MAX_CAPTURABLE_HEIGHT.get();
    }

    public static void setDisableInfinityBookPortalCreation(boolean value) {
        DISABLE_INFINITY_BOOK_PORTAL_CREATION.set(value);
    }

    public static void setEasterBunnyEnabled(boolean value) {
        EASTER_BUNNY_ENABLED.set(value);
    }

    public static void setEasterBunnyLayCooldownSeconds(int min, int max) {
        EASTER_BUNNY_MIN_LAY_COOLDOWN_SECONDS.set(Math.max(1, min));
        EASTER_BUNNY_MAX_LAY_COOLDOWN_SECONDS.set(Math.max(EASTER_BUNNY_MIN_LAY_COOLDOWN_SECONDS.get(), max));
    }

    public static void setRainbowAntsLeadToInfinityDimensions(boolean value) {
        RAINBOW_ANTS_LEAD_TO_INFINITY_DIMENSIONS.set(value);
    }

    public static void setRainbowAntInfinityEasterEggChance(double value) {
        RAINBOW_ANT_INFINITY_EASTER_EGG_CHANCE.set(value);
    }

    public static void setBrownAntRightClickDimension(boolean value) {
        BROWN_ANT_RIGHT_CLICK_DIMENSION.set(value);
    }

    public static void setRedAntRightClickDimension(boolean value) {
        RED_ANT_RIGHT_CLICK_DIMENSION.set(value);
    }

    public static void setRainbowAntRightClickDimension(boolean value) {
        RAINBOW_ANT_RIGHT_CLICK_DIMENSION.set(value);
    }

    public static void setTermiteRightClickDimension(boolean value) {
        TERMITE_RIGHT_CLICK_DIMENSION.set(value);
    }

    public static void setPermanentPortalsEnabled(boolean value) {
        PERMANENT_PORTALS_ENABLED.set(value);
    }

    public static void setPermanentPortalsFlintAndSteelEnabled(boolean value) {
        PERMANENT_PORTALS_FLINT_AND_STEEL_ENABLED.set(value);
    }

    public static void setElythiaPortalEnabled(boolean value) {
        ELYTHIA_PORTAL_ENABLED.set(value);
    }

    public static void setThoraxisPortalEnabled(boolean value) {
        THORAXIS_PORTAL_ENABLED.set(value);
    }

    public static void setCavarynPortalEnabled(boolean value) {
        CAVARYN_PORTAL_ENABLED.set(value);
    }

    public static void setPortalGunCanFireThroughGlass(boolean value) {
        PORTAL_GUN_CAN_FIRE_THROUGH_GLASS.set(value);
    }

    public static void setPortalGunCanFireThroughLiquid(boolean value) {
        PORTAL_GUN_CAN_FIRE_THROUGH_LIQUID.set(value);
    }

    public static void setPortalGunCanPortalsResizeWhenCreated(boolean value) {
        PORTAL_GUN_CAN_PORTALS_RESIZE_WHEN_CREATED.set(value);
    }

    public static void setPortalGunCanPortalProjectilesChunkload(boolean value) {
        PORTAL_GUN_CAN_PORTAL_PROJECTILES_CHUNKLOAD.set(value);
    }

    public static void setPortalGunCanPortalsChunkload(boolean value) {
        PORTAL_GUN_CAN_PORTALS_CHUNKLOAD.set(value);
    }

    public static void setPortalGunSeeThroughPortals(boolean value) {
        PORTAL_GUN_SEE_THROUGH_PORTALS.set(value);
    }

    public static void setPortalGunFancyPortals(boolean value) {
        PORTAL_GUN_FANCY_PORTALS.set(value);
    }

    public static void setPortalGunMaxShootDistance(int value) {
        PORTAL_GUN_MAX_SHOOT_DISTANCE.set(value);
    }

    public static void setPortalGunMaxLiveViews(int value) {
        PORTAL_GUN_MAX_LIVE_VIEWS.set(value);
    }

    public static void setPortalGunMinFloorExitSpeed(double value) {
        PORTAL_GUN_MIN_FLOOR_EXIT_SPEED.set(value);
    }

    public static void setPortalGunMoonPullsBlocks(boolean value) {
        PORTAL_GUN_MOON_PULLS_BLOCKS.set(value);
    }

    public static void setPortalGunMoonPortalSeconds(int value) {
        PORTAL_GUN_MOON_PORTAL_SECONDS.set(value);
    }

    public static void setPortalGunMoonBlockCap(int value) {
        PORTAL_GUN_MOON_BLOCK_CAP.set(value);
    }

    public static void setPortalGunMaxExitSpeed(double value) {
        PORTAL_GUN_MAX_EXIT_SPEED.set(value);
    }

    public static boolean permanentPortalsEnabled() { return PERMANENT_PORTALS_ENABLED.get(); }
    public static boolean permanentPortalsFlintAndSteelEnabled() { return PERMANENT_PORTALS_FLINT_AND_STEEL_ENABLED.get(); }
    public static boolean elythiaPortalEnabled() { return ELYTHIA_PORTAL_ENABLED.get(); }
    public static boolean thoraxisPortalEnabled() { return THORAXIS_PORTAL_ENABLED.get(); }
    public static boolean cavarynPortalEnabled() { return CAVARYN_PORTAL_ENABLED.get(); }
    public static boolean portalGunCanFireThroughGlass() { return PORTAL_GUN_CAN_FIRE_THROUGH_GLASS.get(); }
    public static boolean portalGunCanFireThroughLiquid() { return PORTAL_GUN_CAN_FIRE_THROUGH_LIQUID.get(); }
    public static boolean portalGunCanPortalsResizeWhenCreated() { return PORTAL_GUN_CAN_PORTALS_RESIZE_WHEN_CREATED.get(); }
    public static boolean portalGunCanPortalProjectilesChunkload() { return PORTAL_GUN_CAN_PORTAL_PROJECTILES_CHUNKLOAD.get(); }
    public static boolean portalGunCanPortalsChunkload() { return PORTAL_GUN_CAN_PORTALS_CHUNKLOAD.get(); }
    public static boolean portalGunSeeThroughPortals() { return PORTAL_GUN_SEE_THROUGH_PORTALS.get(); }
    public static boolean portalGunFancyPortals() { return PORTAL_GUN_FANCY_PORTALS.get(); }
    public static int portalGunMaxShootDistance() { return PORTAL_GUN_MAX_SHOOT_DISTANCE.get(); }
    public static double portalGunMinFloorExitSpeed() { return PORTAL_GUN_MIN_FLOOR_EXIT_SPEED.get(); }
    public static int portalGunMaxLiveViews() { return PORTAL_GUN_MAX_LIVE_VIEWS.get(); }
    public static double portalGunMaxExitSpeed() { return PORTAL_GUN_MAX_EXIT_SPEED.get(); }
    public static boolean portalGunMoonPullsBlocks() { return PORTAL_GUN_MOON_PULLS_BLOCKS.get(); }
    public static int portalGunMoonPortalSeconds() { return PORTAL_GUN_MOON_PORTAL_SECONDS.get(); }
    public static int portalGunMoonBlockCap() { return PORTAL_GUN_MOON_BLOCK_CAP.get(); }

    public static void setBrownAntRequiresReagent(boolean value) {
        BROWN_ANT_REQUIRES_REAGENT.set(value);
    }

    public static void setRedAntRequiresReagent(boolean value) {
        RED_ANT_REQUIRES_REAGENT.set(value);
    }

    public static void setRainbowAntRequiresReagent(boolean value) {
        RAINBOW_ANT_REQUIRES_REAGENT.set(value);
    }

    public static void setTermiteRequiresReagent(boolean value) {
        TERMITE_REQUIRES_REAGENT.set(value);
    }

    public static void setTermitesFearBlockLight(boolean value) {
        TERMITES_FEAR_BLOCK_LIGHT.set(value);
    }

    public static void setAntsStealFromChests(boolean value) {
        ANTS_STEAL_FROM_CHESTS.set(value);
    }

    public static void setDuplicatorTreeEnabled(boolean value) {
        DUPLICATOR_TREE_ENABLED.set(value);
    }

    public static void setFossilsEnabled(boolean value) {
        FOSSILS_ENABLED.set(value);
    }

    public static void setFossilEntityBlacklist(String value) {
        FOSSIL_ENTITY_BLACKLIST.set(value == null ? "" : value);
    }

    private static List<String> parseEntryList(String value) {
        List<String> entries = new ArrayList<>();
        for (String part : value.split(",")) {
            String entry = part.trim().toLowerCase(Locale.ROOT);
            if (!entry.isEmpty()) {
                entries.add(entry);
            }
        }
        return List.copyOf(entries);
    }

    public static void setGlowVinesUnderLeaves(boolean value) {
        GLOW_VINES_UNDER_LEAVES.set(value);
    }

    public static void setAntEndPoem(boolean value) {
        ANT_END_POEM.set(value);
    }

    public static void setSwingThroughGrassEnabled(boolean value) {
        SWING_THROUGH_GRASS_ENABLED.set(value);
    }

    public static void setFabricKeybindingConflictFixEnabled(boolean value) {
        FABRIC_KEYBINDING_CONFLICT_FIX_ENABLED.set(value);
    }

    public static void setExperimentalSettingsPopupDisabled(boolean value) {
        EXPERIMENTAL_SETTINGS_POPUP_DISABLED.set(value);
    }

    public static void setSizeChangingRaysEnabled(boolean value) {
        SIZE_CHANGING_RAYS_ENABLED.set(value);
    }

    public static void setSizeRayMinScale(double value) {
        SIZE_RAY_MIN_SCALE.set(value);
    }

    public static void setSizeRayMaxScale(double value) {
        SIZE_RAY_MAX_SCALE.set(value);
    }

    public static void setSizeRayDeltaPerHit(double value) {
        SIZE_RAY_DELTA_PER_HIT.set(value);
    }

    public static void setTemporalTunerMinRate(double value) {
        TEMPORAL_TUNER_MIN_RATE.set(value);
    }

    public static void setTemporalTunerMaxRate(double value) {
        TEMPORAL_TUNER_MAX_RATE.set(value);
    }

    public static void setShrinkingPotionDelta(double value) {
        SHRINKING_POTION_DELTA.set(value);
    }

    public static void setGrowthPotionDelta(double value) {
        GROWTH_POTION_DELTA.set(value);
    }

    public static void setAntDanceRadius(double value) {
        ANT_DANCE_RADIUS.set(value);
    }

    public static void setBrownAntHealth(double value) {
        BROWN_ANT_HEALTH.set(value);
    }

    public static void setRedAntHealth(double value) {
        RED_ANT_HEALTH.set(value);
    }

    public static void setRainbowAntHealth(double value) {
        RAINBOW_ANT_HEALTH.set(value);
    }

    public static void setTermiteHealth(double value) {
        TERMITE_HEALTH.set(value);
    }

    public static void setWaspHealth(double value) {
        WASP_HEALTH.set(value);
    }

    public static void setWaspAttackDamage(double value) {
        WASP_ATTACK_DAMAGE.set(value);
    }

    public static void setBomberHealth(double value) {
        BOMBER_HEALTH.set(value);
    }

    public static void setBomberAttackDamage(double value) {
        BOMBER_ATTACK_DAMAGE.set(value);
    }

    public static void setBomberExplosionDamage(double value) {
        BOMBER_EXPLOSION_DAMAGE.set(value);
    }

    public static void setBomberExplosionRadius(double value) {
        BOMBER_EXPLOSION_RADIUS.set(value);
    }

    public static void setRedAntAttackDamage(double value) {
        RED_ANT_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateSwordAttackDamage(double value) {
        ULTIMATE_SWORD_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimatePickaxeAttackDamage(double value) {
        ULTIMATE_PICKAXE_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateAxeAttackDamage(double value) {
        ULTIMATE_AXE_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateShovelAttackDamage(double value) {
        ULTIMATE_SHOVEL_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateHoeAttackDamage(double value) {
        ULTIMATE_HOE_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateBowAttackDamage(double value) {
        ULTIMATE_BOW_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateBowPlayerHeal(double value) {
        ULTIMATE_BOW_PLAYER_HEAL.set(value);
    }

    public static void setUltimateBowDrawSpeedMultiplier(double value) {
        ULTIMATE_BOW_DRAW_SPEED_MULTIPLIER.set(value);
    }

    public static void setUltimateBowComesEnchantedWithFlame(boolean value) {
        ULTIMATE_BOW_COMES_ENCHANTED_WITH_FLAME.set(value);
    }

    public static void setUltimateCrossbowAttackDamage(double value) {
        ULTIMATE_CROSSBOW_ATTACK_DAMAGE.set(value);
    }

    public static void setUltimateCrossbowChargeSpeedMultiplier(double value) {
        ULTIMATE_CROSSBOW_CHARGE_SPEED_MULTIPLIER.set(value);
    }

    public static void setUltimateMaceDamageMultiplier(double value) {
        ULTIMATE_MACE_DAMAGE_MULTIPLIER.set(value);
    }

    public static void setBattleAxeAttackDamage(double value) {
        BATTLE_AXE_ATTACK_DAMAGE.set(value);
    }

    public static void setBigBerthaAttackDamage(double value) {
        BIG_BERTHA_ATTACK_DAMAGE.set(value);
    }

    public static void setBigBerthaReachBonus(double value) {
        BIG_BERTHA_REACH_BONUS.set(value);
    }

    public static void setBigBerthaAttackSpeed(double value) {
        BIG_BERTHA_ATTACK_SPEED.set(value);
    }

    public static void setAttitudeAdjusterBaseDamage(double value) {
        ATTITUDE_ADJUSTER_BASE_DAMAGE.set(value);
    }

    public static void setAttitudeAdjusterBreaksBlocks(boolean value) {
        ATTITUDE_ADJUSTER_BREAKS_BLOCKS.set(value);
    }

    public static void setBigBerthaBasiliskCooldownSeconds(double value) {
        BIG_BERTHA_BASILISK_COOLDOWN_SECONDS.set(value);
    }

    public static void setBigBerthaLucidInvertedDurationSeconds(double value) {
        BIG_BERTHA_LUCID_INVERTED_DURATION_SECONDS.set(value);
    }

    public static void setBigBerthaLucidInvertedDamageBonusPercent(double value) {
        BIG_BERTHA_LUCID_INVERTED_DAMAGE_BONUS_PERCENT.set(value);
    }

    public static void setBigBerthaNoneModeDamageBonusPercent(double value) {
        BIG_BERTHA_NONE_MODE_DAMAGE_BONUS_PERCENT.set(value);
    }

    public static void setBigBerthaNightmareDamageBonusPercent(double value) {
        BIG_BERTHA_NIGHTMARE_DAMAGE_BONUS_PERCENT.set(value);
    }

    public static void setPotentNyxiteInvertedDurationSeconds(double value) {
        POTENT_NYXITE_INVERTED_DURATION_SECONDS.set(value);
    }

    public static void setUltimateToolEnchantability(int value) {
        ULTIMATE_TOOL_ENCHANTABILITY.set(value);
    }

    public static void setUltimateArmorEnchantability(int value) {
        ULTIMATE_ARMOR_ENCHANTABILITY.set(value);
    }

    public static void setUltimateBowEnchantability(int value) {
        ULTIMATE_BOW_ENCHANTABILITY.set(value);
    }

    public static void setUltimateCrossbowEnchantability(int value) {
        ULTIMATE_CROSSBOW_ENCHANTABILITY.set(value);
    }

    public static void setUltimateMaceEnchantability(int value) {
        ULTIMATE_MACE_ENCHANTABILITY.set(value);
    }

    public static void setUltimateToolsThreeByThreeEnabled(boolean value) {
        ULTIMATE_TOOLS_THREE_BY_THREE_ENABLED.set(value);
    }

    public static void setUltimateToolsVeinMiningEnabled(boolean value) {
        ULTIMATE_TOOLS_VEIN_MINING_ENABLED.set(value);
    }

    public static void setUltimateToolsVeinMiningMaxBlocks(int value) {
        ULTIMATE_TOOLS_VEIN_MINING_MAX_BLOCKS.set(value);
    }

    public static void setUltimateToolsTreeFellingMaxLogs(int value) {
        ULTIMATE_TOOLS_TREE_FELLING_MAX_LOGS.set(value);
    }

    public static void setUltimateArmorComesEnchanted(boolean value) {
        ULTIMATE_ARMOR_COMES_ENCHANTED.set(value);
    }

    public static void setUltimateHelmetArmorValue(int value) {
        ULTIMATE_HELMET_ARMOR_VALUE.set(value);
    }

    public static void setUltimateChestplateArmorValue(int value) {
        ULTIMATE_CHESTPLATE_ARMOR_VALUE.set(value);
    }

    public static void setUltimateLeggingsArmorValue(int value) {
        ULTIMATE_LEGGINGS_ARMOR_VALUE.set(value);
    }

    public static void setUltimateBootsArmorValue(int value) {
        ULTIMATE_BOOTS_ARMOR_VALUE.set(value);
    }

    public static void setUltimateHelmetArmorToughness(double value) {
        ULTIMATE_HELMET_ARMOR_TOUGHNESS.set(value);
    }

    public static void setUltimateChestplateArmorToughness(double value) {
        ULTIMATE_CHESTPLATE_ARMOR_TOUGHNESS.set(value);
    }

    public static void setUltimateLeggingsArmorToughness(double value) {
        ULTIMATE_LEGGINGS_ARMOR_TOUGHNESS.set(value);
    }

    public static void setUltimateBootsArmorToughness(double value) {
        ULTIMATE_BOOTS_ARMOR_TOUGHNESS.set(value);
    }

    public static void setBrownAntDestinationDimension(String value) {
        BROWN_ANT_DESTINATION_DIMENSION.set(value);
    }

    public static void setRedAntDestinationDimension(String value) {
        RED_ANT_DESTINATION_DIMENSION.set(value);
    }

    public static void setTermiteDestinationDimension(String value) {
        TERMITE_DESTINATION_DIMENSION.set(value);
    }

    public static void setRainbowAntNonInfinityFallbackDimension(String value) {
        RAINBOW_ANT_NON_INFINITY_FALLBACK_DIMENSION.set(value);
    }

    public static void setKrakenHealth(double value) {
        KRAKEN_HEALTH.set(value);
    }

    public static void setKrakenAttackDamage(double value) {
        KRAKEN_ATTACK_DAMAGE.set(value);
    }

    public static void setKrakensGraspAttackDamage(double value) { KRAKENS_GRASP_ATTACK_DAMAGE.set(value); }
    public static void setKrakensGraspAttackSpeed(double value) { KRAKENS_GRASP_ATTACK_SPEED.set(value); }
    public static void setKrakensGraspThrownDamage(double value) { KRAKENS_GRASP_THROWN_DAMAGE.set(value); }
    public static void setKrakensGraspLightningDamage(double value) { KRAKENS_GRASP_LIGHTNING_DAMAGE.set(value); }
    public static void setKrakensGraspInnateLoyalty(boolean value) { KRAKENS_GRASP_INNATE_LOYALTY.set(value); }
    public static void setKrakensGraspInnateLoyaltyLevel(int value) { KRAKENS_GRASP_INNATE_LOYALTY_LEVEL.set(value); }
    public static void setKrakensGraspTentacleDurationTicks(int value) { KRAKENS_GRASP_TENTACLE_DURATION_TICKS.set(value); }
    public static void setKrakensGraspTentacleRadius(double value) { KRAKENS_GRASP_TENTACLE_RADIUS.set(value); }
    public static void setKrakensGraspTentacleSlownessAmplifier(int value) { KRAKENS_GRASP_TENTACLE_SLOWNESS_AMPLIFIER.set(value); }
    public static void setKrakensGraspTentacleSlownessRefreshTicks(int value) { KRAKENS_GRASP_TENTACLE_SLOWNESS_REFRESH_TICKS.set(value); }

    public static void setBrutalflyHealth(double value) {
        BRUTALFLY_HEALTH.set(value);
    }

    public static void setBrutalflySwipeDamage(double value) {
        BRUTALFLY_SWIPE_DAMAGE.set(value);
    }

    public static void setBrutalflySpitDamage(double value) {
        BRUTALFLY_SPIT_DAMAGE.set(value);
    }

    public static void setMantisHealth(double value) {
        MANTIS_HEALTH.set(value);
    }

    public static void setMantisAttackDamage(double value) {
        MANTIS_ATTACK_DAMAGE.set(value);
    }

    public static void setMantisMovementSpeed(double value) {
        MANTIS_MOVEMENT_SPEED.set(value);
    }

    public static void setMantisFlyingSpeed(double value) {
        MANTIS_FLYING_SPEED.set(value);
    }

    public static void setAlphaMantisHealth(double value) {
        ALPHA_MANTIS_HEALTH.set(value);
    }

    public static void setAlphaMantisAttackDamage(double value) {
        ALPHA_MANTIS_ATTACK_DAMAGE.set(value);
    }

    public static void setAlphaMantisMovementSpeed(double value) {
        ALPHA_MANTIS_MOVEMENT_SPEED.set(value);
    }

    public static void setAlphaMantisFlyingSpeed(double value) {
        ALPHA_MANTIS_FLYING_SPEED.set(value);
    }

    public static void setAlphaMantisSummonIntervalTicks(int value) {
        ALPHA_MANTIS_SUMMON_INTERVAL_TICKS.set(value);
    }

    public static void setAlphaMantisMaxMinions(int value) {
        ALPHA_MANTIS_MAX_MINIONS.set(value);
    }

    public static void setRollyPollyHealth(double value) {
        ROLLY_POLLY_HEALTH.set(value);
    }

    public static void setRollyPollyMovementSpeed(double value) {
        ROLLY_POLLY_MOVEMENT_SPEED.set(value);
    }

    public static void setRollyPollyRollSpeedMultiplier(double value) {
        ROLLY_POLLY_ROLL_SPEED_MULTIPLIER.set(value);
    }

    public static void setRollyPollyTameChance(int value) {
        ROLLY_POLLY_TAME_CHANCE.set(value);
    }

    public static void setRollyPollyBowlingDamage(double value) {
        ROLLY_POLLY_BOWLING_DAMAGE.set(value);
    }

    public static void setRollyPollyBowlingKnockback(double value) {
        ROLLY_POLLY_BOWLING_KNOCKBACK.set(value);
    }

    public static void setRollyPollyArmor(double value) {
        ROLLY_POLLY_ARMOR.set(value);
    }

    public static void setRollyPollyRolledArmorBonus(double value) {
        ROLLY_POLLY_ROLLED_ARMOR_BONUS.set(value);
    }

    public static void setKrakenSquidSpawnEnabled(boolean value) {
        KRAKEN_SQUID_SPAWN_ENABLED.set(value);
    }

    public static void setKrakenMassSpawnEnabled(boolean value) {
        KRAKEN_MASS_SPAWN_ENABLED.set(value);
    }

    public static void setKrakenRequireBadOmenToSummon(boolean value) {
        KRAKEN_REQUIRE_BAD_OMEN_TO_SUMMON.set(value);
    }

    public static void setKrakenRitualEnabled(boolean value) {
        KRAKEN_RITUAL_ENABLED.set(value);
    }

    public static void setKrakenRitualInkCost(int value) {
        KRAKEN_RITUAL_INK_COST.set(value);
    }

    public static void setSquidzookaCooldownSeconds(double value) {
        SQUIDZOOKA_COOLDOWN_SECONDS.set(value);
    }

    public static void setSquidzookaLaunchVelocity(double value) {
        SQUIDZOOKA_LAUNCH_VELOCITY.set(value);
    }

    public static void setRpoLauncherCooldownSeconds(double value) { RPO_LAUNCHER_COOLDOWN_SECONDS.set(value); }
    public static void setRpoLauncherLaunchVelocity(double value) { RPO_LAUNCHER_LAUNCH_VELOCITY.set(value); }
    public static void setRpoLauncherExplosionDamage(double value) { RPO_LAUNCHER_EXPLOSION_DAMAGE.set(value); }
    public static void setRpoLauncherExplosionRadius(double value) { RPO_LAUNCHER_EXPLOSION_RADIUS.set(value); }
    public static void setAnvilCannonCooldownSeconds(double value) { ANVIL_CANNON_COOLDOWN_SECONDS.set(value); }
    public static void setAnvilCannonLaunchVelocity(double value) { ANVIL_CANNON_LAUNCH_VELOCITY.set(value); }
    public static void setAnvilCannonImpactDamage(double value) { ANVIL_CANNON_IMPACT_DAMAGE.set(value); }
    public static void setAnvilCannonImpactKnockback(double value) { ANVIL_CANNON_IMPACT_KNOCKBACK.set(value); }
    public static void setAnvilCannonRecoilStrength(double value) { ANVIL_CANNON_RECOIL_STRENGTH.set(value); }
    public static void setAnvilCannonDegradeOnImpact(boolean value) { ANVIL_CANNON_DEGRADE_ON_IMPACT.set(value); }

    public static void setSizeRayCooldownSeconds(double value) {
        SIZE_RAY_COOLDOWN_SECONDS.set(value);
    }

    public static void setGravityGunEnabled(boolean value) {
        GRAVITY_GUN_ENABLED.set(value);
    }

    public static void setGravityGunBlocksEnabled(boolean value) {
        GRAVITY_GUN_BLOCKS_ENABLED.set(value);
    }

    public static void setGravityGunEntitiesEnabled(boolean value) {
        GRAVITY_GUN_ENTITIES_ENABLED.set(value);
    }

    public static void setGravityGunRange(double value) {
        GRAVITY_GUN_RANGE.set(value);
    }

    public static void setGravityGunThrowStrength(double value) {
        GRAVITY_GUN_THROW_STRENGTH.set(value);
    }

    public static void setGravityGunBlastStrength(double value) {
        GRAVITY_GUN_BLAST_STRENGTH.set(value);
    }

    public static void setGravityGunCooldownSeconds(double value) {
        GRAVITY_GUN_COOLDOWN_SECONDS.set(value);
    }

    public static void setGravityGunMaxHoldDistance(double value) {
        GRAVITY_GUN_MAX_HOLD_DISTANCE.set(value);
    }

    public static void setCritterCageMaxCapturableWidth(double value) {
        CRITTER_CAGE_MAX_CAPTURABLE_WIDTH.set(value);
    }

    public static void setCritterCageMaxCapturableHeight(double value) {
        CRITTER_CAGE_MAX_CAPTURABLE_HEIGHT.set(value);
    }

    public static double lucidAttackRange() {
        return LUCID_ATTACK_RANGE.get();
    }

    public static void setLucidAttackRange(double value) {
        LUCID_ATTACK_RANGE.set(value);
    }

    public static double lucidPearlInvertedDurationSeconds() {
        return LUCID_PEARL_INVERTED_DURATION_SECONDS.get();
    }

    public static void setLucidPearlInvertedDurationSeconds(double value) {
        LUCID_PEARL_INVERTED_DURATION_SECONDS.set(value);
    }

    public static int corneaEarNightVisionSeconds() {
        return CORNEA_EAR_NIGHT_VISION_SECONDS.get();
    }

    public static void setCorneaEarNightVisionSeconds(int value) {
        CORNEA_EAR_NIGHT_VISION_SECONDS.set(value);
    }

    public static boolean americanizingEnabled() {
        return AMERICANIZING_ENABLED.get();
    }

    public static void setAmericanizingEnabled(boolean value) {
        AMERICANIZING_ENABLED.set(value);
    }

    public static int americanBonusNutrition() {
        return AMERICAN_BONUS_NUTRITION.get();
    }

    public static void setAmericanBonusNutrition(int value) {
        AMERICAN_BONUS_NUTRITION.set(value);
    }

    public static double americanBonusSaturation() {
        return AMERICAN_BONUS_SATURATION.get();
    }

    public static void setAmericanBonusSaturation(double value) {
        AMERICAN_BONUS_SATURATION.set(value);
    }

    public static int americanRegenerationDurationTicks() {
        return AMERICAN_REGENERATION_DURATION_TICKS.get();
    }

    public static void setAmericanRegenerationDurationTicks(int value) {
        AMERICAN_REGENERATION_DURATION_TICKS.set(value);
    }

    public static int americanRegenerationAmplifier() {
        return AMERICAN_REGENERATION_AMPLIFIER.get();
    }

    public static void setAmericanRegenerationAmplifier(int value) {
        AMERICAN_REGENERATION_AMPLIFIER.set(value);
    }

    public static boolean entitySpecificFireOverlayEnabled() {
        return ENTITY_SPECIFIC_FIRE_OVERLAY_ENABLED.get();
    }

    public static void setEntitySpecificFireOverlayEnabled(boolean value) {
        ENTITY_SPECIFIC_FIRE_OVERLAY_ENABLED.set(value);
    }

    public static double giantLilyPadLaunchDistance() {
        return GIANT_LILY_PAD_LAUNCH_DISTANCE.get();
    }

    public static void setGiantLilyPadLaunchDistance(double value) {
        GIANT_LILY_PAD_LAUNCH_DISTANCE.set(value);
    }

    public static boolean ichorWitherEnabled() {
        return ICHOR_WITHER_ENABLED.get();
    }

    public static void setIchorWitherEnabled(boolean value) {
        ICHOR_WITHER_ENABLED.set(value);
    }

    public static int nightmareHelmetArmorValue() { return NIGHTMARE_HELMET_ARMOR_VALUE.get(); }
    public static void setNightmareHelmetArmorValue(int v) { NIGHTMARE_HELMET_ARMOR_VALUE.set(v); }

    public static int nightmareChestplateArmorValue() { return NIGHTMARE_CHESTPLATE_ARMOR_VALUE.get(); }
    public static void setNightmareChestplateArmorValue(int v) { NIGHTMARE_CHESTPLATE_ARMOR_VALUE.set(v); }

    public static int nightmareLeggingsArmorValue() { return NIGHTMARE_LEGGINGS_ARMOR_VALUE.get(); }
    public static void setNightmareLeggingsArmorValue(int v) { NIGHTMARE_LEGGINGS_ARMOR_VALUE.set(v); }

    public static int nightmareBootsArmorValue() { return NIGHTMARE_BOOTS_ARMOR_VALUE.get(); }
    public static void setNightmareBootsArmorValue(int v) { NIGHTMARE_BOOTS_ARMOR_VALUE.set(v); }

    public static double nightmareHelmetArmorToughness() { return NIGHTMARE_HELMET_ARMOR_TOUGHNESS.get(); }
    public static void setNightmareHelmetArmorToughness(double v) { NIGHTMARE_HELMET_ARMOR_TOUGHNESS.set(v); }

    public static double nightmareChestplateArmorToughness() { return NIGHTMARE_CHESTPLATE_ARMOR_TOUGHNESS.get(); }
    public static void setNightmareChestplateArmorToughness(double v) { NIGHTMARE_CHESTPLATE_ARMOR_TOUGHNESS.set(v); }

    public static double nightmareLeggingsArmorToughness() { return NIGHTMARE_LEGGINGS_ARMOR_TOUGHNESS.get(); }
    public static void setNightmareLeggingsArmorToughness(double v) { NIGHTMARE_LEGGINGS_ARMOR_TOUGHNESS.set(v); }

    public static double nightmareBootsArmorToughness() { return NIGHTMARE_BOOTS_ARMOR_TOUGHNESS.get(); }
    public static void setNightmareBootsArmorToughness(double v) { NIGHTMARE_BOOTS_ARMOR_TOUGHNESS.set(v); }

    public static void setMogglesVisionRadius(double v) { MOGGLES_VISION_RADIUS.set(v); }
    public static double mogglesVisionRadius() { return MOGGLES_VISION_RADIUS.get(); }

    public static double nightmareHelmetDoubleDamageChance() { return NIGHTMARE_HELMET_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setNightmareHelmetDoubleDamageChance(double v) { NIGHTMARE_HELMET_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double nightmareChestplateDoubleDamageChance() { return NIGHTMARE_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setNightmareChestplateDoubleDamageChance(double v) { NIGHTMARE_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double nightmareLeggingsDoubleDamageChance() { return NIGHTMARE_LEGGINGS_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setNightmareLeggingsDoubleDamageChance(double v) { NIGHTMARE_LEGGINGS_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double nightmareBootsDoubleDamageChance() { return NIGHTMARE_BOOTS_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setNightmareBootsDoubleDamageChance(double v) { NIGHTMARE_BOOTS_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static boolean royalArmorComesEnchanted() { return ROYAL_ARMOR_COMES_ENCHANTED.get(); }
    public static void setRoyalArmorComesEnchanted(boolean v) { ROYAL_ARMOR_COMES_ENCHANTED.set(v); }

    public static int royalArmorProtectionLevel() { return ROYAL_ARMOR_PROTECTION_LEVEL.get(); }
    public static void setRoyalArmorProtectionLevel(int v) { ROYAL_ARMOR_PROTECTION_LEVEL.set(v); }

    public static int royalArmorEnchantability() { return ROYAL_ARMOR_ENCHANTABILITY.get(); }
    public static void setRoyalArmorEnchantability(int v) { ROYAL_ARMOR_ENCHANTABILITY.set(v); }

    public static int royalArmorDurabilityMultiplier() { return ROYAL_ARMOR_DURABILITY_MULTIPLIER.get(); }
    public static void setRoyalArmorDurabilityMultiplier(int v) { ROYAL_ARMOR_DURABILITY_MULTIPLIER.set(v); }

    public static int royalGuardianHelmetArmorValue() { return ROYAL_GUARDIAN_HELMET_ARMOR_VALUE.get(); }
    public static void setRoyalGuardianHelmetArmorValue(int v) { ROYAL_GUARDIAN_HELMET_ARMOR_VALUE.set(v); }

    public static int royalGuardianChestplateArmorValue() { return ROYAL_GUARDIAN_CHESTPLATE_ARMOR_VALUE.get(); }
    public static void setRoyalGuardianChestplateArmorValue(int v) { ROYAL_GUARDIAN_CHESTPLATE_ARMOR_VALUE.set(v); }

    public static int royalGuardianLeggingsArmorValue() { return ROYAL_GUARDIAN_LEGGINGS_ARMOR_VALUE.get(); }
    public static void setRoyalGuardianLeggingsArmorValue(int v) { ROYAL_GUARDIAN_LEGGINGS_ARMOR_VALUE.set(v); }

    public static int royalGuardianBootsArmorValue() { return ROYAL_GUARDIAN_BOOTS_ARMOR_VALUE.get(); }
    public static void setRoyalGuardianBootsArmorValue(int v) { ROYAL_GUARDIAN_BOOTS_ARMOR_VALUE.set(v); }

    public static double royalGuardianArmorToughness() { return ROYAL_GUARDIAN_ARMOR_TOUGHNESS.get(); }
    public static void setRoyalGuardianArmorToughness(double v) { ROYAL_GUARDIAN_ARMOR_TOUGHNESS.set(v); }

    public static double royalGuardianArmorKnockbackResistance() { return ROYAL_GUARDIAN_ARMOR_KNOCKBACK_RESISTANCE.get(); }
    public static void setRoyalGuardianArmorKnockbackResistance(double v) { ROYAL_GUARDIAN_ARMOR_KNOCKBACK_RESISTANCE.set(v); }

    public static double royalGuardianHelmetJudgmentBonus() { return ROYAL_GUARDIAN_HELMET_JUDGMENT_BONUS.get(); }
    public static void setRoyalGuardianHelmetJudgmentBonus(double v) { ROYAL_GUARDIAN_HELMET_JUDGMENT_BONUS.set(v); }
    public static double royalGuardianChestplateJudgmentBonus() { return ROYAL_GUARDIAN_CHESTPLATE_JUDGMENT_BONUS.get(); }
    public static void setRoyalGuardianChestplateJudgmentBonus(double v) { ROYAL_GUARDIAN_CHESTPLATE_JUDGMENT_BONUS.set(v); }
    public static double royalGuardianLeggingsJudgmentBonus() { return ROYAL_GUARDIAN_LEGGINGS_JUDGMENT_BONUS.get(); }
    public static void setRoyalGuardianLeggingsJudgmentBonus(double v) { ROYAL_GUARDIAN_LEGGINGS_JUDGMENT_BONUS.set(v); }
    public static double royalGuardianBootsJudgmentBonus() { return ROYAL_GUARDIAN_BOOTS_JUDGMENT_BONUS.get(); }
    public static void setRoyalGuardianBootsJudgmentBonus(double v) { ROYAL_GUARDIAN_BOOTS_JUDGMENT_BONUS.set(v); }
    public static int royalGuardianJudgmentDurationTicks() { return ROYAL_GUARDIAN_JUDGMENT_DURATION_TICKS.get(); }
    public static void setRoyalGuardianJudgmentDurationTicks(int v) { ROYAL_GUARDIAN_JUDGMENT_DURATION_TICKS.set(v); }

    public static int royalAssailantHelmetArmorValue() { return ROYAL_ASSAILANT_HELMET_ARMOR_VALUE.get(); }
    public static void setRoyalAssailantHelmetArmorValue(int v) { ROYAL_ASSAILANT_HELMET_ARMOR_VALUE.set(v); }

    public static int royalAssailantChestplateArmorValue() { return ROYAL_ASSAILANT_CHESTPLATE_ARMOR_VALUE.get(); }
    public static void setRoyalAssailantChestplateArmorValue(int v) { ROYAL_ASSAILANT_CHESTPLATE_ARMOR_VALUE.set(v); }

    public static int royalAssailantLeggingsArmorValue() { return ROYAL_ASSAILANT_LEGGINGS_ARMOR_VALUE.get(); }
    public static void setRoyalAssailantLeggingsArmorValue(int v) { ROYAL_ASSAILANT_LEGGINGS_ARMOR_VALUE.set(v); }

    public static int royalAssailantBootsArmorValue() { return ROYAL_ASSAILANT_BOOTS_ARMOR_VALUE.get(); }
    public static void setRoyalAssailantBootsArmorValue(int v) { ROYAL_ASSAILANT_BOOTS_ARMOR_VALUE.set(v); }

    public static double royalAssailantArmorToughness() { return ROYAL_ASSAILANT_ARMOR_TOUGHNESS.get(); }
    public static void setRoyalAssailantArmorToughness(double v) { ROYAL_ASSAILANT_ARMOR_TOUGHNESS.set(v); }

    public static double royalAssailantArmorKnockbackResistance() { return ROYAL_ASSAILANT_ARMOR_KNOCKBACK_RESISTANCE.get(); }
    public static void setRoyalAssailantArmorKnockbackResistance(double v) { ROYAL_ASSAILANT_ARMOR_KNOCKBACK_RESISTANCE.set(v); }

    public static double royalAssailantHelmetDoubleDamageChance() { return ROYAL_ASSAILANT_HELMET_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setRoyalAssailantHelmetDoubleDamageChance(double v) { ROYAL_ASSAILANT_HELMET_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double royalAssailantChestplateDoubleDamageChance() { return ROYAL_ASSAILANT_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setRoyalAssailantChestplateDoubleDamageChance(double v) { ROYAL_ASSAILANT_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double royalAssailantLeggingsDoubleDamageChance() { return ROYAL_ASSAILANT_LEGGINGS_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setRoyalAssailantLeggingsDoubleDamageChance(double v) { ROYAL_ASSAILANT_LEGGINGS_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double royalAssailantBootsDoubleDamageChance() { return ROYAL_ASSAILANT_BOOTS_DOUBLE_DAMAGE_CHANCE.get(); }
    public static void setRoyalAssailantBootsDoubleDamageChance(double v) { ROYAL_ASSAILANT_BOOTS_DOUBLE_DAMAGE_CHANCE.set(v); }

    public static double royalGuardianSwordAttackDamage() { return ROYAL_GUARDIAN_SWORD_ATTACK_DAMAGE.get(); }
    public static void setRoyalGuardianSwordAttackDamage(double v) { ROYAL_GUARDIAN_SWORD_ATTACK_DAMAGE.set(v); }
    public static double giantFryingPanAttackDamage() { return GIANT_FRYING_PAN_ATTACK_DAMAGE.get(); }
    public static void setGiantFryingPanAttackDamage(double v) { GIANT_FRYING_PAN_ATTACK_DAMAGE.set(v); }
    public static int giantFryingPanCookTimeTicks() { return GIANT_FRYING_PAN_COOK_TIME_TICKS.get(); }
    public static void setGiantFryingPanCookTimeTicks(int v) { GIANT_FRYING_PAN_COOK_TIME_TICKS.set(v); }

    public static double royalGuardianSwordAttackSpeed() { return ROYAL_GUARDIAN_SWORD_ATTACK_SPEED.get(); }
    public static void setRoyalGuardianSwordAttackSpeed(double v) { ROYAL_GUARDIAN_SWORD_ATTACK_SPEED.set(v); }

    public static int royalGuardianSwordElementalCooldownTicks() { return ROYAL_GUARDIAN_SWORD_ELEMENTAL_COOLDOWN_TICKS.get(); }
    public static void setRoyalGuardianSwordElementalCooldownTicks(int v) { ROYAL_GUARDIAN_SWORD_ELEMENTAL_COOLDOWN_TICKS.set(v); }
    public static double royalGuardianSwordFirePrimaryDamage() { return ROYAL_GUARDIAN_SWORD_FIRE_PRIMARY_DAMAGE.get(); }
    public static void setRoyalGuardianSwordFirePrimaryDamage(double v) { ROYAL_GUARDIAN_SWORD_FIRE_PRIMARY_DAMAGE.set(v); }
    public static double royalGuardianSwordFireSplashDamage() { return ROYAL_GUARDIAN_SWORD_FIRE_SPLASH_DAMAGE.get(); }
    public static void setRoyalGuardianSwordFireSplashDamage(double v) { ROYAL_GUARDIAN_SWORD_FIRE_SPLASH_DAMAGE.set(v); }
    public static double royalGuardianSwordFrostSpikeDamage() { return ROYAL_GUARDIAN_SWORD_FROST_SPIKE_DAMAGE.get(); }
    public static void setRoyalGuardianSwordFrostSpikeDamage(double v) { ROYAL_GUARDIAN_SWORD_FROST_SPIKE_DAMAGE.set(v); }
    public static double royalGuardianSwordStormPrimaryDamage() { return ROYAL_GUARDIAN_SWORD_STORM_PRIMARY_DAMAGE.get(); }
    public static void setRoyalGuardianSwordStormPrimaryDamage(double v) { ROYAL_GUARDIAN_SWORD_STORM_PRIMARY_DAMAGE.set(v); }
    public static double royalGuardianSwordStormJumpDamage() { return ROYAL_GUARDIAN_SWORD_STORM_JUMP_DAMAGE.get(); }
    public static void setRoyalGuardianSwordStormJumpDamage(double v) { ROYAL_GUARDIAN_SWORD_STORM_JUMP_DAMAGE.set(v); }
    public static int royalGuardianSwordStormMaxJumps() { return ROYAL_GUARDIAN_SWORD_STORM_MAX_JUMPS.get(); }
    public static void setRoyalGuardianSwordStormMaxJumps(int v) { ROYAL_GUARDIAN_SWORD_STORM_MAX_JUMPS.set(v); }
    public static double royalGuardianSwordStormJumpRange() { return ROYAL_GUARDIAN_SWORD_STORM_JUMP_RANGE.get(); }
    public static void setRoyalGuardianSwordStormJumpRange(double v) { ROYAL_GUARDIAN_SWORD_STORM_JUMP_RANGE.set(v); }

    public static double royalAssailantBattleAxeAttackDamage() { return ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_DAMAGE.get(); }
    public static void setRoyalAssailantBattleAxeAttackDamage(double v) { ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_DAMAGE.set(v); }

    public static double royalAssailantBattleAxeAttackSpeed() { return ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_SPEED.get(); }
    public static void setRoyalAssailantBattleAxeAttackSpeed(double v) { ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_SPEED.set(v); }

    public static double royalWeaponAttackReachBonus() { return ROYAL_WEAPON_ATTACK_REACH_BONUS.get(); }
    public static void setRoyalWeaponAttackReachBonus(double v) { ROYAL_WEAPON_ATTACK_REACH_BONUS.set(v); }

    public static double royalWeaponAttackKnockbackBonus() { return ROYAL_WEAPON_ATTACK_KNOCKBACK_BONUS.get(); }
    public static void setRoyalWeaponAttackKnockbackBonus(double v) { ROYAL_WEAPON_ATTACK_KNOCKBACK_BONUS.set(v); }

    public static int royalWeaponDurability() { return ROYAL_WEAPON_DURABILITY.get(); }
    public static void setRoyalWeaponDurability(int v) { ROYAL_WEAPON_DURABILITY.set(v); }

    public static int royalWeaponEnchantability() { return ROYAL_WEAPON_ENCHANTABILITY.get(); }
    public static void setRoyalWeaponEnchantability(int v) { ROYAL_WEAPON_ENCHANTABILITY.set(v); }

    public static int royalGuardianShieldDurability() { return ROYAL_GUARDIAN_SHIELD_DURABILITY.get(); }
    public static void setRoyalGuardianShieldDurability(int v) { ROYAL_GUARDIAN_SHIELD_DURABILITY.set(v); }

    public static double royalGuardianMusterRange() { return ROYAL_GUARDIAN_MUSTER_RANGE.get(); }
    public static void setRoyalGuardianMusterRange(double v) { ROYAL_GUARDIAN_MUSTER_RANGE.set(v); }
    public static int royalGuardianMusterDurationTicks() { return ROYAL_GUARDIAN_MUSTER_DURATION_TICKS.get(); }
    public static void setRoyalGuardianMusterDurationTicks(int v) { ROYAL_GUARDIAN_MUSTER_DURATION_TICKS.set(v); }
    public static int royalGuardianMusterCooldownTicks() { return ROYAL_GUARDIAN_MUSTER_COOLDOWN_TICKS.get(); }
    public static void setRoyalGuardianMusterCooldownTicks(int v) { ROYAL_GUARDIAN_MUSTER_COOLDOWN_TICKS.set(v); }
    public static int royalGuardianMusterMobCap() { return ROYAL_GUARDIAN_MUSTER_MOB_CAP.get(); }
    public static void setRoyalGuardianMusterMobCap(int v) { ROYAL_GUARDIAN_MUSTER_MOB_CAP.set(v); }
    public static double royalGuardianMusterDamageReduction() { return ROYAL_GUARDIAN_MUSTER_DAMAGE_REDUCTION.get(); }
    public static void setRoyalGuardianMusterDamageReduction(double v) { ROYAL_GUARDIAN_MUSTER_DAMAGE_REDUCTION.set(v); }
    public static double royalGuardianMusterAttackBonus() { return ROYAL_GUARDIAN_MUSTER_ATTACK_BONUS.get(); }
    public static void setRoyalGuardianMusterAttackBonus(double v) { ROYAL_GUARDIAN_MUSTER_ATTACK_BONUS.set(v); }
    public static double royalGuardianMusterSpeedBonus() { return ROYAL_GUARDIAN_MUSTER_SPEED_BONUS.get(); }
    public static void setRoyalGuardianMusterSpeedBonus(double v) { ROYAL_GUARDIAN_MUSTER_SPEED_BONUS.set(v); }
    public static double royalGuardianMusterPassiveDamageFloor() { return ROYAL_GUARDIAN_MUSTER_PASSIVE_DAMAGE_FLOOR.get(); }
    public static void setRoyalGuardianMusterPassiveDamageFloor(double v) { ROYAL_GUARDIAN_MUSTER_PASSIVE_DAMAGE_FLOOR.set(v); }
    public static double royalGuardianBoundaryRadius() { return ROYAL_GUARDIAN_BOUNDARY_RADIUS.get(); }
    public static void setRoyalGuardianBoundaryRadius(double v) { ROYAL_GUARDIAN_BOUNDARY_RADIUS.set(v); }
    public static int royalGuardianBoundaryDurationTicks() { return ROYAL_GUARDIAN_BOUNDARY_DURATION_TICKS.get(); }
    public static void setRoyalGuardianBoundaryDurationTicks(int v) { ROYAL_GUARDIAN_BOUNDARY_DURATION_TICKS.set(v); }
    public static int royalGuardianBoundaryCooldownTicks() { return ROYAL_GUARDIAN_BOUNDARY_COOLDOWN_TICKS.get(); }
    public static void setRoyalGuardianBoundaryCooldownTicks(int v) { ROYAL_GUARDIAN_BOUNDARY_COOLDOWN_TICKS.set(v); }
    public static int royalGuardianBoundaryStrengthAmplifier() { return ROYAL_GUARDIAN_BOUNDARY_STRENGTH_AMPLIFIER.get(); }
    public static void setRoyalGuardianBoundaryStrengthAmplifier(int v) { ROYAL_GUARDIAN_BOUNDARY_STRENGTH_AMPLIFIER.set(v); }
    public static int royalGuardianBoundaryArrestTicks() { return ROYAL_GUARDIAN_BOUNDARY_ARREST_TICKS.get(); }
    public static void setRoyalGuardianBoundaryArrestTicks(int v) { ROYAL_GUARDIAN_BOUNDARY_ARREST_TICKS.set(v); }
    public static int royalGuardianBoundaryDropTicks() { return ROYAL_GUARDIAN_BOUNDARY_DROP_TICKS.get(); }
    public static void setRoyalGuardianBoundaryDropTicks(int v) { ROYAL_GUARDIAN_BOUNDARY_DROP_TICKS.set(v); }
    public static int royalGuardianBoundaryProjectileCap() { return ROYAL_GUARDIAN_BOUNDARY_PROJECTILE_CAP.get(); }
    public static void setRoyalGuardianBoundaryProjectileCap(int v) { ROYAL_GUARDIAN_BOUNDARY_PROJECTILE_CAP.set(v); }

    public static double royalBoltDamage() { return ROYAL_BOLT_DAMAGE.get(); }
    public static void setRoyalBoltDamage(double v) { ROYAL_BOLT_DAMAGE.set(v); }

    public static int royalEggHatchChance() { return ROYAL_EGG_HATCH_CHANCE.get(); }
    public static void setRoyalEggHatchChance(int v) { ROYAL_EGG_HATCH_CHANCE.set(v); }

    public static double princeHealth() { return PRINCE_HEALTH.get(); }
    public static void setPrinceHealth(double v) { PRINCE_HEALTH.set(v); }
    public static double princeAttackDamage() { return PRINCE_ATTACK_DAMAGE.get(); }
    public static void setPrinceAttackDamage(double v) { PRINCE_ATTACK_DAMAGE.set(v); }
    public static double princeMovementSpeed() { return PRINCE_MOVEMENT_SPEED.get(); }
    public static void setPrinceMovementSpeed(double v) { PRINCE_MOVEMENT_SPEED.set(v); }
    public static double princeFlyingSpeed() { return PRINCE_FLYING_SPEED.get(); }
    public static void setPrinceFlyingSpeed(double v) { PRINCE_FLYING_SPEED.set(v); }
    public static double princeArmor() { return PRINCE_ARMOR.get(); }
    public static void setPrinceArmor(double v) { PRINCE_ARMOR.set(v); }
    public static double princeKnockbackResistance() { return PRINCE_KNOCKBACK_RESISTANCE.get(); }
    public static void setPrinceKnockbackResistance(double v) { PRINCE_KNOCKBACK_RESISTANCE.set(v); }
    public static double princeFollowRange() { return PRINCE_FOLLOW_RANGE.get(); }
    public static void setPrinceFollowRange(double v) { PRINCE_FOLLOW_RANGE.set(v); }

    public static double princessHealth() { return PRINCESS_HEALTH.get(); }
    public static void setPrincessHealth(double v) { PRINCESS_HEALTH.set(v); }
    public static double princessAttackDamage() { return PRINCESS_ATTACK_DAMAGE.get(); }
    public static void setPrincessAttackDamage(double v) { PRINCESS_ATTACK_DAMAGE.set(v); }
    public static double princessMovementSpeed() { return PRINCESS_MOVEMENT_SPEED.get(); }
    public static void setPrincessMovementSpeed(double v) { PRINCESS_MOVEMENT_SPEED.set(v); }
    public static double princessFlyingSpeed() { return PRINCESS_FLYING_SPEED.get(); }
    public static void setPrincessFlyingSpeed(double v) { PRINCESS_FLYING_SPEED.set(v); }
    public static double princessArmor() { return PRINCESS_ARMOR.get(); }
    public static void setPrincessArmor(double v) { PRINCESS_ARMOR.set(v); }
    public static double princessKnockbackResistance() { return PRINCESS_KNOCKBACK_RESISTANCE.get(); }
    public static void setPrincessKnockbackResistance(double v) { PRINCESS_KNOCKBACK_RESISTANCE.set(v); }
    public static double princessFollowRange() { return PRINCESS_FOLLOW_RANGE.get(); }
    public static void setPrincessFollowRange(double v) { PRINCESS_FOLLOW_RANGE.set(v); }

    public static double kingHealth() { return KING_HEALTH.get(); }
    public static void setKingHealth(double v) { KING_HEALTH.set(v); }

    public static double queenHealth() { return QUEEN_HEALTH.get(); }
    public static void setQueenHealth(double v) { QUEEN_HEALTH.set(v); }

    public static double kingAttackDamage() { return KING_ATTACK_DAMAGE.get(); }
    public static void setKingAttackDamage(double v) { KING_ATTACK_DAMAGE.set(v); }

    public static double queenAttackDamage() { return QUEEN_ATTACK_DAMAGE.get(); }
    public static void setQueenAttackDamage(double v) { QUEEN_ATTACK_DAMAGE.set(v); }
    public static double royalBossSoundVolume() { return ROYAL_BOSS_SOUND_VOLUME.get(); }
    public static void setRoyalBossSoundVolume(double v) { ROYAL_BOSS_SOUND_VOLUME.set(v); }
    public static double queenBlackHoleRadius() { return QUEEN_BLACK_HOLE_RADIUS.get(); }
    public static void setQueenBlackHoleRadius(double v) { QUEEN_BLACK_HOLE_RADIUS.set(v); }
    public static int queenBlackHoleActiveTicks() { return QUEEN_BLACK_HOLE_ACTIVE_TICKS.get(); }
    public static void setQueenBlackHoleActiveTicks(int v) { QUEEN_BLACK_HOLE_ACTIVE_TICKS.set(v); }
    public static double queenBlackHolePullStrength() { return QUEEN_BLACK_HOLE_PULL_STRENGTH.get(); }
    public static void setQueenBlackHolePullStrength(double v) { QUEEN_BLACK_HOLE_PULL_STRENGTH.set(v); }
    public static int queenBlackHoleBlockSuctionCap() { return QUEEN_BLACK_HOLE_BLOCK_SUCTION_CAP.get(); }
    public static void setQueenBlackHoleBlockSuctionCap(int v) { QUEEN_BLACK_HOLE_BLOCK_SUCTION_CAP.set(v); }
    public static double axeBlackHoleRadius() { return AXE_BLACK_HOLE_RADIUS.get(); }
    public static void setAxeBlackHoleRadius(double v) { AXE_BLACK_HOLE_RADIUS.set(v); }
    public static int axeBlackHoleActiveTicks() { return AXE_BLACK_HOLE_ACTIVE_TICKS.get(); }
    public static void setAxeBlackHoleActiveTicks(int v) { AXE_BLACK_HOLE_ACTIVE_TICKS.set(v); }
    public static double axeBlackHolePullStrength() { return AXE_BLACK_HOLE_PULL_STRENGTH.get(); }
    public static void setAxeBlackHolePullStrength(double v) { AXE_BLACK_HOLE_PULL_STRENGTH.set(v); }
    public static int axeBlackHoleBlockSuctionCap() { return AXE_BLACK_HOLE_BLOCK_SUCTION_CAP.get(); }
    public static void setAxeBlackHoleBlockSuctionCap(int v) { AXE_BLACK_HOLE_BLOCK_SUCTION_CAP.set(v); }
    public static double kingFireballDamage() { return KING_FIREBALL_DAMAGE.get(); }
    public static void setKingFireballDamage(double v) { KING_FIREBALL_DAMAGE.set(v); }
    public static double kingFireballRadius() { return KING_FIREBALL_RADIUS.get(); }
    public static void setKingFireballRadius(double v) { KING_FIREBALL_RADIUS.set(v); }
    public static int kingFireballCooldownTicks() { return KING_FIREBALL_COOLDOWN_TICKS.get(); }
    public static void setKingFireballCooldownTicks(int v) { KING_FIREBALL_COOLDOWN_TICKS.set(v); }
    public static double kingIceballDamage() { return KING_ICEBALL_DAMAGE.get(); }
    public static void setKingIceballDamage(double v) { KING_ICEBALL_DAMAGE.set(v); }
    public static double kingIceballRadius() { return KING_ICEBALL_RADIUS.get(); }
    public static void setKingIceballRadius(double v) { KING_ICEBALL_RADIUS.set(v); }
    public static int kingIceballCooldownTicks() { return KING_ICEBALL_COOLDOWN_TICKS.get(); }
    public static void setKingIceballCooldownTicks(int v) { KING_ICEBALL_COOLDOWN_TICKS.set(v); }
    public static double kingIceSpikeDamage() { return KING_ICE_SPIKE_DAMAGE.get(); }
    public static void setKingIceSpikeDamage(double v) { KING_ICE_SPIKE_DAMAGE.set(v); }
    public static int kingIceSpikeCooldownTicks() { return KING_ICE_SPIKE_COOLDOWN_TICKS.get(); }
    public static void setKingIceSpikeCooldownTicks(int v) { KING_ICE_SPIKE_COOLDOWN_TICKS.set(v); }
    public static int kingElementalTerrainCap() { return KING_ELEMENTAL_TERRAIN_CAP.get(); }
    public static void setKingElementalTerrainCap(int v) { KING_ELEMENTAL_TERRAIN_CAP.set(v); }

    public static double royalBossArmor() { return ROYAL_BOSS_ARMOR.get(); }
    public static void setRoyalBossArmor(double v) { ROYAL_BOSS_ARMOR.set(v); }
    public static double kingArmor() { return KING_ARMOR.get(); }
    public static void setKingArmor(double v) { KING_ARMOR.set(v); }

    public static double royalBossFollowRange() { return ROYAL_BOSS_FOLLOW_RANGE.get(); }
    public static void setRoyalBossFollowRange(double v) { ROYAL_BOSS_FOLLOW_RANGE.set(v); }

    public static double royalBossMovementSpeed() { return ROYAL_BOSS_MOVEMENT_SPEED.get(); }
    public static void setRoyalBossMovementSpeed(double v) { ROYAL_BOSS_MOVEMENT_SPEED.set(v); }

    public static double royalBossKnockbackResistance() { return ROYAL_BOSS_KNOCKBACK_RESISTANCE.get(); }
    public static void setRoyalBossKnockbackResistance(double v) { ROYAL_BOSS_KNOCKBACK_RESISTANCE.set(v); }

    public static double royalBossStepHeight() { return ROYAL_BOSS_STEP_HEIGHT.get(); }
    public static void setRoyalBossStepHeight(double v) { ROYAL_BOSS_STEP_HEIGHT.set(v); }

    public static double royalBossMaxSingleHitDamage() { return ROYAL_BOSS_MAX_SINGLE_HIT_DAMAGE.get(); }
    public static void setRoyalBossMaxSingleHitDamage(double v) { ROYAL_BOSS_MAX_SINGLE_HIT_DAMAGE.set(v); }

    public static double royalBossHitOverflowRate() { return ROYAL_BOSS_HIT_OVERFLOW_RATE.get(); }
    public static void setRoyalBossHitOverflowRate(double v) { ROYAL_BOSS_HIT_OVERFLOW_RATE.set(v); }

    public static double royalBossBiteReach() { return ROYAL_BOSS_BITE_REACH.get(); }
    public static void setRoyalBossBiteReach(double v) { ROYAL_BOSS_BITE_REACH.set(v); }

    public static double royalBossBiteDamageMultiplier() { return ROYAL_BOSS_BITE_DAMAGE_MULTIPLIER.get(); }
    public static void setRoyalBossBiteDamageMultiplier(double v) { ROYAL_BOSS_BITE_DAMAGE_MULTIPLIER.set(v); }

    public static int royalBossBiteCooldownTicks() { return ROYAL_BOSS_BITE_COOLDOWN_TICKS.get(); }
    public static void setRoyalBossBiteCooldownTicks(int v) { ROYAL_BOSS_BITE_COOLDOWN_TICKS.set(v); }
    public static boolean royalBossMultiplayerScalingEnabled() { return ROYAL_BOSS_MULTIPLAYER_SCALING_ENABLED.get(); }
    public static void setRoyalBossMultiplayerScalingEnabled(boolean v) { ROYAL_BOSS_MULTIPLAYER_SCALING_ENABLED.set(v); }
    public static int royalBossScalingMaxPlayers() { return ROYAL_BOSS_SCALING_MAX_PLAYERS.get(); }
    public static void setRoyalBossScalingMaxPlayers(int v) { ROYAL_BOSS_SCALING_MAX_PLAYERS.set(v); }
    public static double royalBossHealthPerAdditionalPlayer() { return ROYAL_BOSS_HEALTH_PER_ADDITIONAL_PLAYER.get(); }
    public static void setRoyalBossHealthPerAdditionalPlayer(double v) { ROYAL_BOSS_HEALTH_PER_ADDITIONAL_PLAYER.set(v); }
    public static double royalBossDamagePerAdditionalPlayer() { return ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER.get(); }
    public static void setRoyalBossDamagePerAdditionalPlayer(double v) { ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER.set(v); }
    public static double royalBoundaryRadius() { return ROYAL_BOUNDARY_RADIUS.get(); }
    public static void setRoyalBoundaryRadius(double v) { ROYAL_BOUNDARY_RADIUS.set(v); }
    public static double royalBoundaryWarningRadius() { return ROYAL_BOUNDARY_WARNING_RADIUS.get(); }
    public static void setRoyalBoundaryWarningRadius(double v) { ROYAL_BOUNDARY_WARNING_RADIUS.set(v); }
    public static int royalBoundaryGraceTicks() { return ROYAL_BOUNDARY_GRACE_TICKS.get(); }
    public static void setRoyalBoundaryGraceTicks(int v) { ROYAL_BOUNDARY_GRACE_TICKS.set(v); }

    public static double nightmareSwordBaseDamage() { return NIGHTMARE_SWORD_BASE_DAMAGE.get(); }
    public static void setNightmareSwordBaseDamage(double v) { NIGHTMARE_SWORD_BASE_DAMAGE.set(v); }

    public static double nightmareSwordScalingFactor() { return NIGHTMARE_SWORD_SCALING_FACTOR.get(); }
    public static void setNightmareSwordScalingFactor(double v) { NIGHTMARE_SWORD_SCALING_FACTOR.set(v); }

    public static boolean basiliskPetrifyingGazeEnabled() {
        return BASILISK_PETRIFYING_GAZE_ENABLED.get();
    }

    public static void setBasiliskPetrifyingGazeEnabled(boolean value) {
        BASILISK_PETRIFYING_GAZE_ENABLED.set(value);
    }

    public static int basiliskSpawnMaxLightLevel() {
        return BASILISK_SPAWN_MAX_LIGHT_LEVEL.get();
    }

    public static void setBasiliskSpawnMaxLightLevel(int value) {
        BASILISK_SPAWN_MAX_LIGHT_LEVEL.set(value);
    }

    public static double basiliskHealth() { return BASILISK_HEALTH.get(); }
    public static void setBasiliskHealth(double value) { BASILISK_HEALTH.set(value); }

    public static double basiliskAttackDamage() { return BASILISK_ATTACK_DAMAGE.get(); }
    public static void setBasiliskAttackDamage(double value) { BASILISK_ATTACK_DAMAGE.set(value); }

    public static double basiliskMovementSpeed() { return BASILISK_MOVEMENT_SPEED.get(); }
    public static void setBasiliskMovementSpeed(double value) { BASILISK_MOVEMENT_SPEED.set(value); }

    public static double basiliskArmor() { return BASILISK_ARMOR.get(); }
    public static void setBasiliskArmor(double value) { BASILISK_ARMOR.set(value); }

    public static double basiliskKnockbackResistance() { return BASILISK_KNOCKBACK_RESISTANCE.get(); }
    public static void setBasiliskKnockbackResistance(double value) { BASILISK_KNOCKBACK_RESISTANCE.set(value); }

    public static double basiliskFollowRange() { return BASILISK_FOLLOW_RANGE.get(); }
    public static void setBasiliskFollowRange(double value) { BASILISK_FOLLOW_RANGE.set(value); }

    public static int basiliskXpReward() { return BASILISK_XP_REWARD.get(); }
    public static void setBasiliskXpReward(int value) { BASILISK_XP_REWARD.set(value); }

    public static int basiliskAttackAnimTicks() { return BASILISK_ATTACK_ANIM_TICKS.get(); }
    public static void setBasiliskAttackAnimTicks(int value) { BASILISK_ATTACK_ANIM_TICKS.set(value); }

    public static int basiliskAttackDamageTick() { return BASILISK_ATTACK_DAMAGE_TICK.get(); }
    public static void setBasiliskAttackDamageTick(int value) { BASILISK_ATTACK_DAMAGE_TICK.set(value); }

    public static int basiliskHissCooldownTicks() { return BASILISK_HISS_COOLDOWN_TICKS.get(); }
    public static void setBasiliskHissCooldownTicks(int value) { BASILISK_HISS_COOLDOWN_TICKS.set(value); }

    public static double basiliskAttackReach() { return BASILISK_ATTACK_REACH.get(); }
    public static void setBasiliskAttackReach(double value) { BASILISK_ATTACK_REACH.set(value); }

    public static double basiliskGazeRange() { return BASILISK_GAZE_RANGE.get(); }
    public static void setBasiliskGazeRange(double value) { BASILISK_GAZE_RANGE.set(value); }

    public static double basiliskGazeDotThreshold() { return BASILISK_GAZE_DOT_THRESHOLD.get(); }
    public static void setBasiliskGazeDotThreshold(double value) { BASILISK_GAZE_DOT_THRESHOLD.set(value); }

    public static double basiliskGazeFacingThreshold() { return BASILISK_GAZE_FACING_THRESHOLD.get(); }
    public static void setBasiliskGazeFacingThreshold(double value) { BASILISK_GAZE_FACING_THRESHOLD.set(value); }

    public static int basiliskHissChargeTicks() { return BASILISK_HISS_CHARGE_TICKS.get(); }
    public static void setBasiliskHissChargeTicks(int value) { BASILISK_HISS_CHARGE_TICKS.set(value); }

    public static int basiliskPlayerParalyzeTicks() { return BASILISK_PLAYER_PARALYZE_TICKS.get(); }
    public static void setBasiliskPlayerParalyzeTicks(int value) { BASILISK_PLAYER_PARALYZE_TICKS.set(value); }

    public static int basiliskPreyPetrifyCooldownTicks() { return BASILISK_PREY_PETRIFY_COOLDOWN_TICKS.get(); }
    public static void setBasiliskPreyPetrifyCooldownTicks(int value) { BASILISK_PREY_PETRIFY_COOLDOWN_TICKS.set(value); }

    public static double basiliskPreyPetrifyRange() { return BASILISK_PREY_PETRIFY_RANGE.get(); }
    public static void setBasiliskPreyPetrifyRange(double value) { BASILISK_PREY_PETRIFY_RANGE.set(value); }

    public static int basiliskPreyPetrifyTicks() { return BASILISK_PREY_PETRIFY_TICKS.get(); }
    public static void setBasiliskPreyPetrifyTicks(int value) { BASILISK_PREY_PETRIFY_TICKS.set(value); }

    public static boolean diamondMinecartEnabled() { return DIAMOND_MINECART_ENABLED.get(); }
    public static void setDiamondMinecartEnabled(boolean v) { DIAMOND_MINECART_ENABLED.set(v); }

    public static boolean diamondMinecartPlacesRails() { return DIAMOND_MINECART_PLACES_RAILS.get(); }
    public static void setDiamondMinecartPlacesRails(boolean v) { DIAMOND_MINECART_PLACES_RAILS.set(v); }

    public static double diamondMinecartCruiseSpeed() { return DIAMOND_MINECART_CRUISE_SPEED.get(); }
    public static void setDiamondMinecartCruiseSpeed(double v) { DIAMOND_MINECART_CRUISE_SPEED.set(v); }

    public static double diamondMinecartMaxSpeed() { return DIAMOND_MINECART_MAX_SPEED.get(); }
    public static void setDiamondMinecartMaxSpeed(double v) { DIAMOND_MINECART_MAX_SPEED.set(v); }

    public static double diamondMinecartAcceleration() { return DIAMOND_MINECART_ACCELERATION.get(); }
    public static void setDiamondMinecartAcceleration(double v) { DIAMOND_MINECART_ACCELERATION.set(v); }

    public static double diamondMinecartDeceleration() { return DIAMOND_MINECART_DECELERATION.get(); }
    public static void setDiamondMinecartDeceleration(double v) { DIAMOND_MINECART_DECELERATION.set(v); }

    public static double diamondMinecartCoastDeceleration() { return DIAMOND_MINECART_COAST_DECELERATION.get(); }
    public static void setDiamondMinecartCoastDeceleration(double v) { DIAMOND_MINECART_COAST_DECELERATION.set(v); }

    public static boolean diamondMinecartMobDamageEnabled() { return DIAMOND_MINECART_MOB_DAMAGE_ENABLED.get(); }
    public static void setDiamondMinecartMobDamageEnabled(boolean v) { DIAMOND_MINECART_MOB_DAMAGE_ENABLED.set(v); }

    public static double diamondMinecartMaxMobDamage() { return DIAMOND_MINECART_MAX_MOB_DAMAGE.get(); }
    public static void setDiamondMinecartMaxMobDamage(double v) { DIAMOND_MINECART_MAX_MOB_DAMAGE.set(v); }

    public static double hoverboardMaxSpeed() { return HOVERBOARD_MAX_SPEED.get(); }
    public static void setHoverboardMaxSpeed(double value) { HOVERBOARD_MAX_SPEED.set(value); }

    public static double hoverboardAcceleration() { return HOVERBOARD_ACCELERATION.get(); }
    public static void setHoverboardAcceleration(double value) { HOVERBOARD_ACCELERATION.set(value); }

    public static boolean dreadHallucinationSoundsEnabled() {
        return DREAD_HALLUCINATION_SOUNDS_ENABLED.get();
    }

    public static void setDreadHallucinationSoundsEnabled(boolean value) {
        DREAD_HALLUCINATION_SOUNDS_ENABLED.set(value);
    }

    public static double dreadHallucinationSoundMinInterval() {
        return DREAD_HALLUCINATION_SOUND_MIN_INTERVAL.get();
    }

    public static void setDreadHallucinationSoundMinInterval(double value) {
        DREAD_HALLUCINATION_SOUND_MIN_INTERVAL.set(value);
    }

    public static double dreadHallucinationSoundMaxInterval() {
        return DREAD_HALLUCINATION_SOUND_MAX_INTERVAL.get();
    }

    public static void setDreadHallucinationSoundMaxInterval(double value) {
        DREAD_HALLUCINATION_SOUND_MAX_INTERVAL.set(value);
    }

    public static boolean dreadHallucinationMobsEnabled() {
        return DREAD_HALLUCINATION_MOBS_ENABLED.get();
    }

    public static void setDreadHallucinationMobsEnabled(boolean value) {
        DREAD_HALLUCINATION_MOBS_ENABLED.set(value);
    }

    public static double dreadHallucinationMobMinInterval() {
        return DREAD_HALLUCINATION_MOB_MIN_INTERVAL.get();
    }

    public static void setDreadHallucinationMobMinInterval(double value) {
        DREAD_HALLUCINATION_MOB_MIN_INTERVAL.set(value);
    }

    public static double dreadHallucinationMobMaxInterval() {
        return DREAD_HALLUCINATION_MOB_MAX_INTERVAL.get();
    }

    public static void setDreadHallucinationMobMaxInterval(double value) {
        DREAD_HALLUCINATION_MOB_MAX_INTERVAL.set(value);
    }

    public static double brownAntMovementSpeed() { return BROWN_ANT_MOVEMENT_SPEED.get(); }
    public static void setBrownAntMovementSpeed(double value) { BROWN_ANT_MOVEMENT_SPEED.set(value); }

    public static double redAntMovementSpeed() { return RED_ANT_MOVEMENT_SPEED.get(); }
    public static void setRedAntMovementSpeed(double value) { RED_ANT_MOVEMENT_SPEED.set(value); }

    public static double rainbowAntMovementSpeed() { return RAINBOW_ANT_MOVEMENT_SPEED.get(); }
    public static void setRainbowAntMovementSpeed(double value) { RAINBOW_ANT_MOVEMENT_SPEED.set(value); }

    public static double termiteMovementSpeed() { return TERMITE_MOVEMENT_SPEED.get(); }
    public static void setTermiteMovementSpeed(double value) { TERMITE_MOVEMENT_SPEED.set(value); }

    public static double brownAntAttackDamage() { return BROWN_ANT_ATTACK_DAMAGE.get(); }
    public static void setBrownAntAttackDamage(double value) { BROWN_ANT_ATTACK_DAMAGE.set(value); }

    public static double rainbowAntAttackDamage() { return RAINBOW_ANT_ATTACK_DAMAGE.get(); }
    public static void setRainbowAntAttackDamage(double value) { RAINBOW_ANT_ATTACK_DAMAGE.set(value); }

    public static double termiteAttackDamage() { return TERMITE_ATTACK_DAMAGE.get(); }
    public static void setTermiteAttackDamage(double value) { TERMITE_ATTACK_DAMAGE.set(value); }

    public static double flyingSquirrelHealth() { return FLYING_SQUIRREL_HEALTH.get(); }
    public static void setFlyingSquirrelHealth(double value) { FLYING_SQUIRREL_HEALTH.set(value); }

    public static double flyingSquirrelMovementSpeed() { return FLYING_SQUIRREL_MOVEMENT_SPEED.get(); }
    public static void setFlyingSquirrelMovementSpeed(double value) { FLYING_SQUIRREL_MOVEMENT_SPEED.set(value); }

    public static double caterpillarHealth() { return CATERPILLAR_HEALTH.get(); }
    public static void setCaterpillarHealth(double value) { CATERPILLAR_HEALTH.set(value); }

    public static double caterpillarMovementSpeed() { return CATERPILLAR_MOVEMENT_SPEED.get(); }
    public static void setCaterpillarMovementSpeed(double value) { CATERPILLAR_MOVEMENT_SPEED.set(value); }

    public static double caterpillarPupationTimeSeconds() { return CATERPILLAR_PUPATION_TIME_SECONDS.get(); }
    public static void setCaterpillarPupationTimeSeconds(double value) { CATERPILLAR_PUPATION_TIME_SECONDS.set(value); }
    public static int caterpillarPupationTimeTicks() { return Math.max(1, (int)Math.round(CATERPILLAR_PUPATION_TIME_SECONDS.get() * 20.0D)); }

    public static double hushweedSporeLifetimeSeconds() { return HUSHWEED_SPORE_LIFETIME_SECONDS.get(); }
    public static void setHushweedSporeLifetimeSeconds(double value) { HUSHWEED_SPORE_LIFETIME_SECONDS.set(value); }
    public static int hushweedSporeLifetimeTicks() { return Math.max(1, (int)Math.round(HUSHWEED_SPORE_LIFETIME_SECONDS.get() * 20.0D)); }

    public static double butterflyHealth() { return BUTTERFLY_HEALTH.get(); }
    public static void setButterflyHealth(double value) { BUTTERFLY_HEALTH.set(value); }

    public static double butterflyMovementSpeed() { return BUTTERFLY_MOVEMENT_SPEED.get(); }
    public static void setButterflyMovementSpeed(double value) { BUTTERFLY_MOVEMENT_SPEED.set(value); }

    public static double butterflyFlyingSpeed() { return BUTTERFLY_FLYING_SPEED.get(); }
    public static void setButterflyFlyingSpeed(double value) { BUTTERFLY_FLYING_SPEED.set(value); }

    public static double  reverieHealth()                      { return REVERIE_HEALTH.get(); }
    public static void    setReverieHealth(double value)       { REVERIE_HEALTH.set(value); }

    public static double  reverieInterestRadius()              { return REVERIE_INTEREST_RADIUS.get(); }
    public static void    setReverieInterestRadius(double v)   { REVERIE_INTEREST_RADIUS.set(v); }

    public static double  reverieAbandonPlayerDistance()           { return REVERIE_ABANDON_PLAYER_DISTANCE.get(); }
    public static void    setReverieAbandonPlayerDistance(double v){ REVERIE_ABANDON_PLAYER_DISTANCE.set(v); }

    public static int     reverieNoticeDurationTicks()             { return REVERIE_NOTICE_DURATION_TICKS.get(); }
    public static void    setReverieNoticeDurationTicks(int v)     { REVERIE_NOTICE_DURATION_TICKS.set(v); }

    public static int     reverieInterestDurationTicks()           { return REVERIE_INTEREST_DURATION_TICKS.get(); }
    public static void    setReverieInterestDurationTicks(int v)   { REVERIE_INTEREST_DURATION_TICKS.set(v); }

    public static int     reverieRebindCooldownTicks()             { return REVERIE_REBIND_COOLDOWN_TICKS.get(); }
    public static void    setReverieRebindCooldownTicks(int v)     { REVERIE_REBIND_COOLDOWN_TICKS.set(v); }
    public static int     reverieDamageReactionDurationTicks()     { return REVERIE_DAMAGE_REACTION_DURATION_TICKS.get(); }
    public static void    setReverieDamageReactionDurationTicks(int v) { REVERIE_DAMAGE_REACTION_DURATION_TICKS.set(v); }

    public static double  reverieDangerousFallDistance()           { return REVERIE_DANGEROUS_FALL_DISTANCE.get(); }
    public static void    setReverieDangerousFallDistance(double v){ REVERIE_DANGEROUS_FALL_DISTANCE.set(v); }

    public static double  reverieDangerousFallSpeed()              { return REVERIE_DANGEROUS_FALL_SPEED.get(); }
    public static void    setReverieDangerousFallSpeed(double v)   { REVERIE_DANGEROUS_FALL_SPEED.set(v); }

    public static double  reverieWarningThreatRadius()             { return REVERIE_WARNING_THREAT_RADIUS.get(); }
    public static void    setReverieWarningThreatRadius(double v)  { REVERIE_WARNING_THREAT_RADIUS.set(v); }

    public static double  reverieWarningThreatVerticalRange()          { return REVERIE_WARNING_THREAT_VERTICAL_RANGE.get(); }
    public static void    setReverieWarningThreatVerticalRange(double v){ REVERIE_WARNING_THREAT_VERTICAL_RANGE.set(v); }

    public static int     reverieDuplicationCooldownTicks()        { return REVERIE_DUPLICATION_COOLDOWN_TICKS.get(); }
    public static void    setReverieDuplicationCooldownTicks(int v){ REVERIE_DUPLICATION_COOLDOWN_TICKS.set(v); }

    public static double  reveriePreferredFollowMinDistance()    { return reveriePreferredFollowMinDistance; }
    public static double  reveriePreferredFollowMaxDistance()    { return reveriePreferredFollowMaxDistance; }
    public static double  reverieCatchUpDistance()               { return reverieCatchUpDistance; }
    public static int     reverieWarningApproachTicks()          { return reverieWarningApproachTicks; }
    public static int     reverieWarningHoverTicks()             { return reverieWarningHoverTicks; }
    public static int     reverieWarningReturnTicks()            { return reverieWarningReturnTicks; }
    public static int     reverieWarningPlayerHoverTicks()       { return reverieWarningPlayerHoverTicks; }
    public static double  reverieAmbientTargetMinRadius()        { return reverieAmbientTargetMinRadius; }
    public static double  reverieAmbientTargetMaxRadius()        { return reverieAmbientTargetMaxRadius; }
    public static double  reverieAmbientTargetVerticalRange()    { return reverieAmbientTargetVerticalRange; }
    public static int     reverieAmbientTargetMaxAgeTicks()      { return reverieAmbientTargetMaxAgeTicks; }
    public static int     reverieAmbientPulseIntervalMinTicks()  { return reverieAmbientPulseIntervalMinTicks; }
    public static int     reverieAmbientPulseIntervalMaxTicks()  { return reverieAmbientPulseIntervalMaxTicks; }

    public static double emperorScorpionHealth() { return EMPEROR_SCORPION_HEALTH.get(); }
    public static void setEmperorScorpionHealth(double value) { EMPEROR_SCORPION_HEALTH.set(value); }

    public static double scorpionWhipBaseDamage() { return SCORPION_WHIP_BASE_DAMAGE.get(); }
    public static void setScorpionWhipBaseDamage(double value) { SCORPION_WHIP_BASE_DAMAGE.set(value); }

    public static double scorpionWhipReachBonus() { return SCORPION_WHIP_REACH_BONUS.get(); }
    public static void setScorpionWhipReachBonus(double value) { SCORPION_WHIP_REACH_BONUS.set(value); }

    public static int scorpionWhipPoisonDurationTicks() { return SCORPION_WHIP_POISON_DURATION_TICKS.get(); }
    public static void setScorpionWhipPoisonDurationTicks(int value) { SCORPION_WHIP_POISON_DURATION_TICKS.set(value); }

    public static double scorpionWhipTetherMaxRange() { return SCORPION_WHIP_TETHER_MAX_RANGE.get(); }
    public static void setScorpionWhipTetherMaxRange(double value) { SCORPION_WHIP_TETHER_MAX_RANGE.set(value); }

    public static double scorpionWhipSnapBonusDamage() { return SCORPION_WHIP_SNAP_BONUS_DAMAGE.get(); }
    public static void setScorpionWhipSnapBonusDamage(double value) { SCORPION_WHIP_SNAP_BONUS_DAMAGE.set(value); }

    public static double scorpionWhipPullStrength() { return SCORPION_WHIP_PULL_STRENGTH.get(); }
    public static void setScorpionWhipPullStrength(double value) { SCORPION_WHIP_PULL_STRENGTH.set(value); }

    public static double scorpionWhipHeavyPullMultiplier() { return SCORPION_WHIP_HEAVY_PULL_MULTIPLIER.get(); }
    public static void setScorpionWhipHeavyPullMultiplier(double value) { SCORPION_WHIP_HEAVY_PULL_MULTIPLIER.set(value); }

    public static double scorpionWhipSelfPullMultiplier() { return SCORPION_WHIP_SELF_PULL_MULTIPLIER.get(); }
    public static void setScorpionWhipSelfPullMultiplier(double value) { SCORPION_WHIP_SELF_PULL_MULTIPLIER.set(value); }

    public static int bloodCrystalKatanaAttackDamage() { return BLOOD_CRYSTAL_KATANA_ATTACK_DAMAGE.get(); }
    public static void setBloodCrystalKatanaAttackDamage(int value) { BLOOD_CRYSTAL_KATANA_ATTACK_DAMAGE.set(value); }

    public static double bloodCrystalKatanaLaunchStrength() { return BLOOD_CRYSTAL_KATANA_LAUNCH_STRENGTH.get(); }
    public static void setBloodCrystalKatanaLaunchStrength(double value) { BLOOD_CRYSTAL_KATANA_LAUNCH_STRENGTH.set(value); }

    public static int bloodCrystalKatanaTrailDurationTicks() { return BLOOD_CRYSTAL_KATANA_TRAIL_DURATION_TICKS.get(); }
    public static void setBloodCrystalKatanaTrailDurationTicks(int value) { BLOOD_CRYSTAL_KATANA_TRAIL_DURATION_TICKS.set(value); }

    public static double bloodCrystalKatanaReachBonus() { return BLOOD_CRYSTAL_KATANA_REACH_BONUS.get(); }
    public static void setBloodCrystalKatanaReachBonus(double value) { BLOOD_CRYSTAL_KATANA_REACH_BONUS.set(value); }

    public static int bloodCrystalKatanaInvulnTicks() { return BLOOD_CRYSTAL_KATANA_INVULN_TICKS.get(); }
    public static void setBloodCrystalKatanaInvulnTicks(int value) { BLOOD_CRYSTAL_KATANA_INVULN_TICKS.set(value); }

    public static int bloodCrystalKatanaDashCooldownTicks() { return BLOOD_CRYSTAL_KATANA_DASH_COOLDOWN_TICKS.get(); }
    public static void setBloodCrystalKatanaDashCooldownTicks(int value) { BLOOD_CRYSTAL_KATANA_DASH_COOLDOWN_TICKS.set(value); }

    public static double emperorScorpionAttackDamage() { return EMPEROR_SCORPION_ATTACK_DAMAGE.get(); }
    public static void setEmperorScorpionAttackDamage(double value) { EMPEROR_SCORPION_ATTACK_DAMAGE.set(value); }

    public static double emperorScorpionMovementSpeed() { return EMPEROR_SCORPION_MOVEMENT_SPEED.get(); }
    public static void setEmperorScorpionMovementSpeed(double value) { EMPEROR_SCORPION_MOVEMENT_SPEED.set(value); }

    public static double emperorScorpionArmor() { return EMPEROR_SCORPION_ARMOR.get(); }
    public static void setEmperorScorpionArmor(double value) { EMPEROR_SCORPION_ARMOR.set(value); }

    public static double emperorScorpionKnockbackResistance() { return EMPEROR_SCORPION_KNOCKBACK_RESISTANCE.get(); }
    public static void setEmperorScorpionKnockbackResistance(double value) { EMPEROR_SCORPION_KNOCKBACK_RESISTANCE.set(value); }

    public static double emperorScorpionFollowRange() { return EMPEROR_SCORPION_FOLLOW_RANGE.get(); }
    public static void setEmperorScorpionFollowRange(double value) { EMPEROR_SCORPION_FOLLOW_RANGE.set(value); }

    public static int emperorScorpionXpReward() { return EMPEROR_SCORPION_XP_REWARD.get(); }
    public static void setEmperorScorpionXpReward(int value) { EMPEROR_SCORPION_XP_REWARD.set(value); }

    public static int emperorScorpionClawAnimTicks() { return EMPEROR_SCORPION_CLAW_ANIM_TICKS.get(); }
    public static void setEmperorScorpionClawAnimTicks(int value) { EMPEROR_SCORPION_CLAW_ANIM_TICKS.set(value); }

    public static int emperorScorpionClawHitTick() { return EMPEROR_SCORPION_CLAW_HIT_TICK.get(); }
    public static void setEmperorScorpionClawHitTick(int value) { EMPEROR_SCORPION_CLAW_HIT_TICK.set(value); }

    public static int emperorScorpionClawCooldownTicks() { return EMPEROR_SCORPION_CLAW_COOLDOWN_TICKS.get(); }
    public static void setEmperorScorpionClawCooldownTicks(int value) { EMPEROR_SCORPION_CLAW_COOLDOWN_TICKS.set(value); }

    public static int emperorScorpionStingAnimTicks() { return EMPEROR_SCORPION_STING_ANIM_TICKS.get(); }
    public static void setEmperorScorpionStingAnimTicks(int value) { EMPEROR_SCORPION_STING_ANIM_TICKS.set(value); }

    public static int emperorScorpionStingHitTick() { return EMPEROR_SCORPION_STING_HIT_TICK.get(); }
    public static void setEmperorScorpionStingHitTick(int value) { EMPEROR_SCORPION_STING_HIT_TICK.set(value); }

    public static int emperorScorpionStingCooldownTicks() { return EMPEROR_SCORPION_STING_COOLDOWN_TICKS.get(); }
    public static void setEmperorScorpionStingCooldownTicks(int value) { EMPEROR_SCORPION_STING_COOLDOWN_TICKS.set(value); }

    public static int emperorScorpionPoisonTicks() { return EMPEROR_SCORPION_POISON_TICKS.get(); }
    public static void setEmperorScorpionPoisonTicks(int value) { EMPEROR_SCORPION_POISON_TICKS.set(value); }

    public static int emperorScorpionWeaknessTicks() { return EMPEROR_SCORPION_WEAKNESS_TICKS.get(); }
    public static void setEmperorScorpionWeaknessTicks(int value) { EMPEROR_SCORPION_WEAKNESS_TICKS.set(value); }

    public static int emperorScorpionSummonIntervalTicks() { return EMPEROR_SCORPION_SUMMON_INTERVAL_TICKS.get(); }
    public static void setEmperorScorpionSummonIntervalTicks(int value) { EMPEROR_SCORPION_SUMMON_INTERVAL_TICKS.set(value); }

    public static int emperorScorpionMaxSummonedScorpions() { return EMPEROR_SCORPION_MAX_SUMMONED_SCORPIONS.get(); }
    public static void setEmperorScorpionMaxSummonedScorpions(int value) { EMPEROR_SCORPION_MAX_SUMMONED_SCORPIONS.set(value); }

    public static int emperorScorpionMaxNearbyScorpions() { return EMPEROR_SCORPION_MAX_NEARBY_SCORPIONS.get(); }
    public static void setEmperorScorpionMaxNearbyScorpions(int value) { EMPEROR_SCORPION_MAX_NEARBY_SCORPIONS.set(value); }

    public static int emperorScorpionHardenCooldownTicks() { return EMPEROR_SCORPION_HARDEN_COOLDOWN_TICKS.get(); }
    public static void setEmperorScorpionHardenCooldownTicks(int value) { EMPEROR_SCORPION_HARDEN_COOLDOWN_TICKS.set(value); }

    public static double emperorScorpionDamageRange() { return EMPEROR_SCORPION_DAMAGE_RANGE.get(); }
    public static void setEmperorScorpionDamageRange(double value) { EMPEROR_SCORPION_DAMAGE_RANGE.set(value); }

    public static int emperorScorpionMinDespawnTicks() { return EMPEROR_SCORPION_MIN_DESPAWN_TICKS.get(); }
    public static void setEmperorScorpionMinDespawnTicks(int value) { EMPEROR_SCORPION_MIN_DESPAWN_TICKS.set(value); }

    public static double scorpionHealth() { return SCORPION_HEALTH.get(); }
    public static void setScorpionHealth(double value) { SCORPION_HEALTH.set(value); }

    public static double scorpionAttackDamage() { return SCORPION_ATTACK_DAMAGE.get(); }
    public static void setScorpionAttackDamage(double value) { SCORPION_ATTACK_DAMAGE.set(value); }

    public static double scorpionMovementSpeed() { return SCORPION_MOVEMENT_SPEED.get(); }
    public static void setScorpionMovementSpeed(double value) { SCORPION_MOVEMENT_SPEED.set(value); }

    public static double scorpionArmor() { return SCORPION_ARMOR.get(); }
    public static void setScorpionArmor(double value) { SCORPION_ARMOR.set(value); }

    public static double scorpionKnockbackResistance() { return SCORPION_KNOCKBACK_RESISTANCE.get(); }
    public static void setScorpionKnockbackResistance(double value) { SCORPION_KNOCKBACK_RESISTANCE.set(value); }

    public static double bedBugHealth() { return BED_BUG_HEALTH.get(); }
    public static void setBedBugHealth(double value) { BED_BUG_HEALTH.set(value); }

    public static double bedBugAttackDamage() { return BED_BUG_ATTACK_DAMAGE.get(); }
    public static void setBedBugAttackDamage(double value) { BED_BUG_ATTACK_DAMAGE.set(value); }

    public static double bedBugMovementSpeed() { return BED_BUG_MOVEMENT_SPEED.get(); }
    public static void setBedBugMovementSpeed(double value) { BED_BUG_MOVEMENT_SPEED.set(value); }

    public static double bedBugArmor() { return BED_BUG_ARMOR.get(); }
    public static void setBedBugArmor(double value) { BED_BUG_ARMOR.set(value); }

    public static boolean mobGearScalingEnabled() { return MOB_GEAR_SCALING_ENABLED.get(); }
    public static void setMobGearScalingEnabled(boolean value) { MOB_GEAR_SCALING_ENABLED.set(value); }

    public static double mobGearHoverboardChance() { return MOB_GEAR_HOVERBOARD_CHANCE.get(); }
    public static void setMobGearHoverboardChance(double value) { MOB_GEAR_HOVERBOARD_CHANCE.set(value); }

    public static double mobGearSlotChance() { return MOB_GEAR_SLOT_CHANCE.get(); }
    public static void setMobGearSlotChance(double value) { MOB_GEAR_SLOT_CHANCE.set(value); }

    public static double mobGearHelmetChance() { return MOB_GEAR_HELMET_CHANCE.get(); }
    public static void setMobGearHelmetChance(double value) { MOB_GEAR_HELMET_CHANCE.set(value); }

    public static double mobGearLowerTierChance() { return MOB_GEAR_LOWER_TIER_CHANCE.get(); }
    public static void setMobGearLowerTierChance(double value) { MOB_GEAR_LOWER_TIER_CHANCE.set(value); }

    public static double mobGearWeaponChance() { return MOB_GEAR_WEAPON_CHANCE.get(); }
    public static void setMobGearWeaponChance(double value) { MOB_GEAR_WEAPON_CHANCE.set(value); }

    public static boolean mobGearUltimateEnchanted() { return MOB_GEAR_ULTIMATE_ENCHANTED.get(); }
    public static void setMobGearUltimateEnchanted(boolean value) { MOB_GEAR_ULTIMATE_ENCHANTED.set(value); }

    public static double mobGearEasyChanceMultiplier() { return MOB_GEAR_EASY_CHANCE_MULTIPLIER.get(); }
    public static void setMobGearEasyChanceMultiplier(double value) { MOB_GEAR_EASY_CHANCE_MULTIPLIER.set(value); }

    public static double mobGearHardChanceMultiplier() { return MOB_GEAR_HARD_CHANCE_MULTIPLIER.get(); }
    public static void setMobGearHardChanceMultiplier(double value) { MOB_GEAR_HARD_CHANCE_MULTIPLIER.set(value); }

    public static double mobGearExtremeChanceMultiplier() { return MOB_GEAR_EXTREME_CHANCE_MULTIPLIER.get(); }
    public static void setMobGearExtremeChanceMultiplier(double value) { MOB_GEAR_EXTREME_CHANCE_MULTIPLIER.set(value); }

    public static double mobGearHardHigherTierChance() { return MOB_GEAR_HARD_HIGHER_TIER_CHANCE.get(); }
    public static void setMobGearHardHigherTierChance(double value) { MOB_GEAR_HARD_HIGHER_TIER_CHANCE.set(value); }

    public static double mobGearExtremeHigherTierChance() { return MOB_GEAR_EXTREME_HIGHER_TIER_CHANCE.get(); }
    public static void setMobGearExtremeHigherTierChance(double value) { MOB_GEAR_EXTREME_HIGHER_TIER_CHANCE.set(value); }

    public static double mobGearPlayerRange() { return MOB_GEAR_PLAYER_RANGE.get(); }
    public static void setMobGearPlayerRange(double value) { MOB_GEAR_PLAYER_RANGE.set(value); }

    public static double mobGearIronScore() { return MOB_GEAR_IRON_SCORE.get(); }
    public static void setMobGearIronScore(double value) { MOB_GEAR_IRON_SCORE.set(value); }

    public static double mobGearDiamondScore() { return MOB_GEAR_DIAMOND_SCORE.get(); }
    public static void setMobGearDiamondScore(double value) { MOB_GEAR_DIAMOND_SCORE.set(value); }

    public static double mobGearNetheriteScore() { return MOB_GEAR_NETHERITE_SCORE.get(); }
    public static void setMobGearNetheriteScore(double value) { MOB_GEAR_NETHERITE_SCORE.set(value); }

    public static double mobGearUltimateScore() { return MOB_GEAR_ULTIMATE_SCORE.get(); }
    public static void setMobGearUltimateScore(double value) { MOB_GEAR_ULTIMATE_SCORE.set(value); }

    public static double springbugHealth() { return SPRINGBUG_HEALTH.get(); }
    public static void setSpringbugHealth(double value) { SPRINGBUG_HEALTH.set(value); }

    public static double springbugPounceDamage() { return SPRINGBUG_POUNCE_DAMAGE.get(); }
    public static void setSpringbugPounceDamage(double value) { SPRINGBUG_POUNCE_DAMAGE.set(value); }

    public static double springbugCamouflageAlpha() { return SPRINGBUG_CAMOUFLAGE_ALPHA.get(); }
    public static void setSpringbugCamouflageAlpha(double value) { SPRINGBUG_CAMOUFLAGE_ALPHA.set(value); }

    public static double brutalflyArmor() { return BRUTALFLY_ARMOR.get(); }
    public static void setBrutalflyArmor(double value) { BRUTALFLY_ARMOR.set(value); }

    public static double brutalflyArmorToughness() { return BRUTALFLY_ARMOR_TOUGHNESS.get(); }
    public static void setBrutalflyArmorToughness(double value) { BRUTALFLY_ARMOR_TOUGHNESS.set(value); }

    public static double brutalflyKnockbackResistance() { return BRUTALFLY_KNOCKBACK_RESISTANCE.get(); }
    public static void setBrutalflyKnockbackResistance(double value) { BRUTALFLY_KNOCKBACK_RESISTANCE.set(value); }

    public static double brutalflyMovementSpeed() { return BRUTALFLY_MOVEMENT_SPEED.get(); }
    public static void setBrutalflyMovementSpeed(double value) { BRUTALFLY_MOVEMENT_SPEED.set(value); }

    public static double brutalflyFlyingSpeed() { return BRUTALFLY_FLYING_SPEED.get(); }
    public static void setBrutalflyFlyingSpeed(double value) { BRUTALFLY_FLYING_SPEED.set(value); }

    public static double stratosharkHealth() { return STRATOSHARK_HEALTH.get(); }
    public static void setStratosharkHealth(double value) { STRATOSHARK_HEALTH.set(value); }

    public static double stratosharkAttackDamage() { return STRATOSHARK_ATTACK_DAMAGE.get(); }
    public static void setStratosharkAttackDamage(double value) { STRATOSHARK_ATTACK_DAMAGE.set(value); }

    public static double stratosharkMovementSpeed() { return STRATOSHARK_MOVEMENT_SPEED.get(); }
    public static void setStratosharkMovementSpeed(double value) { STRATOSHARK_MOVEMENT_SPEED.set(value); }

    public static double stratosharkFlyingSpeed() { return STRATOSHARK_FLYING_SPEED.get(); }
    public static void setStratosharkFlyingSpeed(double value) { STRATOSHARK_FLYING_SPEED.set(value); }

    public static double stratosharkKnockbackResistance() { return STRATOSHARK_KNOCKBACK_RESISTANCE.get(); }
    public static void setStratosharkKnockbackResistance(double value) { STRATOSHARK_KNOCKBACK_RESISTANCE.set(value); }

    public static double krakenMovementSpeed() { return KRAKEN_MOVEMENT_SPEED.get(); }
    public static void setKrakenMovementSpeed(double value) { KRAKEN_MOVEMENT_SPEED.set(value); }

    public static double krakenFlyingSpeed() { return KRAKEN_FLYING_SPEED.get(); }
    public static void setKrakenFlyingSpeed(double value) { KRAKEN_FLYING_SPEED.set(value); }

    public static double krakenKnockbackResistance() { return KRAKEN_KNOCKBACK_RESISTANCE.get(); }
    public static void setKrakenKnockbackResistance(double value) { KRAKEN_KNOCKBACK_RESISTANCE.set(value); }

    public static double krakenArmor() { return KRAKEN_ARMOR.get(); }
    public static void setKrakenArmor(double value) { KRAKEN_ARMOR.set(value); }

    public static double krakenBossBarRange() { return KRAKEN_BOSS_BAR_RANGE.get(); }
    public static void setKrakenBossBarRange(double value) { KRAKEN_BOSS_BAR_RANGE.set(value); }

    public static double krakenFollowRange() { return KRAKEN_FOLLOW_RANGE.get(); }
    public static void setKrakenFollowRange(double value) { KRAKEN_FOLLOW_RANGE.set(value); }

    public static double krakenDamageRange() { return KRAKEN_DAMAGE_RANGE.get(); }
    public static void setKrakenDamageRange(double value) { KRAKEN_DAMAGE_RANGE.set(value); }

    public static double herculesBeetleDamageRange() { return HERCULES_BEETLE_DAMAGE_RANGE.get(); }
    public static void setHerculesBeetleDamageRange(double value) { HERCULES_BEETLE_DAMAGE_RANGE.set(value); }

    public static double toreterrorDamageRange() { return TORETERROR_DAMAGE_RANGE.get(); }
    public static void setToreterrorDamageRange(double value) { TORETERROR_DAMAGE_RANGE.set(value); }

    public static double brutalflyDamageRange() { return BRUTALFLY_DAMAGE_RANGE.get(); }
    public static void setBrutalflyDamageRange(double value) { BRUTALFLY_DAMAGE_RANGE.set(value); }

    public static double alphaMantisDamageRange() { return ALPHA_MANTIS_DAMAGE_RANGE.get(); }
    public static void setAlphaMantisDamageRange(double value) { ALPHA_MANTIS_DAMAGE_RANGE.set(value); }

    public static float krakenLightningDamagePhaseOne() { return KRAKEN_LIGHTNING_DAMAGE_PHASE_ONE.get(); }
    public static void setKrakenLightningDamagePhaseOne(float value) { KRAKEN_LIGHTNING_DAMAGE_PHASE_ONE.set(value); }

    public static double lucidHealth() { return LUCID_HEALTH.get(); }
    public static void setLucidHealth(double value) { LUCID_HEALTH.set(value); }

    public static double lucidAttackDamage() { return LUCID_ATTACK_DAMAGE.get(); }
    public static void setLucidAttackDamage(double value) { LUCID_ATTACK_DAMAGE.set(value); }

    public static double lucidMovementSpeed() { return LUCID_MOVEMENT_SPEED.get(); }
    public static void setLucidMovementSpeed(double value) { LUCID_MOVEMENT_SPEED.set(value); }

    public static double lucidFlyingSpeed() { return LUCID_FLYING_SPEED.get(); }
    public static void setLucidFlyingSpeed(double value) { LUCID_FLYING_SPEED.set(value); }

    public static double lucidKnockbackResistance() { return LUCID_KNOCKBACK_RESISTANCE.get(); }
    public static void setLucidKnockbackResistance(double value) { LUCID_KNOCKBACK_RESISTANCE.set(value); }

    public static double vortexHealth() { return VORTEX_HEALTH.get(); }
    public static void setVortexHealth(double value) { VORTEX_HEALTH.set(value); }

    public static double vortexAttackDamage() { return VORTEX_ATTACK_DAMAGE.get(); }
    public static void setVortexAttackDamage(double value) { VORTEX_ATTACK_DAMAGE.set(value); }

    public static double vortexMovementSpeed() { return VORTEX_MOVEMENT_SPEED.get(); }
    public static void setVortexMovementSpeed(double value) { VORTEX_MOVEMENT_SPEED.set(value); }

    public static double vortexFlyingSpeed() { return VORTEX_FLYING_SPEED.get(); }
    public static void setVortexFlyingSpeed(double value) { VORTEX_FLYING_SPEED.set(value); }

    public static int vortexMaxActiveVortexes() { return VORTEX_MAX_ACTIVE_VORTEXES.get(); }
    public static void setVortexMaxActiveVortexes(int value) { VORTEX_MAX_ACTIVE_VORTEXES.set(value); }

    public static int windVortexDurationTicks() { return WIND_VORTEX_DURATION_TICKS.get(); }
    public static void setWindVortexDurationTicks(int value) { WIND_VORTEX_DURATION_TICKS.set(value); }

    public static double windVortexPullStrength() { return WIND_VORTEX_PULL_STRENGTH.get(); }
    public static void setWindVortexPullStrength(double value) { WIND_VORTEX_PULL_STRENGTH.set(value); }

    public static double windVortexLaunchStrength() { return WIND_VORTEX_LAUNCH_STRENGTH.get(); }
    public static void setWindVortexLaunchStrength(double value) { WIND_VORTEX_LAUNCH_STRENGTH.set(value); }

    public static boolean eyeOfTheStormEnabled() { return EYE_OF_THE_STORM_ENABLED.get(); }
    public static void setEyeOfTheStormEnabled(boolean value) { EYE_OF_THE_STORM_ENABLED.set(value); }

    public static int eyeOfTheStormUpdraftCooldownTicks() { return EYE_OF_THE_STORM_UPDRAFT_COOLDOWN_TICKS.get(); }
    public static void setEyeOfTheStormUpdraftCooldownTicks(int value) { EYE_OF_THE_STORM_UPDRAFT_COOLDOWN_TICKS.set(value); }

    public static double eyeOfTheStormUpdraftLaunchStrength() { return EYE_OF_THE_STORM_UPDRAFT_LAUNCH_STRENGTH.get(); }
    public static void setEyeOfTheStormUpdraftLaunchStrength(double value) { EYE_OF_THE_STORM_UPDRAFT_LAUNCH_STRENGTH.set(value); }

    public static double eyeOfTheStormUpdraftHeight() { return EYE_OF_THE_STORM_UPDRAFT_HEIGHT.get(); }
    public static void setEyeOfTheStormUpdraftHeight(double value) { EYE_OF_THE_STORM_UPDRAFT_HEIGHT.set(value); }

    public static double eyeOfTheStormUpdraftRadius() { return EYE_OF_THE_STORM_UPDRAFT_RADIUS.get(); }
    public static void setEyeOfTheStormUpdraftRadius(double value) { EYE_OF_THE_STORM_UPDRAFT_RADIUS.set(value); }

    public static int eyeOfTheStormUpdraftDurationTicks() { return EYE_OF_THE_STORM_UPDRAFT_DURATION_TICKS.get(); }
    public static void setEyeOfTheStormUpdraftDurationTicks(int value) { EYE_OF_THE_STORM_UPDRAFT_DURATION_TICKS.set(value); }

    public static int eyeOfTheStormSurgeCooldownTicks() { return EYE_OF_THE_STORM_SURGE_COOLDOWN_TICKS.get(); }
    public static void setEyeOfTheStormSurgeCooldownTicks(int value) { EYE_OF_THE_STORM_SURGE_COOLDOWN_TICKS.set(value); }

    public static int eyeOfTheStormSurgeDurationTicks() { return EYE_OF_THE_STORM_SURGE_DURATION_TICKS.get(); }
    public static void setEyeOfTheStormSurgeDurationTicks(int value) { EYE_OF_THE_STORM_SURGE_DURATION_TICKS.set(value); }

    public static double eyeOfTheStormSurgeRadius() { return EYE_OF_THE_STORM_SURGE_RADIUS.get(); }
    public static void setEyeOfTheStormSurgeRadius(double value) { EYE_OF_THE_STORM_SURGE_RADIUS.set(value); }

    public static double eyeOfTheStormSurgeHeight() { return EYE_OF_THE_STORM_SURGE_HEIGHT.get(); }
    public static void setEyeOfTheStormSurgeHeight(double value) { EYE_OF_THE_STORM_SURGE_HEIGHT.set(value); }

    public static double eyeOfTheStormSurgePullStrength() { return EYE_OF_THE_STORM_SURGE_PULL_STRENGTH.get(); }
    public static void setEyeOfTheStormSurgePullStrength(double value) { EYE_OF_THE_STORM_SURGE_PULL_STRENGTH.set(value); }

    public static double eyeOfTheStormSurgeReturnStrength() { return EYE_OF_THE_STORM_SURGE_RETURN_STRENGTH.get(); }
    public static void setEyeOfTheStormSurgeReturnStrength(double value) { EYE_OF_THE_STORM_SURGE_RETURN_STRENGTH.set(value); }

    public static float eyeOfTheStormSurgeDamage() { return EYE_OF_THE_STORM_SURGE_DAMAGE.get(); }
    public static void setEyeOfTheStormSurgeDamage(float value) { EYE_OF_THE_STORM_SURGE_DAMAGE.set(value); }

    public static double vortexLensMinRadius() { return VORTEX_LENS_MIN_RADIUS.get(); }
    public static void setVortexLensMinRadius(double value) { VORTEX_LENS_MIN_RADIUS.set(value); }

    public static double vortexLensMaxRadius() { return VORTEX_LENS_MAX_RADIUS.get(); }
    public static void setVortexLensMaxRadius(double value) { VORTEX_LENS_MAX_RADIUS.set(value); }

    public static double vortexLensMinHeight() { return VORTEX_LENS_MIN_HEIGHT.get(); }
    public static void setVortexLensMinHeight(double value) { VORTEX_LENS_MIN_HEIGHT.set(value); }

    public static double vortexLensMaxHeight() { return VORTEX_LENS_MAX_HEIGHT.get(); }
    public static void setVortexLensMaxHeight(double value) { VORTEX_LENS_MAX_HEIGHT.set(value); }

    public static double vortexLensPullStrength() { return VORTEX_LENS_PULL_STRENGTH.get(); }
    public static void setVortexLensPullStrength(double value) { VORTEX_LENS_PULL_STRENGTH.set(value); }

    public static double vortexLensPushStrength() { return VORTEX_LENS_PUSH_STRENGTH.get(); }
    public static void setVortexLensPushStrength(double value) { VORTEX_LENS_PUSH_STRENGTH.set(value); }

    public static double vortexLensLaunchStrength() { return VORTEX_LENS_LAUNCH_STRENGTH.get(); }
    public static void setVortexLensLaunchStrength(double value) { VORTEX_LENS_LAUNCH_STRENGTH.set(value); }

    public static double missileSquidHealth() { return MISSILE_SQUID_HEALTH.get(); }
    public static void setMissileSquidHealth(double value) { MISSILE_SQUID_HEALTH.set(value); }

    public static double missileSquidAttackDamage() { return MISSILE_SQUID_ATTACK_DAMAGE.get(); }
    public static void setMissileSquidAttackDamage(double value) { MISSILE_SQUID_ATTACK_DAMAGE.set(value); }

    public static double missileSquidMovementSpeed() { return MISSILE_SQUID_MOVEMENT_SPEED.get(); }
    public static void setMissileSquidMovementSpeed(double value) { MISSILE_SQUID_MOVEMENT_SPEED.set(value); }

    public static double missileSquidFlyingSpeed() { return MISSILE_SQUID_FLYING_SPEED.get(); }
    public static void setMissileSquidFlyingSpeed(double value) { MISSILE_SQUID_FLYING_SPEED.set(value); }

    public static double missileSquidKnockbackResistance() { return MISSILE_SQUID_KNOCKBACK_RESISTANCE.get(); }
    public static void setMissileSquidKnockbackResistance(double value) { MISSILE_SQUID_KNOCKBACK_RESISTANCE.set(value); }

    public static double molewormHealth() { return MOLEWORM_HEALTH.get(); }
    public static void setMolewormHealth(double value) { MOLEWORM_HEALTH.set(value); }

    public static double molewormAttackDamage() { return MOLEWORM_ATTACK_DAMAGE.get(); }
    public static void setMolewormAttackDamage(double value) { MOLEWORM_ATTACK_DAMAGE.set(value); }

    public static double molewormMovementSpeed() { return MOLEWORM_MOVEMENT_SPEED.get(); }
    public static void setMolewormMovementSpeed(double value) { MOLEWORM_MOVEMENT_SPEED.set(value); }

    public static double flytrapHealth() { return FLYTRAP_HEALTH.get(); }
    public static void setFlytrapHealth(double value) { FLYTRAP_HEALTH.set(value); }

    public static double flytrapAttackDamage() { return FLYTRAP_ATTACK_DAMAGE.get(); }
    public static void setFlytrapAttackDamage(double value) { FLYTRAP_ATTACK_DAMAGE.set(value); }

    public static double flytrapGrabDamage() { return FLYTRAP_GRAB_DAMAGE.get(); }
    public static void setFlytrapGrabDamage(double value) { FLYTRAP_GRAB_DAMAGE.set(value); }

    public static int flytrapSweepHitCooldownTicks() { return FLYTRAP_SWEEP_HIT_COOLDOWN_TICKS.get(); }
    public static void setFlytrapSweepHitCooldownTicks(int value) { FLYTRAP_SWEEP_HIT_COOLDOWN_TICKS.set(value); }

    public static double molevoreHealth() { return MOLEVORE_HEALTH.get(); }
    public static void setMolevoreHealth(double value) { MOLEVORE_HEALTH.set(value); }

    public static double molevoreAttackDamage() { return MOLEVORE_ATTACK_DAMAGE.get(); }
    public static void setMolevoreAttackDamage(double value) { MOLEVORE_ATTACK_DAMAGE.set(value); }

    public static int molevoreSpinTicks() { return MOLEVORE_SPIN_TICKS.get(); }
    public static void setMolevoreSpinTicks(int value) { MOLEVORE_SPIN_TICKS.set(value); }

    public static int molevoreCooldownTicks() { return MOLEVORE_COOLDOWN_TICKS.get(); }
    public static void setMolevoreCooldownTicks(int value) { MOLEVORE_COOLDOWN_TICKS.set(value); }

    public static double molevoreChargeSpeed() { return MOLEVORE_CHARGE_SPEED.get(); }
    public static void setMolevoreChargeSpeed(double value) { MOLEVORE_CHARGE_SPEED.set(value); }

    public static double molevoreBreakRange() { return MOLEVORE_BREAK_RANGE.get(); }
    public static void setMolevoreBreakRange(double value) { MOLEVORE_BREAK_RANGE.set(value); }

    public static double molevoreBreakVerticalRange() { return MOLEVORE_BREAK_VERTICAL_RANGE.get(); }
    public static void setMolevoreBreakVerticalRange(double value) { MOLEVORE_BREAK_VERTICAL_RANGE.set(value); }

    public static double molevoreBreakHalfWidth() { return MOLEVORE_BREAK_HALF_WIDTH.get(); }
    public static void setMolevoreBreakHalfWidth(double value) { MOLEVORE_BREAK_HALF_WIDTH.set(value); }

    public static double nightmareHealth() { return NIGHTMARE_HEALTH.get(); }
    public static void setNightmareHealth(double value) { NIGHTMARE_HEALTH.set(value); }

    public static double nightmareAttackDamage() { return NIGHTMARE_ATTACK_DAMAGE.get(); }
    public static void setNightmareAttackDamage(double value) { NIGHTMARE_ATTACK_DAMAGE.set(value); }

    public static double nightmareMovementSpeed() { return NIGHTMARE_MOVEMENT_SPEED.get(); }
    public static void setNightmareMovementSpeed(double value) { NIGHTMARE_MOVEMENT_SPEED.set(value); }

    public static int nightmareDreadTicks() { return NIGHTMARE_DREAD_TICKS.get(); }
    public static void setNightmareDreadTicks(int value) { NIGHTMARE_DREAD_TICKS.set(value); }

    public static int nightmareWeaknessTicks() { return NIGHTMARE_WEAKNESS_TICKS.get(); }
    public static void setNightmareWeaknessTicks(int value) { NIGHTMARE_WEAKNESS_TICKS.set(value); }

    public static double battleAxeAttackSpeed() { return BATTLE_AXE_ATTACK_SPEED.get(); }
    public static void setBattleAxeAttackSpeed(double value) { BATTLE_AXE_ATTACK_SPEED.set(value); }

    public static double basiliskDaggerAttackDamage() { return BASILISK_DAGGER_ATTACK_DAMAGE.get(); }
    public static void setBasiliskDaggerAttackDamage(double value) { BASILISK_DAGGER_ATTACK_DAMAGE.set(value); }

    public static double basiliskDaggerAttackSpeed() { return BASILISK_DAGGER_ATTACK_SPEED.get(); }
    public static void setBasiliskDaggerAttackSpeed(double value) { BASILISK_DAGGER_ATTACK_SPEED.set(value); }

    public static int basiliskDaggerPoisonDurationTicks() { return BASILISK_DAGGER_POISON_DURATION_TICKS.get(); }
    public static void setBasiliskDaggerPoisonDurationTicks(int value) { BASILISK_DAGGER_POISON_DURATION_TICKS.set(value); }

    public static int basiliskDaggerPoisonAmplifier() { return BASILISK_DAGGER_POISON_AMPLIFIER.get(); }
    public static void setBasiliskDaggerPoisonAmplifier(int value) { BASILISK_DAGGER_POISON_AMPLIFIER.set(value); }

    public static double ultimateSwordAttackSpeed() { return ULTIMATE_SWORD_ATTACK_SPEED.get(); }
    public static void setUltimateSwordAttackSpeed(double value) { ULTIMATE_SWORD_ATTACK_SPEED.set(value); }

    public static double ultimatePickaxeAttackSpeed() { return ULTIMATE_PICKAXE_ATTACK_SPEED.get(); }
    public static void setUltimatePickaxeAttackSpeed(double value) { ULTIMATE_PICKAXE_ATTACK_SPEED.set(value); }

    public static double ultimateAxeAttackSpeed() { return ULTIMATE_AXE_ATTACK_SPEED.get(); }
    public static void setUltimateAxeAttackSpeed(double value) { ULTIMATE_AXE_ATTACK_SPEED.set(value); }

    public static double ultimateShovelAttackSpeed() { return ULTIMATE_SHOVEL_ATTACK_SPEED.get(); }
    public static void setUltimateShovelAttackSpeed(double value) { ULTIMATE_SHOVEL_ATTACK_SPEED.set(value); }

    public static double ultimateHoeAttackSpeed() { return ULTIMATE_HOE_ATTACK_SPEED.get(); }
    public static void setUltimateHoeAttackSpeed(double value) { ULTIMATE_HOE_ATTACK_SPEED.set(value); }

    public static double ultimateMaceAttackSpeed() { return ULTIMATE_MACE_ATTACK_SPEED.get(); }
    public static void setUltimateMaceAttackSpeed(double value) { ULTIMATE_MACE_ATTACK_SPEED.set(value); }

    public static double nightmareSwordAttackSpeed() { return NIGHTMARE_SWORD_ATTACK_SPEED.get(); }
    public static void setNightmareSwordAttackSpeed(double value) { NIGHTMARE_SWORD_ATTACK_SPEED.set(value); }

    public static int bigBerthaBasiliskParalyzeDurationTicks() { return BIG_BERTHA_BASILISK_PARALYZE_DURATION_TICKS.get(); }
    public static void setBigBerthaBasiliskParalyzeDurationTicks(int value) { BIG_BERTHA_BASILISK_PARALYZE_DURATION_TICKS.set(value); }

    public static int bigBerthaKrakenSlowTicks() { return BIG_BERTHA_KRAKEN_SLOW_TICKS.get(); }
    public static void setBigBerthaKrakenSlowTicks(int value) { BIG_BERTHA_KRAKEN_SLOW_TICKS.set(value); }

    public static double ductTapeRepairPercentPerUse() { return DUCT_TAPE_REPAIR_PERCENT_PER_USE.get(); }
    public static void setDuctTapeRepairPercentPerUse(double value) { DUCT_TAPE_REPAIR_PERCENT_PER_USE.set(value); }

    public static double ultimateArmorKnockbackResistance() { return ULTIMATE_ARMOR_KNOCKBACK_RESISTANCE.get(); }
    public static void setUltimateArmorKnockbackResistance(double value) { ULTIMATE_ARMOR_KNOCKBACK_RESISTANCE.set(value); }

    public static double nightmareArmorKnockbackResistance() { return NIGHTMARE_ARMOR_KNOCKBACK_RESISTANCE.get(); }
    public static void setNightmareArmorKnockbackResistance(double value) { NIGHTMARE_ARMOR_KNOCKBACK_RESISTANCE.set(value); }

    public static double primordialArmorKnockbackPerPiece() { return PRIMORDIAL_ARMOR_KNOCKBACK_PER_PIECE.get(); }
    public static void setPrimordialArmorKnockbackPerPiece(double value) { PRIMORDIAL_ARMOR_KNOCKBACK_PER_PIECE.set(value); }

    public static int fallenKingCrownArmorValue() { return FALLEN_KING_CROWN_ARMOR_VALUE.get(); }
    public static void setFallenKingCrownArmorValue(int value) { FALLEN_KING_CROWN_ARMOR_VALUE.set(value); }

    public static double fallenKingCrownArmorToughness() { return FALLEN_KING_CROWN_ARMOR_TOUGHNESS.get(); }
    public static void setFallenKingCrownArmorToughness(double value) { FALLEN_KING_CROWN_ARMOR_TOUGHNESS.set(value); }

    public static boolean elythiaFireflyParticlesEnabled() { return ELYTHIA_FIREFLY_PARTICLES_ENABLED.get(); }
    public static void setElythiaFireflyParticlesEnabled(boolean value) { ELYTHIA_FIREFLY_PARTICLES_ENABLED.set(value); }

    public static boolean elythiaFogEnabled() { return ELYTHIA_FOG_ENABLED.get(); }
    public static void setElythiaFogEnabled(boolean value) { ELYTHIA_FOG_ENABLED.set(value); }

    public static boolean elythiaGrassWindEnabled() { return ELYTHIA_GRASS_WIND_ENABLED.get(); }
    public static void setElythiaGrassWindEnabled(boolean value) { ELYTHIA_GRASS_WIND_ENABLED.set(value); }
    public static boolean elythiaWindSoundsEnabled() { return ELYTHIA_WIND_SOUNDS_ENABLED.get(); }
    public static void setElythiaWindSoundsEnabled(boolean value) { ELYTHIA_WIND_SOUNDS_ENABLED.set(value); }
    public static boolean elythiaWindLinesEnabled() { return ELYTHIA_WIND_LINES_ENABLED.get(); }
    public static void setElythiaWindLinesEnabled(boolean value) { ELYTHIA_WIND_LINES_ENABLED.set(value); }
    public static int primordialGrassDrawDistance() { return PRIMORDIAL_GRASS_DRAW_DISTANCE.get(); }
    public static void setPrimordialGrassDrawDistance(int value) { PRIMORDIAL_GRASS_DRAW_DISTANCE.set(value); }
    public static boolean primordialGrassDynamic() { return PRIMORDIAL_GRASS_DYNAMIC.get(); }
    public static void setPrimordialGrassDynamic(boolean value) { PRIMORDIAL_GRASS_DYNAMIC.set(value); }
    public static int primordialGrassQuality() { return PRIMORDIAL_GRASS_QUALITY.get(); }
    public static void setPrimordialGrassQuality(int value) { PRIMORDIAL_GRASS_QUALITY.set(value); }
    public static void setPrimordialGrassSaver(Runnable saver) { primordialGrassSaver = saver; }
    public static void savePrimordialGrass() { primordialGrassSaver.run(); }

    public static boolean elythiaGroundMistEnabled() { return ELYTHIA_GROUND_MIST_ENABLED.get(); }
    public static void setElythiaGroundMistEnabled(boolean value) { ELYTHIA_GROUND_MIST_ENABLED.set(value); }

    public static boolean elythiaSoftCloudsEnabled() { return ELYTHIA_SOFT_CLOUDS_ENABLED.get(); }
    public static void setElythiaSoftCloudsEnabled(boolean value) { ELYTHIA_SOFT_CLOUDS_ENABLED.set(value); }
    public static boolean boatsClimbWaterSteps() { return BOATS_CLIMB_WATER_STEPS.get(); }
    public static void setBoatsClimbWaterSteps(boolean value) { BOATS_CLIMB_WATER_STEPS.set(value); }
    public static double boatWaterStepMaxHeight() { return BOAT_WATER_STEP_MAX_HEIGHT.get(); }
    public static void setBoatWaterStepMaxHeight(double value) { BOAT_WATER_STEP_MAX_HEIGHT.set(value); }
    public static boolean elythiaDreamShadowsEnabled() { return ELYTHIA_DREAM_SHADOWS_ENABLED.get(); }
    public static void setElythiaDreamShadowsEnabled(boolean value) { ELYTHIA_DREAM_SHADOWS_ENABLED.set(value); }
    public static double elythiaDreamShadowsStrength() { return ELYTHIA_DREAM_SHADOWS_STRENGTH.get(); }
    public static void setElythiaDreamShadowsStrength(double value) { ELYTHIA_DREAM_SHADOWS_STRENGTH.set(value); }
    public static boolean elythiaAlreadyDreaming() { return ELYTHIA_ALREADY_DREAMING.get(); }
    public static void setElythiaAlreadyDreaming(boolean value) { ELYTHIA_ALREADY_DREAMING.set(value); }
    public static boolean elythiaClearWater() { return ELYTHIA_CLEAR_WATER.get(); }
    public static void setElythiaClearWater(boolean value) { ELYTHIA_CLEAR_WATER.set(value); }
    public static boolean brownAntDescent() { return BROWN_ANT_DESCENT.get(); }
    public static void setBrownAntDescent(boolean value) { BROWN_ANT_DESCENT.set(value); }
    public static boolean redAntFlip() { return RED_ANT_FLIP.get(); }
    public static void setRedAntFlip(boolean value) { RED_ANT_FLIP.set(value); }
    public static boolean termiteBurrow() { return TERMITE_BURROW.get(); }
    public static void setTermiteBurrow(boolean value) { TERMITE_BURROW.set(value); }
    public static boolean rainbowAntPrism() { return RAINBOW_ANT_PRISM.get(); }
    public static void setRainbowAntPrism(boolean value) { RAINBOW_ANT_PRISM.set(value); }
    public static boolean elythiaEchoes() { return ELYTHIA_ECHOES.get(); }
    public static void setElythiaEchoes(boolean value) { ELYTHIA_ECHOES.set(value); }
    public static boolean elythiaEvents() { return ELYTHIA_EVENTS.get(); }
    public static void setElythiaEvents(boolean value) { ELYTHIA_EVENTS.set(value); }
    public static boolean elythiaRainGrowth() { return ELYTHIA_RAIN_GROWTH.get(); }
    public static void setElythiaRainGrowth(boolean value) { ELYTHIA_RAIN_GROWTH.set(value); }
    public static boolean thoraxisEvents() { return THORAXIS_EVENTS.get(); }
    public static void setThoraxisEvents(boolean value) { THORAXIS_EVENTS.set(value); }

    public static boolean throwbackZonesEnabled() { return THROWBACK_ZONES_ENABLED.get(); }
    public static void setThrowbackZonesEnabled(boolean value) { THROWBACK_ZONES_ENABLED.set(value); }
    public static int throwbackTorchRadius() { return THROWBACK_TORCH_RADIUS.get(); }
    public static void setThrowbackTorchRadius(int value) { THROWBACK_TORCH_RADIUS.set(value); }
    public static int throwbackWildZoneMinRadius() { return THROWBACK_WILD_ZONE_MIN_RADIUS.get(); }
    public static void setThrowbackWildZoneMinRadius(int value) { THROWBACK_WILD_ZONE_MIN_RADIUS.set(value); }
    public static int throwbackWildZoneMaxRadius() { return THROWBACK_WILD_ZONE_MAX_RADIUS.get(); }
    public static void setThrowbackWildZoneMaxRadius(int value) { THROWBACK_WILD_ZONE_MAX_RADIUS.set(value); }
    public static double throwbackWildZoneChance() { return THROWBACK_WILD_ZONE_CHANCE.get(); }
    public static void setThrowbackWildZoneChance(double value) { THROWBACK_WILD_ZONE_CHANCE.set(value); }
    public static boolean throwbackNoAttackCooldown() { return THROWBACK_NO_ATTACK_COOLDOWN.get(); }
    public static void setThrowbackNoAttackCooldown(boolean value) { THROWBACK_NO_ATTACK_COOLDOWN.set(value); }
    public static boolean throwbackClassicHurtSound() { return THROWBACK_CLASSIC_HURT_SOUND.get(); }
    public static void setThrowbackClassicHurtSound(boolean value) { THROWBACK_CLASSIC_HURT_SOUND.set(value); }
    public static boolean throwbackClassicFood() { return THROWBACK_CLASSIC_FOOD.get(); }
    public static void setThrowbackClassicFood(boolean value) { THROWBACK_CLASSIC_FOOD.set(value); }
    public static boolean throwbackClassicMusic() { return THROWBACK_CLASSIC_MUSIC.get(); }
    public static void setThrowbackClassicMusic(boolean value) { THROWBACK_CLASSIC_MUSIC.set(value); }
    public static boolean throwbackDenseFog() { return THROWBACK_DENSE_FOG.get(); }
    public static void setThrowbackDenseFog(boolean value) { THROWBACK_DENSE_FOG.set(value); }
    public static boolean throwbackDreamHaze() { return THROWBACK_DREAM_HAZE.get(); }
    public static void setThrowbackDreamHaze(boolean value) { THROWBACK_DREAM_HAZE.set(value); }
    public static double throwbackDreamStrength() { return THROWBACK_DREAM_STRENGTH.get(); }
    public static void setThrowbackDreamStrength(double value) { THROWBACK_DREAM_STRENGTH.set(value); }
    public static boolean throwbackAfterimages() { return THROWBACK_AFTERIMAGES.get(); }
    public static void setThrowbackAfterimages(boolean value) { THROWBACK_AFTERIMAGES.set(value); }

    public static int bloodCrystalArmorShieldRechargeTicks() { return BLOOD_CRYSTAL_ARMOR_SHIELD_RECHARGE_TICKS.get(); }
    public static void setBloodCrystalArmorShieldRechargeTicks(int v) { BLOOD_CRYSTAL_ARMOR_SHIELD_RECHARGE_TICKS.set(v); }

    public static int bloodCrystalAppleShieldCount() { return BLOOD_CRYSTAL_APPLE_SHIELD_COUNT.get(); }
    public static void setBloodCrystalAppleShieldCount(int v) { BLOOD_CRYSTAL_APPLE_SHIELD_COUNT.set(v); }

    public static int bloodCrystalHelmetDefense() { return BLOOD_CRYSTAL_HELMET_DEFENSE.get(); }
    public static void setBloodCrystalHelmetDefense(int v) { BLOOD_CRYSTAL_HELMET_DEFENSE.set(v); }
    public static int bloodCrystalChestplateDefense() { return BLOOD_CRYSTAL_CHESTPLATE_DEFENSE.get(); }
    public static void setBloodCrystalChestplateDefense(int v) { BLOOD_CRYSTAL_CHESTPLATE_DEFENSE.set(v); }
    public static int bloodCrystalLeggingsDefense() { return BLOOD_CRYSTAL_LEGGINGS_DEFENSE.get(); }
    public static void setBloodCrystalLeggingsDefense(int v) { BLOOD_CRYSTAL_LEGGINGS_DEFENSE.set(v); }
    public static int bloodCrystalBootsDefense() { return BLOOD_CRYSTAL_BOOTS_DEFENSE.get(); }
    public static void setBloodCrystalBootsDefense(int v) { BLOOD_CRYSTAL_BOOTS_DEFENSE.set(v); }
    public static double bloodCrystalArmorToughness() { return BLOOD_CRYSTAL_ARMOR_TOUGHNESS.get(); }
    public static void setBloodCrystalArmorToughness(double v) { BLOOD_CRYSTAL_ARMOR_TOUGHNESS.set(v); }
    public static int bloodCrystalHelmetDurability() { return BLOOD_CRYSTAL_HELMET_DURABILITY.get(); }
    public static void setBloodCrystalHelmetDurability(int v) { BLOOD_CRYSTAL_HELMET_DURABILITY.set(v); }
    public static int bloodCrystalChestplateDurability() { return BLOOD_CRYSTAL_CHESTPLATE_DURABILITY.get(); }
    public static void setBloodCrystalChestplateDurability(int v) { BLOOD_CRYSTAL_CHESTPLATE_DURABILITY.set(v); }
    public static int bloodCrystalLeggingsDurability() { return BLOOD_CRYSTAL_LEGGINGS_DURABILITY.get(); }
    public static void setBloodCrystalLeggingsDurability(int v) { BLOOD_CRYSTAL_LEGGINGS_DURABILITY.set(v); }
    public static int bloodCrystalBootsDurability() { return BLOOD_CRYSTAL_BOOTS_DURABILITY.get(); }
    public static void setBloodCrystalBootsDurability(int v) { BLOOD_CRYSTAL_BOOTS_DURABILITY.set(v); }

    public static int bloodCrystalAppleDurationTicks() { return BLOOD_CRYSTAL_APPLE_DURATION_TICKS.get(); }
    public static void setBloodCrystalAppleDurationTicks(int v) { BLOOD_CRYSTAL_APPLE_DURATION_TICKS.set(v); }

    public static int bloodCrystalAppleShieldRechargeTicks() { return BLOOD_CRYSTAL_APPLE_SHIELD_RECHARGE_TICKS.get(); }
    public static void setBloodCrystalAppleShieldRechargeTicks(int v) { BLOOD_CRYSTAL_APPLE_SHIELD_RECHARGE_TICKS.set(v); }

    public static int bloodCrystalHardMaxShields() { return BLOOD_CRYSTAL_HARD_MAX_SHIELDS.get(); }
    public static void setBloodCrystalHardMaxShields(int v) { BLOOD_CRYSTAL_HARD_MAX_SHIELDS.set(v); }

    public static double toreterrorHealth() { return TORETERROR_HEALTH.get(); }
    public static void setToreterrorHealth(double v) { TORETERROR_HEALTH.set(v); }
    public static double toreterrorJumpAttackDamage() { return TORETERROR_JUMP_ATTACK_DAMAGE.get(); }
    public static void setToreterrorJumpAttackDamage(double v) { TORETERROR_JUMP_ATTACK_DAMAGE.set(v); }
    public static double toreterrorJumpAttackKnockback() { return TORETERROR_JUMP_ATTACK_KNOCKBACK.get(); }
    public static void setToreterrorJumpAttackKnockback(double v) { TORETERROR_JUMP_ATTACK_KNOCKBACK.set(v); }
    public static double toreterrorSpinDamage() { return TORETERROR_SPIN_DAMAGE.get(); }
    public static void setToreterrorSpinDamage(double v) { TORETERROR_SPIN_DAMAGE.set(v); }
    public static double toreterrorSpinKnockback() { return TORETERROR_SPIN_KNOCKBACK.get(); }
    public static void setToreterrorSpinKnockback(double v) { TORETERROR_SPIN_KNOCKBACK.set(v); }
    public static double toreterrorProjectileDamageMultiplier() { return TORETERROR_PROJECTILE_DAMAGE_MULTIPLIER.get(); }
    public static void setToreterrorProjectileDamageMultiplier(double v) { TORETERROR_PROJECTILE_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerToreterrorHealthMultiplier() { return GLIMMER_TORETERROR_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerToreterrorHealthMultiplier(double v) { GLIMMER_TORETERROR_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerToreterrorDamageMultiplier() { return GLIMMER_TORETERROR_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerToreterrorDamageMultiplier(double v) { GLIMMER_TORETERROR_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerToreterrorCooldownMultiplier() { return GLIMMER_TORETERROR_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerToreterrorCooldownMultiplier(double v) { GLIMMER_TORETERROR_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerAlphaMantisHealthMultiplier() { return GLIMMER_ALPHA_MANTIS_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerAlphaMantisHealthMultiplier(double v) { GLIMMER_ALPHA_MANTIS_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerAlphaMantisDamageMultiplier() { return GLIMMER_ALPHA_MANTIS_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerAlphaMantisDamageMultiplier(double v) { GLIMMER_ALPHA_MANTIS_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerAlphaMantisCooldownMultiplier() { return GLIMMER_ALPHA_MANTIS_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerAlphaMantisCooldownMultiplier(double v) { GLIMMER_ALPHA_MANTIS_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerEmperorScorpionHealthMultiplier() { return GLIMMER_EMPEROR_SCORPION_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerEmperorScorpionHealthMultiplier(double v) { GLIMMER_EMPEROR_SCORPION_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerEmperorScorpionDamageMultiplier() { return GLIMMER_EMPEROR_SCORPION_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerEmperorScorpionDamageMultiplier(double v) { GLIMMER_EMPEROR_SCORPION_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerEmperorScorpionCooldownMultiplier() { return GLIMMER_EMPEROR_SCORPION_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerEmperorScorpionCooldownMultiplier(double v) { GLIMMER_EMPEROR_SCORPION_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerBrutalflyHealthMultiplier() { return GLIMMER_BRUTALFLY_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerBrutalflyHealthMultiplier(double v) { GLIMMER_BRUTALFLY_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerBrutalflyDamageMultiplier() { return GLIMMER_BRUTALFLY_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerBrutalflyDamageMultiplier(double v) { GLIMMER_BRUTALFLY_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerBrutalflyCooldownMultiplier() { return GLIMMER_BRUTALFLY_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerBrutalflyCooldownMultiplier(double v) { GLIMMER_BRUTALFLY_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerHerculesBeetleHealthMultiplier() { return GLIMMER_HERCULES_BEETLE_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerHerculesBeetleHealthMultiplier(double v) { GLIMMER_HERCULES_BEETLE_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerHerculesBeetleDamageMultiplier() { return GLIMMER_HERCULES_BEETLE_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerHerculesBeetleDamageMultiplier(double v) { GLIMMER_HERCULES_BEETLE_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerHerculesBeetleCooldownMultiplier() { return GLIMMER_HERCULES_BEETLE_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerHerculesBeetleCooldownMultiplier(double v) { GLIMMER_HERCULES_BEETLE_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerKrakenHealthMultiplier() { return GLIMMER_KRAKEN_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerKrakenHealthMultiplier(double v) { GLIMMER_KRAKEN_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerKrakenDamageMultiplier() { return GLIMMER_KRAKEN_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerKrakenDamageMultiplier(double v) { GLIMMER_KRAKEN_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerKrakenCooldownMultiplier() { return GLIMMER_KRAKEN_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerKrakenCooldownMultiplier(double v) { GLIMMER_KRAKEN_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerKingHealthMultiplier() { return GLIMMER_KING_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerKingHealthMultiplier(double v) { GLIMMER_KING_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerKingDamageMultiplier() { return GLIMMER_KING_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerKingDamageMultiplier(double v) { GLIMMER_KING_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerKingCooldownMultiplier() { return GLIMMER_KING_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerKingCooldownMultiplier(double v) { GLIMMER_KING_COOLDOWN_MULTIPLIER.set(v); }
    public static double glimmerQueenHealthMultiplier() { return GLIMMER_QUEEN_HEALTH_MULTIPLIER.get(); }
    public static void setGlimmerQueenHealthMultiplier(double v) { GLIMMER_QUEEN_HEALTH_MULTIPLIER.set(v); }
    public static double glimmerQueenDamageMultiplier() { return GLIMMER_QUEEN_DAMAGE_MULTIPLIER.get(); }
    public static void setGlimmerQueenDamageMultiplier(double v) { GLIMMER_QUEEN_DAMAGE_MULTIPLIER.set(v); }
    public static double glimmerQueenCooldownMultiplier() { return GLIMMER_QUEEN_COOLDOWN_MULTIPLIER.get(); }
    public static void setGlimmerQueenCooldownMultiplier(double v) { GLIMMER_QUEEN_COOLDOWN_MULTIPLIER.set(v); }
    public static double waterBombDamage() { return WATER_BOMB_DAMAGE.get(); }
    public static void setWaterBombDamage(double v) { WATER_BOMB_DAMAGE.set(v); }
    public static int waterBombLifetimeTicks() { return WATER_BOMB_LIFETIME_TICKS.get(); }
    public static void setWaterBombLifetimeTicks(int v) { WATER_BOMB_LIFETIME_TICKS.set(v); }
    public static double waterBombGravity() { return WATER_BOMB_GRAVITY.get(); }
    public static void setWaterBombGravity(double v) { WATER_BOMB_GRAVITY.set(v); }
    public static double waterBombKnockback() { return WATER_BOMB_KNOCKBACK.get(); }
    public static void setWaterBombKnockback(double v) { WATER_BOMB_KNOCKBACK.set(v); }

    public static double crawlingBlightHealth() { return CRAWLING_BLIGHT_HEALTH.get(); }
    public static void setCrawlingBlightHealth(double v) { CRAWLING_BLIGHT_HEALTH.set(v); }
    public static double crawlingBlightAttackDamage() { return CRAWLING_BLIGHT_ATTACK_DAMAGE.get(); }
    public static void setCrawlingBlightAttackDamage(double v) { CRAWLING_BLIGHT_ATTACK_DAMAGE.set(v); }
    public static double skulkingFrightHealth() { return SKULKING_FRIGHT_HEALTH.get(); }
    public static void setSkulkingFrightHealth(double v) { SKULKING_FRIGHT_HEALTH.set(v); }
    public static double skulkingFrightAttackDamage() { return SKULKING_FRIGHT_ATTACK_DAMAGE.get(); }
    public static void setSkulkingFrightAttackDamage(double v) { SKULKING_FRIGHT_ATTACK_DAMAGE.set(v); }
    public static double manticoreHealth() { return MANTICORE_HEALTH.get(); }
    public static void setManticoreHealth(double v) { MANTICORE_HEALTH.set(v); }
    public static double manticoreAttackDamage() { return MANTICORE_ATTACK_DAMAGE.get(); }
    public static void setManticoreAttackDamage(double v) { MANTICORE_ATTACK_DAMAGE.set(v); }
    public static int manticoreStingPoisonTicks() { return MANTICORE_STING_POISON_TICKS.get(); }
    public static void setManticoreStingPoisonTicks(int v) { MANTICORE_STING_POISON_TICKS.set(v); }
    public static int queenManticoreCap() { return QUEEN_MANTICORE_CAP.get(); }
    public static void setQueenManticoreCap(int v) { QUEEN_MANTICORE_CAP.set(v); }
    public static int queenManticoreSummonCooldownTicks() { return QUEEN_MANTICORE_SUMMON_COOLDOWN_TICKS.get(); }
    public static void setQueenManticoreSummonCooldownTicks(int v) { QUEEN_MANTICORE_SUMMON_COOLDOWN_TICKS.set(v); }
    public static int queenManticoreSummonCount() { return QUEEN_MANTICORE_SUMMON_COUNT.get(); }
    public static void setQueenManticoreSummonCount(int v) { QUEEN_MANTICORE_SUMMON_COUNT.set(v); }
    public static double queenManticoreSummonRange() { return QUEEN_MANTICORE_SUMMON_RANGE.get(); }
    public static void setQueenManticoreSummonRange(double v) { QUEEN_MANTICORE_SUMMON_RANGE.set(v); }
    public static double queenBeamDamage() { return QUEEN_BEAM_DAMAGE.get(); }
    public static void setQueenBeamDamage(double v) { QUEEN_BEAM_DAMAGE.set(v); }
    public static double queenBeamRange() { return QUEEN_BEAM_RANGE.get(); }
    public static void setQueenBeamRange(double v) { QUEEN_BEAM_RANGE.set(v); }
    public static double queenBeamMinimumRange() { return QUEEN_BEAM_MINIMUM_RANGE.get(); }
    public static void setQueenBeamMinimumRange(double v) { QUEEN_BEAM_MINIMUM_RANGE.set(v); }
    public static int queenBeamDurationTicks() { return QUEEN_BEAM_DURATION_TICKS.get(); }
    public static void setQueenBeamDurationTicks(int v) { QUEEN_BEAM_DURATION_TICKS.set(v); }
    public static int queenBeamWindupTicks() { return QUEEN_BEAM_WINDUP_TICKS.get(); }
    public static void setQueenBeamWindupTicks(int v) { QUEEN_BEAM_WINDUP_TICKS.set(v); }
    public static int queenBeamTravelTicks() { return QUEEN_BEAM_TRAVEL_TICKS.get(); }
    public static void setQueenBeamTravelTicks(int v) { QUEEN_BEAM_TRAVEL_TICKS.set(v); }
    public static int queenBeamCooldownTicks() { return QUEEN_BEAM_COOLDOWN_TICKS.get(); }
    public static void setQueenBeamCooldownTicks(int v) { QUEEN_BEAM_COOLDOWN_TICKS.set(v); }
    public static double queenBeamTracking() { return QUEEN_BEAM_TRACKING.get(); }
    public static void setQueenBeamTracking(double v) { QUEEN_BEAM_TRACKING.set(v); }
    public static double queenBeamTerrainRadius() { return QUEEN_BEAM_TERRAIN_RADIUS.get(); }
    public static void setQueenBeamTerrainRadius(double v) { QUEEN_BEAM_TERRAIN_RADIUS.set(v); }
    public static int queenBeamTerrainCap() { return QUEEN_BEAM_TERRAIN_CAP.get(); }
    public static void setQueenBeamTerrainCap(int v) { QUEEN_BEAM_TERRAIN_CAP.set(v); }
    public static int queenBeamPhaseOneCap() { return QUEEN_BEAM_PHASE_ONE_CAP.get(); }
    public static void setQueenBeamPhaseOneCap(int v) { QUEEN_BEAM_PHASE_ONE_CAP.set(v); }
    public static int queenBeamPhaseTwoCap() { return QUEEN_BEAM_PHASE_TWO_CAP.get(); }
    public static void setQueenBeamPhaseTwoCap(int v) { QUEEN_BEAM_PHASE_TWO_CAP.set(v); }
    public static int queenBeamPhaseThreeCap() { return QUEEN_BEAM_PHASE_THREE_CAP.get(); }
    public static void setQueenBeamPhaseThreeCap(int v) { QUEEN_BEAM_PHASE_THREE_CAP.set(v); }
    public static double queenBeamPhaseThreeMaxVolleyChance() { return QUEEN_BEAM_PHASE_THREE_MAX_VOLLEY_CHANCE.get(); }
    public static void setQueenBeamPhaseThreeMaxVolleyChance(double v) { QUEEN_BEAM_PHASE_THREE_MAX_VOLLEY_CHANCE.set(v); }
    public static double kingBeamDamage() { return KING_BEAM_DAMAGE.get(); }
    public static void setKingBeamDamage(double v) { KING_BEAM_DAMAGE.set(v); }
    public static double kingBeamRange() { return KING_BEAM_RANGE.get(); }
    public static void setKingBeamRange(double v) { KING_BEAM_RANGE.set(v); }
    public static double kingBeamMinimumRange() { return KING_BEAM_MINIMUM_RANGE.get(); }
    public static void setKingBeamMinimumRange(double v) { KING_BEAM_MINIMUM_RANGE.set(v); }
    public static int kingBeamDurationTicks() { return KING_BEAM_DURATION_TICKS.get(); }
    public static void setKingBeamDurationTicks(int v) { KING_BEAM_DURATION_TICKS.set(v); }
    public static int kingBeamWindupTicks() { return KING_BEAM_WINDUP_TICKS.get(); }
    public static void setKingBeamWindupTicks(int v) { KING_BEAM_WINDUP_TICKS.set(v); }
    public static int kingBeamTravelTicks() { return KING_BEAM_TRAVEL_TICKS.get(); }
    public static void setKingBeamTravelTicks(int v) { KING_BEAM_TRAVEL_TICKS.set(v); }
    public static int kingBeamCooldownTicks() { return KING_BEAM_COOLDOWN_TICKS.get(); }
    public static void setKingBeamCooldownTicks(int v) { KING_BEAM_COOLDOWN_TICKS.set(v); }
    public static int kingBeamVolleyGapTicks() { return KING_BEAM_VOLLEY_GAP_TICKS.get(); }
    public static void setKingBeamVolleyGapTicks(int v) { KING_BEAM_VOLLEY_GAP_TICKS.set(v); }
    public static int queenBeamVolleyGapTicks() { return QUEEN_BEAM_VOLLEY_GAP_TICKS.get(); }
    public static void setQueenBeamVolleyGapTicks(int v) { QUEEN_BEAM_VOLLEY_GAP_TICKS.set(v); }
    public static double kingBeamTracking() { return KING_BEAM_TRACKING.get(); }
    public static void setKingBeamTracking(double v) { KING_BEAM_TRACKING.set(v); }
    public static double kingBeamTerrainRadius() { return KING_BEAM_TERRAIN_RADIUS.get(); }
    public static void setKingBeamTerrainRadius(double v) { KING_BEAM_TERRAIN_RADIUS.set(v); }
    public static int kingBeamTerrainCap() { return KING_BEAM_TERRAIN_CAP.get(); }
    public static void setKingBeamTerrainCap(int v) { KING_BEAM_TERRAIN_CAP.set(v); }
    public static int royalDecreeCooldownTicks() { return ROYAL_DECREE_COOLDOWN_TICKS.get(); }
    public static void setRoyalDecreeCooldownTicks(int v) { ROYAL_DECREE_COOLDOWN_TICKS.set(v); }
    public static int royalDecreeViolationPenaltyTicks() { return ROYAL_DECREE_VIOLATION_PENALTY_TICKS.get(); }
    public static void setRoyalDecreeViolationPenaltyTicks(int v) { ROYAL_DECREE_VIOLATION_PENALTY_TICKS.set(v); }
    public static double royalDecreeWarningDamage() { return ROYAL_DECREE_WARNING_DAMAGE.get(); }
    public static void setRoyalDecreeWarningDamage(double v) { ROYAL_DECREE_WARNING_DAMAGE.set(v); }
    public static int royalFavorTicks() { return ROYAL_FAVOR_TICKS.get(); }
    public static void setRoyalFavorTicks(int v) { ROYAL_FAVOR_TICKS.set(v); }
    public static double royalFavorDamageMultiplier() { return ROYAL_FAVOR_DAMAGE_MULTIPLIER.get(); }
    public static void setRoyalFavorDamageMultiplier(double v) { ROYAL_FAVOR_DAMAGE_MULTIPLIER.set(v); }
    public static int kingStompWindupTicks() { return KING_STOMP_WINDUP_TICKS.get(); }
    public static void setKingStompWindupTicks(int v) { KING_STOMP_WINDUP_TICKS.set(v); }
    public static double kingStompRadius() { return KING_STOMP_RADIUS.get(); }
    public static void setKingStompRadius(double v) { KING_STOMP_RADIUS.set(v); }
    public static double royalDecreeDurationMultiplier() { return ROYAL_DECREE_DURATION_MULTIPLIER.get(); }
    public static void setRoyalDecreeDurationMultiplier(double v) { ROYAL_DECREE_DURATION_MULTIPLIER.set(v); }
    public static double royalCloseQuartersRadius() { return ROYAL_CLOSE_QUARTERS_RADIUS.get(); }
    public static void setRoyalCloseQuartersRadius(double v) { ROYAL_CLOSE_QUARTERS_RADIUS.set(v); }
    public static double royalComeNoCloserRadius() { return ROYAL_COME_NO_CLOSER_RADIUS.get(); }
    public static void setRoyalComeNoCloserRadius(double v) { ROYAL_COME_NO_CLOSER_RADIUS.set(v); }
    public static double royalStandYourGroundDrift() { return ROYAL_STAND_YOUR_GROUND_DRIFT.get(); }
    public static void setRoyalStandYourGroundDrift(double v) { ROYAL_STAND_YOUR_GROUND_DRIFT.set(v); }
    public static int kingRoyalMusterCooldownTicks() { return KING_ROYAL_MUSTER_COOLDOWN_TICKS.get(); }
    public static void setKingRoyalMusterCooldownTicks(int v) { KING_ROYAL_MUSTER_COOLDOWN_TICKS.set(v); }
    public static int kingRoyalMusterWindupTicks() { return KING_ROYAL_MUSTER_WINDUP_TICKS.get(); }
    public static void setKingRoyalMusterWindupTicks(int v) { KING_ROYAL_MUSTER_WINDUP_TICKS.set(v); }
    public static int kingRoyalMusterDurationTicks() { return KING_ROYAL_MUSTER_DURATION_TICKS.get(); }
    public static void setKingRoyalMusterDurationTicks(int v) { KING_ROYAL_MUSTER_DURATION_TICKS.set(v); }
    public static double kingRoyalMusterRadius() { return KING_ROYAL_MUSTER_RADIUS.get(); }
    public static void setKingRoyalMusterRadius(double v) { KING_ROYAL_MUSTER_RADIUS.set(v); }
    public static int kingRoyalMusterCap() { return KING_ROYAL_MUSTER_CAP.get(); }
    public static void setKingRoyalMusterCap(int v) { KING_ROYAL_MUSTER_CAP.set(v); }
    public static double jerryInfantHealth() { return JERRY_INFANT_HEALTH.get(); }
    public static void setJerryInfantHealth(double v) { JERRY_INFANT_HEALTH.set(v); }
    public static double jerryInfantAttackDamage() { return JERRY_INFANT_ATTACK_DAMAGE.get(); }
    public static void setJerryInfantAttackDamage(double v) { JERRY_INFANT_ATTACK_DAMAGE.set(v); }
    public static double jerryMatureHealth() { return JERRY_MATURE_HEALTH.get(); }
    public static void setJerryMatureHealth(double v) { JERRY_MATURE_HEALTH.set(v); }
    public static double jerryMatureAttackDamage() { return JERRY_MATURE_ATTACK_DAMAGE.get(); }
    public static void setJerryMatureAttackDamage(double v) { JERRY_MATURE_ATTACK_DAMAGE.set(v); }
    public static double jerryAlphaHealth() { return JERRY_ALPHA_HEALTH.get(); }
    public static void setJerryAlphaHealth(double v) { JERRY_ALPHA_HEALTH.set(v); }
    public static double jerryAlphaAttackDamage() { return JERRY_ALPHA_ATTACK_DAMAGE.get(); }
    public static void setJerryAlphaAttackDamage(double v) { JERRY_ALPHA_ATTACK_DAMAGE.set(v); }
    public static double jerryGammaHealth() { return JERRY_GAMMA_HEALTH.get(); }
    public static void setJerryGammaHealth(double v) { JERRY_GAMMA_HEALTH.set(v); }
    public static double jerryGammaAttackDamage() { return JERRY_GAMMA_ATTACK_DAMAGE.get(); }
    public static void setJerryGammaAttackDamage(double v) { JERRY_GAMMA_ATTACK_DAMAGE.set(v); }
    public static double cheepHealth() { return CHEEP_HEALTH.get(); }
    public static void setCheepHealth(double v) { CHEEP_HEALTH.set(v); }
    public static double cheepAttackDamage() { return CHEEP_ATTACK_DAMAGE.get(); }
    public static void setCheepAttackDamage(double v) { CHEEP_ATTACK_DAMAGE.set(v); }
    public static double dorrieHealth() { return DORRIE_HEALTH.get(); }
    public static double herculesBeetleHealth() { return HERCULES_BEETLE_HEALTH.get(); }
    public static void setHerculesBeetleHealth(double v) { HERCULES_BEETLE_HEALTH.set(v); }
    public static double herculesBeetleAttackDamage() { return HERCULES_BEETLE_ATTACK_DAMAGE.get(); }
    public static void setHerculesBeetleAttackDamage(double v) { HERCULES_BEETLE_ATTACK_DAMAGE.set(v); }
    public static double herculesBeetleChargeDamage() { return HERCULES_BEETLE_CHARGE_DAMAGE.get(); }
    public static void setHerculesBeetleChargeDamage(double v) { HERCULES_BEETLE_CHARGE_DAMAGE.set(v); }
    public static void setDorrieHealth(double v) { DORRIE_HEALTH.set(v); }
    public static double ouranwoodDeerHealth() { return OURANWOOD_DEER_HEALTH.get(); }
    public static void setOuranwoodDeerHealth(double v) { OURANWOOD_DEER_HEALTH.set(v); }
    public static double glimmerHealth() { return GLIMMER_HEALTH.get(); }
    public static void setGlimmerHealth(double v) { GLIMMER_HEALTH.set(v); }

    public static double lucidArmorToughness() { return lucidArmorToughness; }
    public static double flytrapArmorToughness() { return flytrapArmorToughness; }
    public static double basiliskArmorToughness() { return basiliskArmorToughness; }
    public static double nightmareMobArmorToughness() { return nightmareMobArmorToughness; }
    public static double alphaMantisArmorToughness() { return alphaMantisArmorToughness; }
    public static double herculesBeetleArmorToughness() { return herculesBeetleArmorToughness; }
    public static double krakenArmorToughness() { return krakenArmorToughness; }
    public static double nightmareMobArmor() { return nightmareMobArmor; }

    public static double bossMagicPerHitCapFraction() { return bossMagicPerHitCapFraction; }
    public static int bossMagicWindowTicks() { return bossMagicWindowTicks; }
    public static double bossMagicWindowCapFraction() { return bossMagicWindowCapFraction; }
    public static double bossMagicWardReductionFraction() { return bossMagicWardReductionFraction; }
    public static int bossMagicWardDurationTicks() { return bossMagicWardDurationTicks; }
    public static int bossMagicWardTriggerBreaches() { return bossMagicWardTriggerBreaches; }
    public static List<String> magicBurstDamageNamespaces() { return magicBurstDamageNamespaces; }
}
