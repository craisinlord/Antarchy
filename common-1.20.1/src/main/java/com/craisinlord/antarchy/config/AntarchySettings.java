package com.craisinlord.antarchy.config;

import static com.craisinlord.antarchy.config.AntarchyOptions.*;

import com.craisinlord.antarchy.config.ConfigOption.StringOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class AntarchySettings {
    private static double shippedToreterrorSpinDamage = TORETERROR_SPIN_DAMAGE.defaultValue();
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

    private static double lucidArmorToughness = 2.0D;
    private static double flytrapArmorToughness = 3.0D;
    private static double basiliskArmorToughness = 5.0D;
    private static double nightmareMobArmorToughness = 5.0D;
    private static double alphaMantisArmorToughness = 4.0D;
    private static double herculesBeetleArmorToughness = 8.0D;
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
    }

    private AntarchySettings() {
    }

    private static ResourceKey<Level> dimensionKey(String id) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(id));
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

    public static boolean brownAntDescent() { return BROWN_ANT_DESCENT.get(); }
    public static boolean redAntFlip() { return RED_ANT_FLIP.get(); }
    public static boolean termiteBurrow() { return TERMITE_BURROW.get(); }
    public static boolean rainbowAntPrism() { return RAINBOW_ANT_PRISM.get(); }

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

    public static boolean glowVinesUnderLeaves() {
        return GLOW_VINES_UNDER_LEAVES.get();
    }

    public static boolean alexsCavesBiomes() {
        return ALEXS_CAVES_BIOMES.get();
    }

    public static boolean antEndPoem() {
        return ANT_END_POEM.get();
    }

    public static boolean swingThroughGrassEnabled() {
        return SWING_THROUGH_GRASS_ENABLED.get();
    }

    public static boolean boatsClimbWaterSteps() {
        return BOATS_CLIMB_WATER_STEPS.get();
    }

    public static double boatWaterStepMaxHeight() {
        return BOAT_WATER_STEP_MAX_HEIGHT.get();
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

    public static double bigAntoniaAttackDamage() {
        return BIG_ANTONIA_ATTACK_DAMAGE.get();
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

    public static int dimensionalTearLifetimeTicks() {
        return DIMENSIONAL_TEAR_LIFETIME_TICKS.get();
    }

    public static int dimensionalTearInvertedDurationTicks() {
        return DIMENSIONAL_TEAR_INVERTED_DURATION_TICKS.get();
    }

    public static int dimensionalTearEmergenceMinIntervalTicks() {
        return DIMENSIONAL_TEAR_EMERGENCE_MIN_INTERVAL_TICKS.get();
    }

    public static int dimensionalTearEmergenceMaxIntervalTicks() {
        return DIMENSIONAL_TEAR_EMERGENCE_MAX_INTERVAL_TICKS.get();
    }

    public static float dimensionalTearLucidEventChance() {
        return DIMENSIONAL_TEAR_LUCID_EVENT_CHANCE.get();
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

    public static double octopusBombAttackDamage() {
        return OCTOPUS_BOMB_ATTACK_DAMAGE.get();
    }

    public static double brutalflyHealth() {
        return BRUTALFLY_HEALTH.get();
    }

    public static double brutalflySwipeDamage() {
        return BRUTALFLY_SWIPE_DAMAGE.get();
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

    public static boolean krakenRitualEnabled() { return KRAKEN_RITUAL_ENABLED.get(); }
    public static int krakenRitualInkCost() { return KRAKEN_RITUAL_INK_COST.get(); }
    public static boolean krakenWhirlpoolEnabled() { return KRAKEN_WHIRLPOOL_ENABLED.get(); }
    public static boolean krakenSquidSpawnEnabled() {
        return KRAKEN_SQUID_SPAWN_ENABLED.get();
    }

    public static boolean krakenMassSpawnEnabled() {
        return KRAKEN_MASS_SPAWN_ENABLED.get();
    }

    public static boolean krakenRequireBadOmenToSummon() {
        return KRAKEN_REQUIRE_BAD_OMEN_TO_SUMMON.get();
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

    public static double lucidAttackRange() {
        return LUCID_ATTACK_RANGE.get();
    }

    public static double lucidPearlInvertedDurationSeconds() {
        return LUCID_PEARL_INVERTED_DURATION_SECONDS.get();
    }

    public static int corneaEarNightVisionSeconds() {
        return CORNEA_EAR_NIGHT_VISION_SECONDS.get();
    }

    public static boolean americanizingEnabled() {
        return AMERICANIZING_ENABLED.get();
    }

    public static int americanBonusNutrition() {
        return AMERICAN_BONUS_NUTRITION.get();
    }

    public static double americanBonusSaturation() {
        return AMERICAN_BONUS_SATURATION.get();
    }

    public static int americanRegenerationDurationTicks() {
        return AMERICAN_REGENERATION_DURATION_TICKS.get();
    }

    public static int americanRegenerationAmplifier() {
        return AMERICAN_REGENERATION_AMPLIFIER.get();
    }

    public static boolean entitySpecificFireOverlayEnabled() {
        return ENTITY_SPECIFIC_FIRE_OVERLAY_ENABLED.get();
    }

    public static double giantLilyPadLaunchDistance() {
        return GIANT_LILY_PAD_LAUNCH_DISTANCE.get();
    }

    public static boolean ichorWitherEnabled() {
        return ICHOR_WITHER_ENABLED.get();
    }

    public static int nightmareHelmetArmorValue() { return NIGHTMARE_HELMET_ARMOR_VALUE.get(); }

    public static int nightmareChestplateArmorValue() { return NIGHTMARE_CHESTPLATE_ARMOR_VALUE.get(); }

    public static int nightmareLeggingsArmorValue() { return NIGHTMARE_LEGGINGS_ARMOR_VALUE.get(); }

    public static int nightmareBootsArmorValue() { return NIGHTMARE_BOOTS_ARMOR_VALUE.get(); }

    public static double nightmareHelmetArmorToughness() { return NIGHTMARE_HELMET_ARMOR_TOUGHNESS.get(); }

    public static double nightmareChestplateArmorToughness() { return NIGHTMARE_CHESTPLATE_ARMOR_TOUGHNESS.get(); }

    public static double nightmareLeggingsArmorToughness() { return NIGHTMARE_LEGGINGS_ARMOR_TOUGHNESS.get(); }

    public static double nightmareBootsArmorToughness() { return NIGHTMARE_BOOTS_ARMOR_TOUGHNESS.get(); }

    public static double mogglesVisionRadius() { return MOGGLES_VISION_RADIUS.get(); }

    public static double nightmareHelmetDoubleDamageChance() { return NIGHTMARE_HELMET_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double nightmareChestplateDoubleDamageChance() { return NIGHTMARE_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double nightmareLeggingsDoubleDamageChance() { return NIGHTMARE_LEGGINGS_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double nightmareBootsDoubleDamageChance() { return NIGHTMARE_BOOTS_DOUBLE_DAMAGE_CHANCE.get(); }

    public static boolean royalArmorComesEnchanted() { return ROYAL_ARMOR_COMES_ENCHANTED.get(); }

    public static int royalArmorProtectionLevel() { return ROYAL_ARMOR_PROTECTION_LEVEL.get(); }

    public static int royalArmorEnchantability() { return ROYAL_ARMOR_ENCHANTABILITY.get(); }

    public static int royalArmorDurabilityMultiplier() { return ROYAL_ARMOR_DURABILITY_MULTIPLIER.get(); }

    public static int royalGuardianHelmetArmorValue() { return ROYAL_GUARDIAN_HELMET_ARMOR_VALUE.get(); }

    public static int royalGuardianChestplateArmorValue() { return ROYAL_GUARDIAN_CHESTPLATE_ARMOR_VALUE.get(); }

    public static int royalGuardianLeggingsArmorValue() { return ROYAL_GUARDIAN_LEGGINGS_ARMOR_VALUE.get(); }

    public static int royalGuardianBootsArmorValue() { return ROYAL_GUARDIAN_BOOTS_ARMOR_VALUE.get(); }

    public static double royalGuardianArmorToughness() { return ROYAL_GUARDIAN_ARMOR_TOUGHNESS.get(); }

    public static double royalGuardianArmorKnockbackResistance() { return ROYAL_GUARDIAN_ARMOR_KNOCKBACK_RESISTANCE.get(); }

    public static double royalGuardianHelmetNoDamageChance() { return ROYAL_GUARDIAN_HELMET_NO_DAMAGE_CHANCE.get(); }
    public static double royalGuardianChestplateNoDamageChance() { return ROYAL_GUARDIAN_CHESTPLATE_NO_DAMAGE_CHANCE.get(); }
    public static double royalGuardianLeggingsNoDamageChance() { return ROYAL_GUARDIAN_LEGGINGS_NO_DAMAGE_CHANCE.get(); }
    public static double royalGuardianBootsNoDamageChance() { return ROYAL_GUARDIAN_BOOTS_NO_DAMAGE_CHANCE.get(); }

    public static int royalAssailantHelmetArmorValue() { return ROYAL_ASSAILANT_HELMET_ARMOR_VALUE.get(); }

    public static int royalAssailantChestplateArmorValue() { return ROYAL_ASSAILANT_CHESTPLATE_ARMOR_VALUE.get(); }

    public static int royalAssailantLeggingsArmorValue() { return ROYAL_ASSAILANT_LEGGINGS_ARMOR_VALUE.get(); }

    public static int royalAssailantBootsArmorValue() { return ROYAL_ASSAILANT_BOOTS_ARMOR_VALUE.get(); }

    public static double royalAssailantArmorToughness() { return ROYAL_ASSAILANT_ARMOR_TOUGHNESS.get(); }

    public static double royalAssailantArmorKnockbackResistance() { return ROYAL_ASSAILANT_ARMOR_KNOCKBACK_RESISTANCE.get(); }

    public static double royalAssailantHelmetDoubleDamageChance() { return ROYAL_ASSAILANT_HELMET_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double royalAssailantChestplateDoubleDamageChance() { return ROYAL_ASSAILANT_CHESTPLATE_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double royalAssailantLeggingsDoubleDamageChance() { return ROYAL_ASSAILANT_LEGGINGS_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double royalAssailantBootsDoubleDamageChance() { return ROYAL_ASSAILANT_BOOTS_DOUBLE_DAMAGE_CHANCE.get(); }

    public static double royalGuardianSwordAttackDamage() { return ROYAL_GUARDIAN_SWORD_ATTACK_DAMAGE.get(); }
    public static double giantFryingPanAttackDamage() { return GIANT_FRYING_PAN_ATTACK_DAMAGE.get(); }
    public static int giantFryingPanCookTimeTicks() { return GIANT_FRYING_PAN_COOK_TIME_TICKS.get(); }

    public static double royalGuardianSwordAttackSpeed() { return ROYAL_GUARDIAN_SWORD_ATTACK_SPEED.get(); }

    public static int royalGuardianSwordElementalCooldownTicks() { return ROYAL_GUARDIAN_SWORD_ELEMENTAL_COOLDOWN_TICKS.get(); }
    public static double royalGuardianSwordFirePrimaryDamage() { return ROYAL_GUARDIAN_SWORD_FIRE_PRIMARY_DAMAGE.get(); }
    public static double royalGuardianSwordFireSplashDamage() { return ROYAL_GUARDIAN_SWORD_FIRE_SPLASH_DAMAGE.get(); }
    public static double royalGuardianSwordFrostSpikeDamage() { return ROYAL_GUARDIAN_SWORD_FROST_SPIKE_DAMAGE.get(); }
    public static double royalGuardianSwordStormPrimaryDamage() { return ROYAL_GUARDIAN_SWORD_STORM_PRIMARY_DAMAGE.get(); }
    public static double royalGuardianSwordStormJumpDamage() { return ROYAL_GUARDIAN_SWORD_STORM_JUMP_DAMAGE.get(); }
    public static int royalGuardianSwordStormMaxJumps() { return ROYAL_GUARDIAN_SWORD_STORM_MAX_JUMPS.get(); }
    public static double royalGuardianSwordStormJumpRange() { return ROYAL_GUARDIAN_SWORD_STORM_JUMP_RANGE.get(); }

    public static double royalAssailantBattleAxeAttackDamage() { return ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_DAMAGE.get(); }

    public static double royalAssailantBattleAxeAttackSpeed() { return ROYAL_ASSAILANT_BATTLE_AXE_ATTACK_SPEED.get(); }

    public static double royalWeaponAttackReachBonus() { return ROYAL_WEAPON_ATTACK_REACH_BONUS.get(); }

    public static double royalWeaponAttackKnockbackBonus() { return ROYAL_WEAPON_ATTACK_KNOCKBACK_BONUS.get(); }

    public static int royalWeaponDurability() { return ROYAL_WEAPON_DURABILITY.get(); }

    public static int royalWeaponEnchantability() { return ROYAL_WEAPON_ENCHANTABILITY.get(); }

    public static int royalGuardianShieldDurability() { return ROYAL_GUARDIAN_SHIELD_DURABILITY.get(); }

    public static double royalGuardianMusterRange() { return ROYAL_GUARDIAN_MUSTER_RANGE.get(); }
    public static int royalGuardianMusterDurationTicks() { return ROYAL_GUARDIAN_MUSTER_DURATION_TICKS.get(); }
    public static int royalGuardianMusterCooldownTicks() { return ROYAL_GUARDIAN_MUSTER_COOLDOWN_TICKS.get(); }
    public static int royalGuardianMusterMobCap() { return ROYAL_GUARDIAN_MUSTER_MOB_CAP.get(); }
    public static double royalGuardianMusterDamageReduction() { return ROYAL_GUARDIAN_MUSTER_DAMAGE_REDUCTION.get(); }
    public static double royalGuardianMusterAttackBonus() { return ROYAL_GUARDIAN_MUSTER_ATTACK_BONUS.get(); }
    public static double royalGuardianMusterSpeedBonus() { return ROYAL_GUARDIAN_MUSTER_SPEED_BONUS.get(); }
    public static double royalGuardianMusterPassiveDamageFloor() { return ROYAL_GUARDIAN_MUSTER_PASSIVE_DAMAGE_FLOOR.get(); }
    public static double royalGuardianKneelRadius() { return ROYAL_GUARDIAN_KNEEL_RADIUS.get(); }
    public static int royalGuardianKneelDurationTicks() { return ROYAL_GUARDIAN_KNEEL_DURATION_TICKS.get(); }
    public static int royalGuardianKneelCooldownTicks() { return ROYAL_GUARDIAN_KNEEL_COOLDOWN_TICKS.get(); }

    public static double royalBoltDamage() { return ROYAL_BOLT_DAMAGE.get(); }

    public static int royalEggHatchChance() { return ROYAL_EGG_HATCH_CHANCE.get(); }

    public static double princeHealth() { return PRINCE_HEALTH.get(); }
    public static double princeAttackDamage() { return PRINCE_ATTACK_DAMAGE.get(); }
    public static double princeMovementSpeed() { return PRINCE_MOVEMENT_SPEED.get(); }
    public static double princeFlyingSpeed() { return PRINCE_FLYING_SPEED.get(); }
    public static double princeArmor() { return PRINCE_ARMOR.get(); }
    public static double princeKnockbackResistance() { return PRINCE_KNOCKBACK_RESISTANCE.get(); }
    public static double princeFollowRange() { return PRINCE_FOLLOW_RANGE.get(); }

    public static double princessHealth() { return PRINCESS_HEALTH.get(); }
    public static double princessAttackDamage() { return PRINCESS_ATTACK_DAMAGE.get(); }
    public static double princessMovementSpeed() { return PRINCESS_MOVEMENT_SPEED.get(); }
    public static double princessFlyingSpeed() { return PRINCESS_FLYING_SPEED.get(); }
    public static double princessArmor() { return PRINCESS_ARMOR.get(); }
    public static double princessKnockbackResistance() { return PRINCESS_KNOCKBACK_RESISTANCE.get(); }
    public static double princessFollowRange() { return PRINCESS_FOLLOW_RANGE.get(); }

    public static double kingHealth() { return KING_HEALTH.get(); }

    public static double queenHealth() { return QUEEN_HEALTH.get(); }

    public static double kingAttackDamage() { return KING_ATTACK_DAMAGE.get(); }

    public static double queenAttackDamage() { return QUEEN_ATTACK_DAMAGE.get(); }
    public static double royalBossSoundVolume() { return ROYAL_BOSS_SOUND_VOLUME.get(); }
    public static double queenBlackHoleRadius() { return QUEEN_BLACK_HOLE_RADIUS.get(); }
    public static int queenBlackHoleActiveTicks() { return QUEEN_BLACK_HOLE_ACTIVE_TICKS.get(); }
    public static double queenBlackHolePullStrength() { return QUEEN_BLACK_HOLE_PULL_STRENGTH.get(); }
    public static int queenBlackHoleBlockSuctionCap() { return QUEEN_BLACK_HOLE_BLOCK_SUCTION_CAP.get(); }
    public static double axeBlackHoleRadius() { return AXE_BLACK_HOLE_RADIUS.get(); }
    public static int axeBlackHoleActiveTicks() { return AXE_BLACK_HOLE_ACTIVE_TICKS.get(); }
    public static double axeBlackHolePullStrength() { return AXE_BLACK_HOLE_PULL_STRENGTH.get(); }
    public static int axeBlackHoleBlockSuctionCap() { return AXE_BLACK_HOLE_BLOCK_SUCTION_CAP.get(); }
    public static double kingFireballDamage() { return KING_FIREBALL_DAMAGE.get(); }
    public static double kingFireballRadius() { return KING_FIREBALL_RADIUS.get(); }
    public static int kingFireballCooldownTicks() { return KING_FIREBALL_COOLDOWN_TICKS.get(); }
    public static double kingIceballDamage() { return KING_ICEBALL_DAMAGE.get(); }
    public static double kingIceballRadius() { return KING_ICEBALL_RADIUS.get(); }
    public static int kingIceballCooldownTicks() { return KING_ICEBALL_COOLDOWN_TICKS.get(); }
    public static double kingIceSpikeDamage() { return KING_ICE_SPIKE_DAMAGE.get(); }
    public static int kingIceSpikeCooldownTicks() { return KING_ICE_SPIKE_COOLDOWN_TICKS.get(); }
    public static int kingElementalTerrainCap() { return KING_ELEMENTAL_TERRAIN_CAP.get(); }

    public static double royalBossArmor() { return ROYAL_BOSS_ARMOR.get(); }
    public static double kingArmor() { return KING_ARMOR.get(); }

    public static double royalBossFollowRange() { return ROYAL_BOSS_FOLLOW_RANGE.get(); }

    public static double royalBossMovementSpeed() { return ROYAL_BOSS_MOVEMENT_SPEED.get(); }

    public static double royalBossKnockbackResistance() { return ROYAL_BOSS_KNOCKBACK_RESISTANCE.get(); }

    public static double royalBossStepHeight() { return ROYAL_BOSS_STEP_HEIGHT.get(); }

    public static double royalBossMaxSingleHitDamage() { return ROYAL_BOSS_MAX_SINGLE_HIT_DAMAGE.get(); }

    public static double royalBossHitOverflowRate() { return ROYAL_BOSS_HIT_OVERFLOW_RATE.get(); }

    public static double royalBossBiteReach() { return ROYAL_BOSS_BITE_REACH.get(); }

    public static double royalBossBiteDamageMultiplier() { return ROYAL_BOSS_BITE_DAMAGE_MULTIPLIER.get(); }

    public static int royalBossBiteCooldownTicks() { return ROYAL_BOSS_BITE_COOLDOWN_TICKS.get(); }
    public static boolean royalBossMultiplayerScalingEnabled() { return ROYAL_BOSS_MULTIPLAYER_SCALING_ENABLED.get(); }
    public static int royalBossScalingMaxPlayers() { return ROYAL_BOSS_SCALING_MAX_PLAYERS.get(); }
    public static double royalBossHealthPerAdditionalPlayer() { return ROYAL_BOSS_HEALTH_PER_ADDITIONAL_PLAYER.get(); }
    public static double royalBossDamagePerAdditionalPlayer() { return ROYAL_BOSS_DAMAGE_PER_ADDITIONAL_PLAYER.get(); }
    public static double royalBoundaryRadius() { return ROYAL_BOUNDARY_RADIUS.get(); }
    public static double royalBoundaryWarningRadius() { return ROYAL_BOUNDARY_WARNING_RADIUS.get(); }
    public static int royalBoundaryGraceTicks() { return ROYAL_BOUNDARY_GRACE_TICKS.get(); }

    public static double nightmareSwordBaseDamage() { return NIGHTMARE_SWORD_BASE_DAMAGE.get(); }

    public static double nightmareSwordScalingFactor() { return NIGHTMARE_SWORD_SCALING_FACTOR.get(); }

    public static boolean basiliskPetrifyingGazeEnabled() {
        return BASILISK_PETRIFYING_GAZE_ENABLED.get();
    }

    public static int basiliskSpawnMaxLightLevel() {
        return BASILISK_SPAWN_MAX_LIGHT_LEVEL.get();
    }

    public static double basiliskHealth() { return BASILISK_HEALTH.get(); }

    public static double basiliskAttackDamage() { return BASILISK_ATTACK_DAMAGE.get(); }

    public static double basiliskMovementSpeed() { return BASILISK_MOVEMENT_SPEED.get(); }

    public static double basiliskArmor() { return BASILISK_ARMOR.get(); }

    public static double basiliskKnockbackResistance() { return BASILISK_KNOCKBACK_RESISTANCE.get(); }

    public static double basiliskFollowRange() { return BASILISK_FOLLOW_RANGE.get(); }

    public static int basiliskXpReward() { return BASILISK_XP_REWARD.get(); }

    public static int basiliskPlayerParalyzeTicks() { return BASILISK_PLAYER_PARALYZE_TICKS.get(); }

    public static int basiliskPreyPetrifyCooldownTicks() { return BASILISK_PREY_PETRIFY_COOLDOWN_TICKS.get(); }

    public static double basiliskPreyPetrifyRange() { return BASILISK_PREY_PETRIFY_RANGE.get(); }

    public static int basiliskPreyPetrifyTicks() { return BASILISK_PREY_PETRIFY_TICKS.get(); }

    public static boolean diamondMinecartEnabled() { return DIAMOND_MINECART_ENABLED.get(); }

    public static boolean diamondMinecartPlacesRails() { return DIAMOND_MINECART_PLACES_RAILS.get(); }

    public static double diamondMinecartCruiseSpeed() { return DIAMOND_MINECART_CRUISE_SPEED.get(); }

    public static double diamondMinecartMaxSpeed() { return DIAMOND_MINECART_MAX_SPEED.get(); }

    public static double diamondMinecartAcceleration() { return DIAMOND_MINECART_ACCELERATION.get(); }

    public static double diamondMinecartDeceleration() { return DIAMOND_MINECART_DECELERATION.get(); }

    public static double diamondMinecartCoastDeceleration() { return DIAMOND_MINECART_COAST_DECELERATION.get(); }

    public static boolean diamondMinecartMobDamageEnabled() { return DIAMOND_MINECART_MOB_DAMAGE_ENABLED.get(); }

    public static double diamondMinecartMaxMobDamage() { return DIAMOND_MINECART_MAX_MOB_DAMAGE.get(); }

    public static double hoverboardMaxSpeed() { return HOVERBOARD_MAX_SPEED.get(); }

    public static double hoverboardAcceleration() { return HOVERBOARD_ACCELERATION.get(); }

    public static boolean dreadHallucinationSoundsEnabled() {
        return DREAD_HALLUCINATION_SOUNDS_ENABLED.get();
    }

    public static double dreadHallucinationSoundMinInterval() {
        return DREAD_HALLUCINATION_SOUND_MIN_INTERVAL.get();
    }

    public static double dreadHallucinationSoundMaxInterval() {
        return DREAD_HALLUCINATION_SOUND_MAX_INTERVAL.get();
    }

    public static boolean dreadHallucinationMobsEnabled() {
        return DREAD_HALLUCINATION_MOBS_ENABLED.get();
    }

    public static double dreadHallucinationMobMinInterval() {
        return DREAD_HALLUCINATION_MOB_MIN_INTERVAL.get();
    }

    public static double dreadHallucinationMobMaxInterval() {
        return DREAD_HALLUCINATION_MOB_MAX_INTERVAL.get();
    }

    public static double brownAntMovementSpeed() { return BROWN_ANT_MOVEMENT_SPEED.get(); }

    public static double redAntMovementSpeed() { return RED_ANT_MOVEMENT_SPEED.get(); }

    public static double rainbowAntMovementSpeed() { return RAINBOW_ANT_MOVEMENT_SPEED.get(); }

    public static double termiteMovementSpeed() { return TERMITE_MOVEMENT_SPEED.get(); }

    public static double brownAntAttackDamage() { return BROWN_ANT_ATTACK_DAMAGE.get(); }

    public static double rainbowAntAttackDamage() { return RAINBOW_ANT_ATTACK_DAMAGE.get(); }

    public static double termiteAttackDamage() { return TERMITE_ATTACK_DAMAGE.get(); }

    public static double flyingSquirrelHealth() { return FLYING_SQUIRREL_HEALTH.get(); }

    public static double flyingSquirrelMovementSpeed() { return FLYING_SQUIRREL_MOVEMENT_SPEED.get(); }

    public static double caterpillarHealth() { return CATERPILLAR_HEALTH.get(); }

    public static double caterpillarMovementSpeed() { return CATERPILLAR_MOVEMENT_SPEED.get(); }

    public static double caterpillarPupationTimeSeconds() { return CATERPILLAR_PUPATION_TIME_SECONDS.get(); }
    public static int caterpillarPupationTimeTicks() { return Math.max(1, (int)Math.round(CATERPILLAR_PUPATION_TIME_SECONDS.get() * 20.0D)); }

    public static double hushweedSporeLifetimeSeconds() { return HUSHWEED_SPORE_LIFETIME_SECONDS.get(); }
    public static int hushweedSporeLifetimeTicks() { return Math.max(1, (int)Math.round(HUSHWEED_SPORE_LIFETIME_SECONDS.get() * 20.0D)); }

    public static double butterflyHealth() { return BUTTERFLY_HEALTH.get(); }

    public static double butterflyMovementSpeed() { return BUTTERFLY_MOVEMENT_SPEED.get(); }

    public static double butterflyFlyingSpeed() { return BUTTERFLY_FLYING_SPEED.get(); }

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

    public static double scorpionWhipBaseDamage() { return SCORPION_WHIP_BASE_DAMAGE.get(); }

    public static double scorpionWhipReachBonus() { return SCORPION_WHIP_REACH_BONUS.get(); }

    public static int scorpionWhipPoisonDurationTicks() { return SCORPION_WHIP_POISON_DURATION_TICKS.get(); }

    public static double scorpionWhipTetherMaxRange() { return SCORPION_WHIP_TETHER_MAX_RANGE.get(); }

    public static double scorpionWhipSnapBonusDamage() { return SCORPION_WHIP_SNAP_BONUS_DAMAGE.get(); }

    public static double scorpionWhipPullStrength() { return SCORPION_WHIP_PULL_STRENGTH.get(); }

    public static double scorpionWhipHeavyPullMultiplier() { return SCORPION_WHIP_HEAVY_PULL_MULTIPLIER.get(); }

    public static double scorpionWhipSelfPullMultiplier() { return SCORPION_WHIP_SELF_PULL_MULTIPLIER.get(); }

    public static int bloodCrystalKatanaAttackDamage() { return BLOOD_CRYSTAL_KATANA_ATTACK_DAMAGE.get(); }

    public static double bloodCrystalKatanaLaunchStrength() { return BLOOD_CRYSTAL_KATANA_LAUNCH_STRENGTH.get(); }

    public static int bloodCrystalKatanaTrailDurationTicks() { return BLOOD_CRYSTAL_KATANA_TRAIL_DURATION_TICKS.get(); }

    public static double bloodCrystalKatanaReachBonus() { return BLOOD_CRYSTAL_KATANA_REACH_BONUS.get(); }

    public static int bloodCrystalKatanaInvulnTicks() { return BLOOD_CRYSTAL_KATANA_INVULN_TICKS.get(); }

    public static int bloodCrystalKatanaDashCooldownTicks() { return BLOOD_CRYSTAL_KATANA_DASH_COOLDOWN_TICKS.get(); }

    public static double emperorScorpionAttackDamage() { return EMPEROR_SCORPION_ATTACK_DAMAGE.get(); }

    public static double emperorScorpionMovementSpeed() { return EMPEROR_SCORPION_MOVEMENT_SPEED.get(); }

    public static double emperorScorpionArmor() { return EMPEROR_SCORPION_ARMOR.get(); }

    public static double emperorScorpionKnockbackResistance() { return EMPEROR_SCORPION_KNOCKBACK_RESISTANCE.get(); }

    public static double emperorScorpionFollowRange() { return EMPEROR_SCORPION_FOLLOW_RANGE.get(); }

    public static int emperorScorpionXpReward() { return EMPEROR_SCORPION_XP_REWARD.get(); }

    public static int emperorScorpionMaxNearbyScorpions() { return EMPEROR_SCORPION_MAX_NEARBY_SCORPIONS.get(); }

    public static int emperorScorpionHardenCooldownTicks() { return EMPEROR_SCORPION_HARDEN_COOLDOWN_TICKS.get(); }

    public static double emperorScorpionDamageRange() { return EMPEROR_SCORPION_DAMAGE_RANGE.get(); }

    public static int emperorScorpionMinDespawnTicks() { return EMPEROR_SCORPION_MIN_DESPAWN_TICKS.get(); }

    public static double scorpionHealth() { return SCORPION_HEALTH.get(); }

    public static double scorpionAttackDamage() { return SCORPION_ATTACK_DAMAGE.get(); }

    public static double scorpionMovementSpeed() { return SCORPION_MOVEMENT_SPEED.get(); }

    public static double scorpionArmor() { return SCORPION_ARMOR.get(); }

    public static double scorpionKnockbackResistance() { return SCORPION_KNOCKBACK_RESISTANCE.get(); }

    public static double bedBugHealth() { return BED_BUG_HEALTH.get(); }

    public static double bedBugAttackDamage() { return BED_BUG_ATTACK_DAMAGE.get(); }

    public static double bedBugMovementSpeed() { return BED_BUG_MOVEMENT_SPEED.get(); }

    public static double bedBugArmor() { return BED_BUG_ARMOR.get(); }

    public static boolean mobGearScalingEnabled() { return MOB_GEAR_SCALING_ENABLED.get(); }
    public static double mobGearHoverboardChance() { return MOB_GEAR_HOVERBOARD_CHANCE.get(); }
    public static double mobGearSlotChance() { return MOB_GEAR_SLOT_CHANCE.get(); }
    public static double mobGearHelmetChance() { return MOB_GEAR_HELMET_CHANCE.get(); }
    public static double mobGearLowerTierChance() { return MOB_GEAR_LOWER_TIER_CHANCE.get(); }
    public static double mobGearWeaponChance() { return MOB_GEAR_WEAPON_CHANCE.get(); }
    public static boolean mobGearUltimateEnchanted() { return MOB_GEAR_ULTIMATE_ENCHANTED.get(); }
    public static double mobGearEasyChanceMultiplier() { return MOB_GEAR_EASY_CHANCE_MULTIPLIER.get(); }
    public static double mobGearHardChanceMultiplier() { return MOB_GEAR_HARD_CHANCE_MULTIPLIER.get(); }
    public static double mobGearExtremeChanceMultiplier() { return MOB_GEAR_EXTREME_CHANCE_MULTIPLIER.get(); }
    public static double mobGearHardHigherTierChance() { return MOB_GEAR_HARD_HIGHER_TIER_CHANCE.get(); }
    public static double mobGearExtremeHigherTierChance() { return MOB_GEAR_EXTREME_HIGHER_TIER_CHANCE.get(); }
    public static double mobGearPlayerRange() { return MOB_GEAR_PLAYER_RANGE.get(); }
    public static double mobGearIronScore() { return MOB_GEAR_IRON_SCORE.get(); }
    public static double mobGearDiamondScore() { return MOB_GEAR_DIAMOND_SCORE.get(); }
    public static double mobGearNetheriteScore() { return MOB_GEAR_NETHERITE_SCORE.get(); }
    public static double mobGearUltimateScore() { return MOB_GEAR_ULTIMATE_SCORE.get(); }

    public static double springbugHealth() { return SPRINGBUG_HEALTH.get(); }

    public static double springbugPounceDamage() { return SPRINGBUG_POUNCE_DAMAGE.get(); }

    public static double springbugCamouflageAlpha() { return SPRINGBUG_CAMOUFLAGE_ALPHA.get(); }

    public static double brutalflyArmor() { return BRUTALFLY_ARMOR.get(); }

    public static double brutalflyArmorToughness() { return BRUTALFLY_ARMOR_TOUGHNESS.get(); }

    public static double brutalflyKnockbackResistance() { return BRUTALFLY_KNOCKBACK_RESISTANCE.get(); }

    public static double brutalflyMovementSpeed() { return BRUTALFLY_MOVEMENT_SPEED.get(); }

    public static double brutalflyFlyingSpeed() { return BRUTALFLY_FLYING_SPEED.get(); }

    public static double stratosharkHealth() { return STRATOSHARK_HEALTH.get(); }

    public static double stratosharkAttackDamage() { return STRATOSHARK_ATTACK_DAMAGE.get(); }

    public static double stratosharkMovementSpeed() { return STRATOSHARK_MOVEMENT_SPEED.get(); }

    public static double stratosharkFlyingSpeed() { return STRATOSHARK_FLYING_SPEED.get(); }

    public static double stratosharkKnockbackResistance() { return STRATOSHARK_KNOCKBACK_RESISTANCE.get(); }

    public static double krakenMovementSpeed() { return KRAKEN_MOVEMENT_SPEED.get(); }

    public static double krakenFlyingSpeed() { return KRAKEN_FLYING_SPEED.get(); }

    public static double krakenKnockbackResistance() { return KRAKEN_KNOCKBACK_RESISTANCE.get(); }

    public static double krakenArmor() { return KRAKEN_ARMOR.get(); }

    public static double krakenBossBarRange() { return KRAKEN_BOSS_BAR_RANGE.get(); }

    public static double krakenFollowRange() { return KRAKEN_FOLLOW_RANGE.get(); }

    public static double krakenDamageRange() { return KRAKEN_DAMAGE_RANGE.get(); }

    public static double herculesBeetleDamageRange() { return HERCULES_BEETLE_DAMAGE_RANGE.get(); }

    public static double toreterrorDamageRange() { return TORETERROR_DAMAGE_RANGE.get(); }

    public static double brutalflyDamageRange() { return BRUTALFLY_DAMAGE_RANGE.get(); }

    public static double alphaMantisDamageRange() { return ALPHA_MANTIS_DAMAGE_RANGE.get(); }

    public static float krakenLightningDamagePhaseOne() { return KRAKEN_LIGHTNING_DAMAGE_PHASE_ONE.get(); }

    public static double lucidHealth() { return LUCID_HEALTH.get(); }

    public static double lucidAttackDamage() { return LUCID_ATTACK_DAMAGE.get(); }

    public static double lucidMovementSpeed() { return LUCID_MOVEMENT_SPEED.get(); }

    public static double lucidFlyingSpeed() { return LUCID_FLYING_SPEED.get(); }

    public static double lucidKnockbackResistance() { return LUCID_KNOCKBACK_RESISTANCE.get(); }

    public static double vortexHealth() { return VORTEX_HEALTH.get(); }

    public static double vortexAttackDamage() { return VORTEX_ATTACK_DAMAGE.get(); }

    public static double vortexMovementSpeed() { return VORTEX_MOVEMENT_SPEED.get(); }

    public static double vortexFlyingSpeed() { return VORTEX_FLYING_SPEED.get(); }

    public static int vortexMaxActiveVortexes() { return VORTEX_MAX_ACTIVE_VORTEXES.get(); }

    public static int windVortexDurationTicks() { return WIND_VORTEX_DURATION_TICKS.get(); }

    public static double windVortexPullStrength() { return WIND_VORTEX_PULL_STRENGTH.get(); }

    public static double windVortexLaunchStrength() { return WIND_VORTEX_LAUNCH_STRENGTH.get(); }

    public static boolean eyeOfTheStormEnabled() { return EYE_OF_THE_STORM_ENABLED.get(); }

    public static int eyeOfTheStormUpdraftCooldownTicks() { return EYE_OF_THE_STORM_UPDRAFT_COOLDOWN_TICKS.get(); }

    public static double eyeOfTheStormUpdraftLaunchStrength() { return EYE_OF_THE_STORM_UPDRAFT_LAUNCH_STRENGTH.get(); }

    public static double eyeOfTheStormUpdraftHeight() { return EYE_OF_THE_STORM_UPDRAFT_HEIGHT.get(); }

    public static double eyeOfTheStormUpdraftRadius() { return EYE_OF_THE_STORM_UPDRAFT_RADIUS.get(); }

    public static int eyeOfTheStormUpdraftDurationTicks() { return EYE_OF_THE_STORM_UPDRAFT_DURATION_TICKS.get(); }

    public static int eyeOfTheStormSurgeCooldownTicks() { return EYE_OF_THE_STORM_SURGE_COOLDOWN_TICKS.get(); }

    public static int eyeOfTheStormSurgeDurationTicks() { return EYE_OF_THE_STORM_SURGE_DURATION_TICKS.get(); }

    public static double eyeOfTheStormSurgeRadius() { return EYE_OF_THE_STORM_SURGE_RADIUS.get(); }

    public static double eyeOfTheStormSurgeHeight() { return EYE_OF_THE_STORM_SURGE_HEIGHT.get(); }

    public static double eyeOfTheStormSurgePullStrength() { return EYE_OF_THE_STORM_SURGE_PULL_STRENGTH.get(); }

    public static double eyeOfTheStormSurgeReturnStrength() { return EYE_OF_THE_STORM_SURGE_RETURN_STRENGTH.get(); }

    public static float eyeOfTheStormSurgeDamage() { return EYE_OF_THE_STORM_SURGE_DAMAGE.get(); }

    public static double vortexLensMinRadius() { return VORTEX_LENS_MIN_RADIUS.get(); }

    public static double vortexLensMaxRadius() { return VORTEX_LENS_MAX_RADIUS.get(); }

    public static double vortexLensMinHeight() { return VORTEX_LENS_MIN_HEIGHT.get(); }

    public static double vortexLensMaxHeight() { return VORTEX_LENS_MAX_HEIGHT.get(); }

    public static double vortexLensPullStrength() { return VORTEX_LENS_PULL_STRENGTH.get(); }

    public static double vortexLensPushStrength() { return VORTEX_LENS_PUSH_STRENGTH.get(); }

    public static double vortexLensLaunchStrength() { return VORTEX_LENS_LAUNCH_STRENGTH.get(); }

    public static double missileSquidHealth() { return MISSILE_SQUID_HEALTH.get(); }

    public static double missileSquidAttackDamage() { return MISSILE_SQUID_ATTACK_DAMAGE.get(); }

    public static double missileSquidMovementSpeed() { return MISSILE_SQUID_MOVEMENT_SPEED.get(); }

    public static double missileSquidFlyingSpeed() { return MISSILE_SQUID_FLYING_SPEED.get(); }

    public static double missileSquidKnockbackResistance() { return MISSILE_SQUID_KNOCKBACK_RESISTANCE.get(); }

    public static double molewormHealth() { return MOLEWORM_HEALTH.get(); }

    public static double molewormAttackDamage() { return MOLEWORM_ATTACK_DAMAGE.get(); }

    public static double molewormMovementSpeed() { return MOLEWORM_MOVEMENT_SPEED.get(); }

    public static double flytrapHealth() { return FLYTRAP_HEALTH.get(); }

    public static double flytrapAttackDamage() { return FLYTRAP_ATTACK_DAMAGE.get(); }

    public static double flytrapGrabDamage() { return FLYTRAP_GRAB_DAMAGE.get(); }

    public static int flytrapSweepHitCooldownTicks() { return FLYTRAP_SWEEP_HIT_COOLDOWN_TICKS.get(); }

    public static double molevoreHealth() { return MOLEVORE_HEALTH.get(); }

    public static double molevoreAttackDamage() { return MOLEVORE_ATTACK_DAMAGE.get(); }

    public static int molevoreSpinTicks() { return MOLEVORE_SPIN_TICKS.get(); }

    public static int molevoreCooldownTicks() { return MOLEVORE_COOLDOWN_TICKS.get(); }

    public static double molevoreChargeSpeed() { return MOLEVORE_CHARGE_SPEED.get(); }

    public static double molevoreBreakRange() { return MOLEVORE_BREAK_RANGE.get(); }

    public static double molevoreBreakVerticalRange() { return MOLEVORE_BREAK_VERTICAL_RANGE.get(); }

    public static double molevoreBreakHalfWidth() { return MOLEVORE_BREAK_HALF_WIDTH.get(); }

    public static double nightmareHealth() { return NIGHTMARE_HEALTH.get(); }

    public static double nightmareAttackDamage() { return NIGHTMARE_ATTACK_DAMAGE.get(); }

    public static double nightmareMovementSpeed() { return NIGHTMARE_MOVEMENT_SPEED.get(); }

    public static int nightmareDreadTicks() { return NIGHTMARE_DREAD_TICKS.get(); }

    public static int nightmareWeaknessTicks() { return NIGHTMARE_WEAKNESS_TICKS.get(); }

    public static double battleAxeAttackSpeed() { return BATTLE_AXE_ATTACK_SPEED.get(); }

    public static double basiliskDaggerAttackDamage() { return BASILISK_DAGGER_ATTACK_DAMAGE.get(); }

    public static double basiliskDaggerAttackSpeed() { return BASILISK_DAGGER_ATTACK_SPEED.get(); }

    public static int basiliskDaggerPoisonDurationTicks() { return BASILISK_DAGGER_POISON_DURATION_TICKS.get(); }

    public static int basiliskDaggerPoisonAmplifier() { return BASILISK_DAGGER_POISON_AMPLIFIER.get(); }

    public static double ultimateSwordAttackSpeed() { return ULTIMATE_SWORD_ATTACK_SPEED.get(); }

    public static double ultimatePickaxeAttackSpeed() { return ULTIMATE_PICKAXE_ATTACK_SPEED.get(); }

    public static double ultimateAxeAttackSpeed() { return ULTIMATE_AXE_ATTACK_SPEED.get(); }

    public static double ultimateShovelAttackSpeed() { return ULTIMATE_SHOVEL_ATTACK_SPEED.get(); }

    public static double ultimateHoeAttackSpeed() { return ULTIMATE_HOE_ATTACK_SPEED.get(); }

    public static double ultimateMaceAttackSpeed() { return ULTIMATE_MACE_ATTACK_SPEED.get(); }

    public static double nightmareSwordAttackSpeed() { return NIGHTMARE_SWORD_ATTACK_SPEED.get(); }

    public static int bigBerthaBasiliskParalyzeDurationTicks() { return BIG_BERTHA_BASILISK_PARALYZE_DURATION_TICKS.get(); }

    public static int bigBerthaKrakenSlowTicks() { return BIG_BERTHA_KRAKEN_SLOW_TICKS.get(); }

    public static double ductTapeRepairPercentPerUse() { return DUCT_TAPE_REPAIR_PERCENT_PER_USE.get(); }

    public static double ultimateArmorKnockbackResistance() { return ULTIMATE_ARMOR_KNOCKBACK_RESISTANCE.get(); }

    public static double nightmareArmorKnockbackResistance() { return NIGHTMARE_ARMOR_KNOCKBACK_RESISTANCE.get(); }

    public static double primordialArmorKnockbackPerPiece() { return PRIMORDIAL_ARMOR_KNOCKBACK_PER_PIECE.get(); }

    public static int fallenKingCrownArmorValue() { return FALLEN_KING_CROWN_ARMOR_VALUE.get(); }

    public static double fallenKingCrownArmorToughness() { return FALLEN_KING_CROWN_ARMOR_TOUGHNESS.get(); }

    public static boolean elythiaFireflyParticlesEnabled() { return ELYTHIA_FIREFLY_PARTICLES_ENABLED.get(); }

    public static int bloodCrystalArmorShieldRechargeTicks() { return BLOOD_CRYSTAL_ARMOR_SHIELD_RECHARGE_TICKS.get(); }

    public static int bloodCrystalAppleShieldCount() { return BLOOD_CRYSTAL_APPLE_SHIELD_COUNT.get(); }

    public static int bloodCrystalHelmetDefense() { return BLOOD_CRYSTAL_HELMET_DEFENSE.get(); }
    public static int bloodCrystalChestplateDefense() { return BLOOD_CRYSTAL_CHESTPLATE_DEFENSE.get(); }
    public static int bloodCrystalLeggingsDefense() { return BLOOD_CRYSTAL_LEGGINGS_DEFENSE.get(); }
    public static int bloodCrystalBootsDefense() { return BLOOD_CRYSTAL_BOOTS_DEFENSE.get(); }
    public static double bloodCrystalArmorToughness() { return BLOOD_CRYSTAL_ARMOR_TOUGHNESS.get(); }
    public static int bloodCrystalHelmetDurability() { return BLOOD_CRYSTAL_HELMET_DURABILITY.get(); }
    public static int bloodCrystalChestplateDurability() { return BLOOD_CRYSTAL_CHESTPLATE_DURABILITY.get(); }
    public static int bloodCrystalLeggingsDurability() { return BLOOD_CRYSTAL_LEGGINGS_DURABILITY.get(); }
    public static int bloodCrystalBootsDurability() { return BLOOD_CRYSTAL_BOOTS_DURABILITY.get(); }

    public static int bloodCrystalAppleDurationTicks() { return BLOOD_CRYSTAL_APPLE_DURATION_TICKS.get(); }

    public static int bloodCrystalAppleShieldRechargeTicks() { return BLOOD_CRYSTAL_APPLE_SHIELD_RECHARGE_TICKS.get(); }

    public static int bloodCrystalHardMaxShields() { return BLOOD_CRYSTAL_HARD_MAX_SHIELDS.get(); }

    public static double toreterrorHealth() { return TORETERROR_HEALTH.get(); }
    public static double toreterrorJumpAttackDamage() { return TORETERROR_JUMP_ATTACK_DAMAGE.get(); }
    public static double toreterrorJumpAttackKnockback() { return TORETERROR_JUMP_ATTACK_KNOCKBACK.get(); }
    public static double toreterrorSpinDamage() { return TORETERROR_SPIN_DAMAGE.get(); }
    public static double toreterrorSpinDamageRatio() { return TORETERROR_SPIN_DAMAGE.get() / shippedToreterrorSpinDamage; }
    public static void useTomlToreterrorSpinDefault() { shippedToreterrorSpinDamage = TORETERROR_SPIN_DAMAGE.tomlDefault(); }
    public static double toreterrorSpinKnockback() { return TORETERROR_SPIN_KNOCKBACK.get(); }
    public static double toreterrorProjectileDamageMultiplier() { return TORETERROR_PROJECTILE_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerToreterrorHealthMultiplier() { return GLIMMER_TORETERROR_HEALTH_MULTIPLIER.get(); }
    public static double glimmerToreterrorDamageMultiplier() { return GLIMMER_TORETERROR_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerToreterrorCooldownMultiplier() { return GLIMMER_TORETERROR_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerBrutalflyHealthMultiplier() { return GLIMMER_BRUTALFLY_HEALTH_MULTIPLIER.get(); }
    public static double glimmerBrutalflyDamageMultiplier() { return GLIMMER_BRUTALFLY_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerBrutalflyCooldownMultiplier() { return GLIMMER_BRUTALFLY_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerKrakenHealthMultiplier() { return GLIMMER_KRAKEN_HEALTH_MULTIPLIER.get(); }
    public static double glimmerKrakenDamageMultiplier() { return GLIMMER_KRAKEN_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerKrakenCooldownMultiplier() { return GLIMMER_KRAKEN_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerKingHealthMultiplier() { return GLIMMER_KING_HEALTH_MULTIPLIER.get(); }
    public static double glimmerKingDamageMultiplier() { return GLIMMER_KING_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerKingCooldownMultiplier() { return GLIMMER_KING_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerQueenHealthMultiplier() { return GLIMMER_QUEEN_HEALTH_MULTIPLIER.get(); }
    public static double glimmerQueenDamageMultiplier() { return GLIMMER_QUEEN_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerQueenCooldownMultiplier() { return GLIMMER_QUEEN_COOLDOWN_MULTIPLIER.get(); }
    public static double antzillaHealth() { return ANTZILLA_HEALTH.get(); }
    public static double antzillaAttackDamage() { return ANTZILLA_ATTACK_DAMAGE.get(); }
    public static double antzillaArmor() { return ANTZILLA_ARMOR.get(); }
    public static double antzillaFollowRange() { return ANTZILLA_FOLLOW_RANGE.get(); }
    public static int antzillaXpReward() { return ANTZILLA_XP_REWARD.get(); }
    public static double antzillaDamageRange() { return ANTZILLA_DAMAGE_RANGE.get(); }
    public static boolean antzillaBreaksBlocks() { return ANTZILLA_BREAKS_BLOCKS.get(); }
    public static double antzillaHordeChance() { return ANTZILLA_HORDE_CHANCE.get(); }
    public static int antzillaHordeTimeoutTicks() { return ANTZILLA_HORDE_TIMEOUT_TICKS.get(); }
    public static double antzillaShakeScale() { return ANTZILLA_SHAKE_SCALE.get(); }
    public static int antzillaArmorAntsPerPiece() { return ANTZILLA_ARMOR_ANTS_PER_PIECE.get(); }
    public static double antzillaArmorRideSpeed() { return ANTZILLA_ARMOR_RIDE_SPEED.get(); }
    public static double antzillaArmorBiteDamage() { return ANTZILLA_ARMOR_BITE_DAMAGE.get(); }
    public static int antzillaArmorBridgeTicks() { return ANTZILLA_ARMOR_BRIDGE_TICKS.get(); }
    public static double antzillaArmorWaveSpeed() { return ANTZILLA_ARMOR_WAVE_SPEED.get(); }
    public static double antzillaArmorWaveDamage() { return ANTZILLA_ARMOR_WAVE_DAMAGE.get(); }
    public static boolean antzillaArmorWaveBreaksBlocks() { return ANTZILLA_ARMOR_WAVE_BREAKS_BLOCKS.get(); }
    public static double antzillaParticleScale() { return ANTZILLA_PARTICLE_SCALE.get(); }

    public static double glimmerAlphaMantisHealthMultiplier() { return GLIMMER_ALPHA_MANTIS_HEALTH_MULTIPLIER.get(); }
    public static double glimmerAlphaMantisDamageMultiplier() { return GLIMMER_ALPHA_MANTIS_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerAlphaMantisCooldownMultiplier() { return GLIMMER_ALPHA_MANTIS_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerEmperorScorpionHealthMultiplier() { return GLIMMER_EMPEROR_SCORPION_HEALTH_MULTIPLIER.get(); }
    public static double glimmerEmperorScorpionDamageMultiplier() { return GLIMMER_EMPEROR_SCORPION_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerEmperorScorpionCooldownMultiplier() { return GLIMMER_EMPEROR_SCORPION_COOLDOWN_MULTIPLIER.get(); }
    public static double glimmerHerculesBeetleHealthMultiplier() { return GLIMMER_HERCULES_BEETLE_HEALTH_MULTIPLIER.get(); }
    public static double glimmerHerculesBeetleDamageMultiplier() { return GLIMMER_HERCULES_BEETLE_DAMAGE_MULTIPLIER.get(); }
    public static double glimmerHerculesBeetleCooldownMultiplier() { return GLIMMER_HERCULES_BEETLE_COOLDOWN_MULTIPLIER.get(); }
    public static double waterBombDamage() { return WATER_BOMB_DAMAGE.get(); }
    public static int waterBombLifetimeTicks() { return WATER_BOMB_LIFETIME_TICKS.get(); }
    public static double waterBombGravity() { return WATER_BOMB_GRAVITY.get(); }
    public static double waterBombKnockback() { return WATER_BOMB_KNOCKBACK.get(); }

    public static double crawlingBlightHealth() { return CRAWLING_BLIGHT_HEALTH.get(); }
    public static double crawlingBlightAttackDamage() { return CRAWLING_BLIGHT_ATTACK_DAMAGE.get(); }
    public static double skulkingFrightHealth() { return SKULKING_FRIGHT_HEALTH.get(); }
    public static double skulkingFrightAttackDamage() { return SKULKING_FRIGHT_ATTACK_DAMAGE.get(); }
    public static double manticoreHealth() { return MANTICORE_HEALTH.get(); }
    public static double manticoreAttackDamage() { return MANTICORE_ATTACK_DAMAGE.get(); }
    public static int manticoreStingPoisonTicks() { return MANTICORE_STING_POISON_TICKS.get(); }
    public static int queenManticoreCap() { return QUEEN_MANTICORE_CAP.get(); }
    public static double kingBeamDamage() { return KING_BEAM_DAMAGE.get(); }
    public static double kingBeamRange() { return KING_BEAM_RANGE.get(); }
    public static double kingBeamMinimumRange() { return KING_BEAM_MINIMUM_RANGE.get(); }
    public static int kingBeamDurationTicks() { return KING_BEAM_DURATION_TICKS.get(); }
    public static int kingBeamWindupTicks() { return KING_BEAM_WINDUP_TICKS.get(); }
    public static int kingBeamTravelTicks() { return KING_BEAM_TRAVEL_TICKS.get(); }
    public static int kingBeamCooldownTicks() { return KING_BEAM_COOLDOWN_TICKS.get(); }
    public static double kingBeamTracking() { return KING_BEAM_TRACKING.get(); }
    public static double kingBeamTerrainRadius() { return KING_BEAM_TERRAIN_RADIUS.get(); }
    public static int kingBeamTerrainCap() { return KING_BEAM_TERRAIN_CAP.get(); }
    public static int royalDecreeCooldownTicks() { return ROYAL_DECREE_COOLDOWN_TICKS.get(); }
    public static int royalDecreeViolationPenaltyTicks() { return ROYAL_DECREE_VIOLATION_PENALTY_TICKS.get(); }
    public static double royalDecreeWarningDamage() { return ROYAL_DECREE_WARNING_DAMAGE.get(); }
    public static int royalFavorTicks() { return ROYAL_FAVOR_TICKS.get(); }
    public static double royalFavorDamageMultiplier() { return ROYAL_FAVOR_DAMAGE_MULTIPLIER.get(); }
    public static int kingStompWindupTicks() { return KING_STOMP_WINDUP_TICKS.get(); }
    public static double kingStompRadius() { return KING_STOMP_RADIUS.get(); }
    public static double royalDecreeDurationMultiplier() { return ROYAL_DECREE_DURATION_MULTIPLIER.get(); }
    public static double royalCloseQuartersRadius() { return ROYAL_CLOSE_QUARTERS_RADIUS.get(); }
    public static double royalComeNoCloserRadius() { return ROYAL_COME_NO_CLOSER_RADIUS.get(); }
    public static double royalStandYourGroundDrift() { return ROYAL_STAND_YOUR_GROUND_DRIFT.get(); }
    public static int kingRoyalMusterCooldownTicks() { return KING_ROYAL_MUSTER_COOLDOWN_TICKS.get(); }
    public static int kingRoyalMusterWindupTicks() { return KING_ROYAL_MUSTER_WINDUP_TICKS.get(); }
    public static int kingRoyalMusterDurationTicks() { return KING_ROYAL_MUSTER_DURATION_TICKS.get(); }
    public static double kingRoyalMusterRadius() { return KING_ROYAL_MUSTER_RADIUS.get(); }
    public static int kingRoyalMusterCap() { return KING_ROYAL_MUSTER_CAP.get(); }
    public static double jerryInfantHealth() { return JERRY_INFANT_HEALTH.get(); }
    public static double jerryInfantAttackDamage() { return JERRY_INFANT_ATTACK_DAMAGE.get(); }
    public static double jerryMatureHealth() { return JERRY_MATURE_HEALTH.get(); }
    public static double jerryMatureAttackDamage() { return JERRY_MATURE_ATTACK_DAMAGE.get(); }
    public static double jerryAlphaHealth() { return JERRY_ALPHA_HEALTH.get(); }
    public static double jerryAlphaAttackDamage() { return JERRY_ALPHA_ATTACK_DAMAGE.get(); }
    public static double jerryGammaHealth() { return JERRY_GAMMA_HEALTH.get(); }
    public static double jerryGammaAttackDamage() { return JERRY_GAMMA_ATTACK_DAMAGE.get(); }
    public static double cheepHealth() { return CHEEP_HEALTH.get(); }
    public static double cheepAttackDamage() { return CHEEP_ATTACK_DAMAGE.get(); }
    public static double dorrieHealth() { return DORRIE_HEALTH.get(); }
    public static double herculesBeetleHealth() { return HERCULES_BEETLE_HEALTH.get(); }
    public static double herculesBeetleAttackDamage() { return HERCULES_BEETLE_ATTACK_DAMAGE.get(); }
    public static double herculesBeetleChargeDamage() { return HERCULES_BEETLE_CHARGE_DAMAGE.get(); }
    public static double herculesBeetleArmorPierce() { return HERCULES_BEETLE_ARMOR_PIERCE.get(); }
    public static double herculesBeetleMostHealthPerHit() { return HERCULES_BEETLE_MOST_HEALTH_PER_HIT.get(); }
    public static double ouranwoodDeerHealth() { return OURANWOOD_DEER_HEALTH.get(); }
    public static double glimmerHealth() { return GLIMMER_HEALTH.get(); }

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

    public static int throwbackWildZoneMinRadius() { return THROWBACK_WILD_ZONE_MIN_RADIUS.get(); }
    public static int throwbackWildZoneMaxRadius() { return THROWBACK_WILD_ZONE_MAX_RADIUS.get(); }
    public static double throwbackWildZoneChance() { return THROWBACK_WILD_ZONE_CHANCE.get(); }
    private static Runnable primordialGrassSaver = () -> {};
    public static boolean throwbackZonesEnabled() { return THROWBACK_ZONES_ENABLED.get(); }
    public static int throwbackTorchRadius() { return THROWBACK_TORCH_RADIUS.get(); }
    public static boolean elythiaGrassWindEnabled() { return ELYTHIA_GRASS_WIND_ENABLED.get(); }
    public static boolean elythiaWindSoundsEnabled() { return ELYTHIA_WIND_SOUNDS_ENABLED.get(); }
    public static boolean elythiaWindLinesEnabled() { return ELYTHIA_WIND_LINES_ENABLED.get(); }
    public static int primordialGrassDrawDistance() { return PRIMORDIAL_GRASS_DRAW_DISTANCE.get(); }
    public static boolean primordialGrassDynamic() { return PRIMORDIAL_GRASS_DYNAMIC.get(); }
    public static void setPrimordialGrassDynamic(boolean value) { PRIMORDIAL_GRASS_DYNAMIC.set(value); }
    public static int primordialGrassQuality() { return PRIMORDIAL_GRASS_QUALITY.get(); }
    public static void setPrimordialGrassQuality(int value) { PRIMORDIAL_GRASS_QUALITY.set(value); }
    public static void setPrimordialGrassSaver(Runnable saver) { primordialGrassSaver = saver; }
    public static void savePrimordialGrass() { primordialGrassSaver.run(); }
    public static boolean throwbackNoAttackCooldown() { return THROWBACK_NO_ATTACK_COOLDOWN.get(); }
    public static boolean throwbackClassicHurtSound() { return THROWBACK_CLASSIC_HURT_SOUND.get(); }
    public static boolean throwbackClassicFood() { return THROWBACK_CLASSIC_FOOD.get(); }
    public static boolean throwbackClassicMusic() { return THROWBACK_CLASSIC_MUSIC.get(); }
    public static boolean throwbackDenseFog() { return THROWBACK_DENSE_FOG.get(); }
    public static boolean throwbackDreamHaze() { return THROWBACK_DREAM_HAZE.get(); }
    public static double throwbackDreamStrength() { return THROWBACK_DREAM_STRENGTH.get(); }
    public static boolean throwbackAfterimages() { return THROWBACK_AFTERIMAGES.get(); }
    public static boolean elythiaEvents() { return ELYTHIA_EVENTS.get(); }

    public static boolean elythiaRainGrowth() { return ELYTHIA_RAIN_GROWTH.get(); }

    public static boolean thoraxisEvents() { return THORAXIS_EVENTS.get(); }

    public static boolean elythiaFogEnabled() { return ELYTHIA_FOG_ENABLED.get(); }

    public static boolean elythiaGroundMistEnabled() { return ELYTHIA_GROUND_MIST_ENABLED.get(); }

    public static boolean elythiaSoftCloudsEnabled() { return ELYTHIA_SOFT_CLOUDS_ENABLED.get(); }

    public static boolean elythiaEchoes() { return ELYTHIA_ECHOES.get(); }

    public static boolean elythiaClearWater() { return ELYTHIA_CLEAR_WATER.get(); }

    public static boolean elythiaDreamShadowsEnabled() { return ELYTHIA_DREAM_SHADOWS_ENABLED.get(); }

    public static double elythiaDreamShadowsStrength() { return ELYTHIA_DREAM_SHADOWS_STRENGTH.get(); }

    public static boolean elythiaAlreadyDreaming() { return ELYTHIA_ALREADY_DREAMING.get(); }
}
