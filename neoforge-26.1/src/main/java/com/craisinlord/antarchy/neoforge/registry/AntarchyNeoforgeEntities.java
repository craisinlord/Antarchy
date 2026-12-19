package com.craisinlord.antarchy.neoforge.registry;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.AntarchyBoatEntity;
import com.craisinlord.antarchy.content.entity.AntarchyChestBoatEntity;
import com.craisinlord.antarchy.content.entity.AppleCowEntityVariants.AppleCow;
import com.craisinlord.antarchy.content.entity.AppleCowEntityVariants.EnchantedGoldenAppleCow;
import com.craisinlord.antarchy.content.entity.AppleCowEntityVariants.GoldenAppleCow;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import com.craisinlord.antarchy.content.entity.BomberEntity;
import com.craisinlord.antarchy.content.entity.ButterflyEntity;
import com.craisinlord.antarchy.content.entity.CaterpillarEntity;
import com.craisinlord.antarchy.content.entity.CheepEntity;
import com.craisinlord.antarchy.content.entity.CrawlingBlightEntity;
import com.craisinlord.antarchy.content.entity.CritterCageProjectileEntity;
import com.craisinlord.antarchy.content.entity.DiamondMinecartEntity;
import com.craisinlord.antarchy.content.entity.DorrieEntity;
import com.craisinlord.antarchy.content.entity.DrTrayaurusEntity;
import com.craisinlord.antarchy.content.entity.EasterBunnyEntity;
import com.craisinlord.antarchy.content.entity.ElkaEntity;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.FlytrapEntity;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.HoverboardEntity;
import com.craisinlord.antarchy.content.entity.HushProjectileEntity;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.LaunchedAnvilEntity;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.AlphaMantisPartEntity;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import com.craisinlord.antarchy.content.entity.MolevoreEntity;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import com.craisinlord.antarchy.content.entity.OuranwoodDeerEntity;
import com.craisinlord.antarchy.content.entity.ReverieEntity;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.entity.SizeRayProjectileEntity;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import com.craisinlord.antarchy.content.entity.SpitBugEntity;
import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.craisinlord.antarchy.content.entity.StinkBugEntity;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.entity.UpwardFallingBlockEntity;
import com.craisinlord.antarchy.content.entity.WaspEntity;
import com.craisinlord.antarchy.content.entity.WaterBombEntity;
import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.entity.WormHookProjectileEntity;
import com.craisinlord.antarchy.content.entity.worm.WormPartEntity;
import com.craisinlord.antarchy.content.entity.ant.BaseAntEntity;
import com.craisinlord.antarchy.content.entity.ant.BrownAntEntity;
import com.craisinlord.antarchy.content.entity.ant.RainbowAntEntity;
import com.craisinlord.antarchy.content.entity.ant.RedAntEntity;
import com.craisinlord.antarchy.content.entity.ant.TermiteEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaRibEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveOfferingEntity;
import com.craisinlord.antarchy.content.entity.basilisk.BasiliskEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyOrbEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import com.craisinlord.antarchy.content.entity.emperor.ClawWallEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.craisinlord.antarchy.content.entity.emperor.VenomGlobEntity;
import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.antarchy.content.entity.king.KingHeadEntity;
import com.craisinlord.antarchy.content.entity.king.KingBeamEntity;
import com.craisinlord.antarchy.content.entity.king.KingHazardEntity;
import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import com.craisinlord.antarchy.content.entity.king.KingCloudEntity;
import com.craisinlord.antarchy.content.entity.king.KingShotEntity;
import com.craisinlord.antarchy.content.entity.king.KingSpikeEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenConduit;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenLimb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenMissile;
import com.craisinlord.antarchy.content.entity.kraken.KrakensGraspThrownTrident;
import com.craisinlord.antarchy.content.entity.kraken.TentacleEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidBoltEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidEyeProjectileEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmarePortalEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenFireballEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenJawsEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenMarksEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenShellEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenTearEntity;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.entity.royal.PrinceEntity;
import com.craisinlord.antarchy.content.entity.royal.PrincessEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalAssailantBlackHoleEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalBlackHoleEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalBoltEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalIceSpikeEntity;
import com.craisinlord.antarchy.content.entity.stratoshark.StratosharkEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntBridgeEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarmEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexChargeProjectileEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexEntity;
import com.craisinlord.antarchy.content.entity.vortex.WindVortexEntity;
import com.craisinlord.antarchy.content.portalgun.PortalGunPortalEntity;
import com.craisinlord.antarchy.content.portalgun.PortalGunProjectileEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.cow.Cow;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AntarchyNeoforgeEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Antarchy.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RedAntEntity>> RED_ANT = ENTITY_TYPES.register("red_ant",
            () -> buildAntType(RedAntEntity::new, MobCategory.CREATURE, "red_ant"));
    public static final DeferredHolder<EntityType<?>, EntityType<BrownAntEntity>> BROWN_ANT = ENTITY_TYPES.register("brown_ant",
            () -> buildAntType(BrownAntEntity::new, MobCategory.CREATURE, "brown_ant"));
    public static final DeferredHolder<EntityType<?>, EntityType<RainbowAntEntity>> RAINBOW_ANT = ENTITY_TYPES.register("rainbow_ant",
            () -> buildAntType(RainbowAntEntity::new, MobCategory.CREATURE, "rainbow_ant"));
    public static final DeferredHolder<EntityType<?>, EntityType<TermiteEntity>> TERMITE = ENTITY_TYPES.register("termite",
            () -> buildAntType(TermiteEntity::new, MobCategory.CREATURE, "termite"));
    public static final DeferredHolder<EntityType<?>, EntityType<MolewormEntity>> MOLEWORM = ENTITY_TYPES.register("moleworm",
            () -> EntityType.Builder.of(MolewormEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(0.4F, 0.3F)
                    .clientTrackingRange(8)
                    .build(entityKey("moleworm")));
    public static final DeferredHolder<EntityType<?>, EntityType<WormEntity>> WORM = ENTITY_TYPES.register("worm",
            () -> EntityType.Builder.of(WormEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.35F, 2.75F)
                    .clientTrackingRange(10)
                    .build(entityKey("worm")));
    public static final DeferredHolder<EntityType<?>, EntityType<MantisEntity>> MANTIS = ENTITY_TYPES.register("mantis",
            () -> EntityType.Builder.of(MantisEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.0F, 3.6F)
                    .clientTrackingRange(8)
                    .build(entityKey("mantis")));
    public static final DeferredHolder<EntityType<?>, EntityType<AlphaMantisEntity>> ALPHA_MANTIS = ENTITY_TYPES.register("alpha_mantis",
            () -> EntityType.Builder.of(AlphaMantisEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(4.25F, 12.3F)
                    .clientTrackingRange(10)
                    .build(entityKey("alpha_mantis")));
    public static final DeferredHolder<EntityType<?>, EntityType<RollyPollyEntity>> ROLLY_POLLY = ENTITY_TYPES.register("rolly_polly",
            () -> EntityType.Builder.of(RollyPollyEntity::new, MobCategory.CREATURE)
                    .sized(0.95F, 0.85F)
                    .clientTrackingRange(10)
                    .build(entityKey("rolly_polly")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyBoatEntity>> OURANWOOD_BOAT_ENTITY = ENTITY_TYPES.register("ouranwood_boat",
            () -> EntityType.Builder.<AntarchyBoatEntity>of((type, level) -> new AntarchyBoatEntity(type, level, "ouranwood_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("ouranwood_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyChestBoatEntity>> OURANWOOD_CHEST_BOAT_ENTITY = ENTITY_TYPES.register("ouranwood_chest_boat",
            () -> EntityType.Builder.<AntarchyChestBoatEntity>of((type, level) -> new AntarchyChestBoatEntity(type, level, "ouranwood_chest_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("ouranwood_chest_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyBoatEntity>> PEACH_BOAT_ENTITY = ENTITY_TYPES.register("peach_boat",
            () -> EntityType.Builder.<AntarchyBoatEntity>of((type, level) -> new AntarchyBoatEntity(type, level, "peach_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("peach_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyChestBoatEntity>> PEACH_CHEST_BOAT_ENTITY = ENTITY_TYPES.register("peach_chest_boat",
            () -> EntityType.Builder.<AntarchyChestBoatEntity>of((type, level) -> new AntarchyChestBoatEntity(type, level, "peach_chest_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("peach_chest_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyBoatEntity>> NADIR_BOAT_ENTITY = ENTITY_TYPES.register("nadir_boat",
            () -> EntityType.Builder.<AntarchyBoatEntity>of((type, level) -> new AntarchyBoatEntity(type, level, "nadir_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("nadir_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyChestBoatEntity>> NADIR_CHEST_BOAT_ENTITY = ENTITY_TYPES.register("nadir_chest_boat",
            () -> EntityType.Builder.<AntarchyChestBoatEntity>of((type, level) -> new AntarchyChestBoatEntity(type, level, "nadir_chest_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("nadir_chest_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyBoatEntity>> ROYAL_BOAT_ENTITY = ENTITY_TYPES.register("royal_boat",
            () -> EntityType.Builder.<AntarchyBoatEntity>of((type, level) -> new AntarchyBoatEntity(type, level, "royal_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("royal_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyChestBoatEntity>> ROYAL_CHEST_BOAT_ENTITY = ENTITY_TYPES.register("royal_chest_boat",
            () -> EntityType.Builder.<AntarchyChestBoatEntity>of((type, level) -> new AntarchyChestBoatEntity(type, level, "royal_chest_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("royal_chest_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyBoatEntity>> TRUFFALO_BOAT_ENTITY = ENTITY_TYPES.register("truffalo_boat",
            () -> EntityType.Builder.<AntarchyBoatEntity>of((type, level) -> new AntarchyBoatEntity(type, level, "truffalo_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("truffalo_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntarchyChestBoatEntity>> TRUFFALO_CHEST_BOAT_ENTITY = ENTITY_TYPES.register("truffalo_chest_boat",
            () -> EntityType.Builder.<AntarchyChestBoatEntity>of((type, level) -> new AntarchyChestBoatEntity(type, level, "truffalo_chest_boat"), MobCategory.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(entityKey("truffalo_chest_boat")));
    public static final DeferredHolder<EntityType<?>, EntityType<HoverboardEntity>> HOVERBOARD = ENTITY_TYPES.register("hoverboard",
            () -> EntityType.Builder.<HoverboardEntity>of(HoverboardEntity::new, MobCategory.MISC)
                    .sized(1.5F, 0.6875F)
                    .clientTrackingRange(10)
                    .build(entityKey("hoverboard")));
    public static final DeferredHolder<EntityType<?>, EntityType<MolevoreEntity>> MOLEVORE = ENTITY_TYPES.register("molevore",
            () -> EntityType.Builder.of(MolevoreEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.95F, 1.1F)
                    .clientTrackingRange(10)
                    .build(entityKey("molevore")));
    public static final DeferredHolder<EntityType<?>, EntityType<FlytrapEntity>> FLYTRAP = ENTITY_TYPES.register("flytrap",
            () -> EntityType.Builder.of(FlytrapEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.0F, 5.0F)
                    .clientTrackingRange(10)
                    .build(entityKey("flytrap")));
    public static final DeferredHolder<EntityType<?>, EntityType<BedBugEntity>> BED_BUG = ENTITY_TYPES.register("bed_bug",
            () -> EntityType.Builder.of(BedBugEntity::new, MobCategory.CREATURE)
                    .sized(1.15F, 0.8F)
                    .clientTrackingRange(8)
                    .build(entityKey("bed_bug")));
    public static final DeferredHolder<EntityType<?>, EntityType<StinkBugEntity>> STINK_BUG = ENTITY_TYPES.register("stink_bug",
            () -> EntityType.Builder.of(StinkBugEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.2F)
                    .clientTrackingRange(8)
                    .build(entityKey("stink_bug")));
    public static final DeferredHolder<EntityType<?>, EntityType<WaspEntity>> WASP = ENTITY_TYPES.register("wasp",
            () -> EntityType.Builder.of(WaspEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(0.8625F, 1.365F)
                    .clientTrackingRange(8)
                    .build(entityKey("wasp")));
    public static final DeferredHolder<EntityType<?>, EntityType<BomberEntity>> BOMBER = ENTITY_TYPES.register("bomber",
            () -> EntityType.Builder.of(BomberEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(0.55F, 0.75F)
                    .clientTrackingRange(8)
                    .build(entityKey("bomber")));
    public static final DeferredHolder<EntityType<?>, EntityType<SpringbugEntity>> SPRINGBUG = ENTITY_TYPES.register("springbug",
            () -> EntityType.Builder.of(SpringbugEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(3.0F, 6.0F)
                    .clientTrackingRange(8)
                    .build(entityKey("springbug")));
    public static final DeferredHolder<EntityType<?>, EntityType<SpitBugEntity>> SPIT_BUG = ENTITY_TYPES.register("spit_bug",
            () -> EntityType.Builder.of(SpitBugEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.5F, 3.0F)
                    .clientTrackingRange(10)
                    .build(entityKey("spit_bug")));
    public static final DeferredHolder<EntityType<?>, EntityType<SpitBugProjectileEntity>> SPIT_BUG_PROJECTILE = ENTITY_TYPES.register("spit_bug_projectile",
            () -> EntityType.Builder.<SpitBugProjectileEntity>of(SpitBugProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("spit_bug_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<SizeRayProjectileEntity>> SHRINK_RAY_PROJECTILE = ENTITY_TYPES.register("shrink_ray_projectile",
            () -> EntityType.Builder.<SizeRayProjectileEntity>of(SizeRayProjectileEntity::createShrink, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("shrink_ray_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<SizeRayProjectileEntity>> GROWTH_RAY_PROJECTILE = ENTITY_TYPES.register("growth_ray_projectile",
            () -> EntityType.Builder.<SizeRayProjectileEntity>of(SizeRayProjectileEntity::createGrowth, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("growth_ray_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<DiamondMinecartEntity>> DIAMOND_MINECART = ENTITY_TYPES.register("diamond_minecart",
            () -> EntityType.Builder.<DiamondMinecartEntity>of((entityType, level) -> new DiamondMinecartEntity(entityType, level, AntarchyNeoforgeItems.diamondMinecartItem()), MobCategory.MISC)
                    .sized(0.98F, 0.7F)
                    .clientTrackingRange(8)
                    .build(entityKey("diamond_minecart")));
    public static final DeferredHolder<EntityType<?>, EntityType<EasterBunnyEntity>> EASTER_BUNNY = ENTITY_TYPES.register("easter_bunny",
            () -> EntityType.Builder.of(EasterBunnyEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 1.0F)
                    .clientTrackingRange(8)
                    .build(entityKey("easter_bunny")));
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingSquirrelEntity>> FLYING_SQUIRREL = ENTITY_TYPES.register("flying_squirrel",
            () -> EntityType.Builder.of(FlyingSquirrelEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.7F)
                    .clientTrackingRange(8)
                    .build(entityKey("flying_squirrel")));
    public static final DeferredHolder<EntityType<?>, EntityType<CaterpillarEntity>> CATERPILLAR = ENTITY_TYPES.register("caterpillar",
            () -> EntityType.Builder.of(CaterpillarEntity::new, MobCategory.CREATURE)
                    .sized(0.8775F, 0.585F)
                    .clientTrackingRange(8)
                    .build(entityKey("caterpillar")));
    public static final DeferredHolder<EntityType<?>, EntityType<ButterflyEntity>> BUTTERFLY = ENTITY_TYPES.register("butterfly",
            () -> EntityType.Builder.of(ButterflyEntity::new, MobCategory.AMBIENT)
                    .sized(1.125F, 0.6875F)
                    .clientTrackingRange(8)
                    .build(entityKey("butterfly")));
    public static final DeferredHolder<EntityType<?>, EntityType<ReverieEntity>> REVERIE = ENTITY_TYPES.register("reverie",
            () -> EntityType.Builder.of(ReverieEntity::new, MobCategory.AMBIENT)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(8)
                    .build(entityKey("reverie")));
    public static final DeferredHolder<EntityType<?>, EntityType<BrutalflyEntity>> BRUTALFLY = ENTITY_TYPES.register("brutalfly",
            () -> EntityType.Builder.of(BrutalflyEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(6.0F, 6.0F)
                    .clientTrackingRange(16)
                    .build(entityKey("brutalfly")));
    public static final DeferredHolder<EntityType<?>, EntityType<CaterkillerEntity>> CATERKILLER = ENTITY_TYPES.register("caterkiller",
            () -> EntityType.Builder.of(CaterkillerEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.1F, 0.8F)
                    .clientTrackingRange(10)
                    .build(entityKey("caterkiller")));
    public static final DeferredHolder<EntityType<?>, EntityType<AppleCow>> APPLE_COW = ENTITY_TYPES.register("apple_cow",
            () -> buildCowType(AppleCow::new, "apple_cow"));
    public static final DeferredHolder<EntityType<?>, EntityType<GoldenAppleCow>> GOLDEN_APPLE_COW = ENTITY_TYPES.register("golden_apple_cow",
            () -> buildCowType(GoldenAppleCow::new, "golden_apple_cow"));
    public static final DeferredHolder<EntityType<?>, EntityType<EnchantedGoldenAppleCow>> ENCHANTED_GOLDEN_APPLE_COW = ENTITY_TYPES.register("enchanted_golden_apple_cow",
            () -> buildCowType(EnchantedGoldenAppleCow::new, "enchanted_golden_apple_cow"));
    public static final DeferredHolder<EntityType<?>, EntityType<DrTrayaurusEntity>> DR_TRAYAURUS = ENTITY_TYPES.register("dr_trayaurus",
            () -> EntityType.Builder.of(DrTrayaurusEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(entityKey("dr_trayaurus")));
    public static final DeferredHolder<EntityType<?>, EntityType<StratosharkEntity>> STRATOSHARK = ENTITY_TYPES.register("stratoshark",
            () -> EntityType.Builder.of(StratosharkEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.4F, 0.9F)
                    .clientTrackingRange(10)
                    .build(entityKey("stratoshark")));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenEntity>> KRAKEN = ENTITY_TYPES.register("kraken",
            () -> EntityType.Builder.of(KrakenEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(11.4F, 39.0F)
                    .clientTrackingRange(12)
                    .build(entityKey("kraken")));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenLimb>> KRAKEN_LIMB = ENTITY_TYPES.register("kraken_limb",
            () -> EntityType.Builder.<KrakenLimb>of(KrakenLimb::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("kraken_limb")));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenMissile>> KRAKEN_MISSILE = ENTITY_TYPES.register("kraken_missile",
            () -> EntityType.Builder.<KrakenMissile>of(KrakenMissile::new, MobCategory.MISC)
                    .sized(1.6F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("kraken_missile")));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenBomb>> KRAKEN_BOMB = ENTITY_TYPES.register("kraken_bomb",
            () -> EntityType.Builder.<KrakenBomb>of(KrakenBomb::new, MobCategory.MISC)
                    .sized(1.6F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("kraken_bomb")));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenConduit>> KRAKEN_CONDUIT = ENTITY_TYPES.register("kraken_conduit",
            () -> EntityType.Builder.<KrakenConduit>of(KrakenConduit::new, MobCategory.MISC)
                    .sized(2.4F, 2.4F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("kraken_conduit")));
    public static final DeferredHolder<EntityType<?>, EntityType<MissileSquidEntity>> MISSILE_SQUID = ENTITY_TYPES.register("missile_squid",
            () -> EntityType.Builder.of(MissileSquidEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.62F, 3.18F)
                    .clientTrackingRange(10)
                    .build(entityKey("missile_squid")));
    public static final DeferredHolder<EntityType<?>, EntityType<OctopusBombEntity>> OCTOPUS_BOMB = ENTITY_TYPES.register("octopus_bomb",
            () -> EntityType.Builder.of(OctopusBombEntity::new, MobCategory.WATER_CREATURE)
                    .sized(2.4F, 2.9F)
                    .clientTrackingRange(10)
                    .build(entityKey("octopus_bomb")));
    public static final DeferredHolder<EntityType<?>, EntityType<NightmareEntity>> NIGHTMARE = ENTITY_TYPES.register("nightmare",
            () -> EntityType.Builder.of(NightmareEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(3.2F, 3.8F)
                    .clientTrackingRange(12)
                    .build(entityKey("nightmare")));
    public static final DeferredHolder<EntityType<?>, EntityType<NightmarePortalEntity>> NIGHTMARE_PORTAL = ENTITY_TYPES.register("nightmare_portal",
            () -> EntityType.Builder.of(NightmarePortalEntity::new, MobCategory.MISC)
                    .sized(2.5F, 3.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("nightmare_portal")));
    public static final DeferredHolder<EntityType<?>, EntityType<DimensionalTearEntity>> DIMENSIONAL_TEAR = ENTITY_TYPES.register("dimensional_tear",
            () -> EntityType.Builder.of(DimensionalTearEntity::new, MobCategory.MISC)
                    .sized(2.8F, 3.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(entityKey("dimensional_tear")));
    public static final DeferredHolder<EntityType<?>, EntityType<PortalGunPortalEntity>> PORTAL_GUN_PORTAL = ENTITY_TYPES.register("portal_gun_portal",
            () -> EntityType.Builder.of(PortalGunPortalEntity::new, MobCategory.MISC)
                    .sized(1.0F, 2.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("portal_gun_portal")));

    public static final DeferredHolder<EntityType<?>, EntityType<PortalGunProjectileEntity>> PORTAL_GUN_PROJECTILE = ENTITY_TYPES.register("portal_gun_projectile",
            () -> EntityType.Builder.<PortalGunProjectileEntity>of(PortalGunProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("portal_gun_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<LucidEntity>> LUCID = ENTITY_TYPES.register("lucid",
            () -> EntityType.Builder.of(LucidEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(10)
                    .build(entityKey("lucid")));
    public static final DeferredHolder<EntityType<?>, EntityType<VortexEntity>> VORTEX = ENTITY_TYPES.register("vortex",
            () -> EntityType.Builder.of(VortexEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(entityKey("vortex")));
    public static final DeferredHolder<EntityType<?>, EntityType<WindVortexEntity>> WIND_VORTEX = ENTITY_TYPES.register("wind_vortex",
            () -> EntityType.Builder.<WindVortexEntity>of(WindVortexEntity::new, MobCategory.MISC)
                    .sized(3.0F, 5.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build(entityKey("wind_vortex")));
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalBlackHoleEntity>> ROYAL_BLACK_HOLE = ENTITY_TYPES.register("royal_black_hole",
            () -> EntityType.Builder.<RoyalBlackHoleEntity>of(RoyalBlackHoleEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .fireImmune()
                    .build(entityKey("royal_black_hole")));
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalAssailantBlackHoleEntity>> ROYAL_ASSAILANT_BLACK_HOLE = ENTITY_TYPES.register("royal_assailant_black_hole",
            () -> EntityType.Builder.<RoyalAssailantBlackHoleEntity>of(RoyalAssailantBlackHoleEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .fireImmune()
                    .build(entityKey("royal_assailant_black_hole")));
    public static final DeferredHolder<EntityType<?>, EntityType<LucidBoltEntity>> LUCID_BOLT = ENTITY_TYPES.register("lucid_bolt",
            () -> EntityType.Builder.<LucidBoltEntity>of(LucidBoltEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("lucid_bolt")));

    public static final DeferredHolder<EntityType<?>, EntityType<KrakensGraspThrownTrident>> KRAKENS_GRASP_TRIDENT = ENTITY_TYPES.register("krakens_grasp_trident",
            () -> EntityType.Builder.<KrakensGraspThrownTrident>of(KrakensGraspThrownTrident::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .fireImmune()
                    .build(entityKey("krakens_grasp_trident")));

    public static final DeferredHolder<EntityType<?>, EntityType<TentacleEntity>> TENTACLE = ENTITY_TYPES.register("tentacle",
            () -> EntityType.Builder.of(TentacleEntity::new, MobCategory.MISC)
                    .sized(1.2F, 4.5F)
                    .clientTrackingRange(10)
                    .build(entityKey("tentacle")));

    public static final DeferredHolder<EntityType<?>, EntityType<ScorpionEntity>> SCORPION = ENTITY_TYPES.register("scorpion",
            () -> EntityType.Builder.of(ScorpionEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.5F, 1.0F)
                    .clientTrackingRange(8)
                    .fireImmune()
                    .build(entityKey("scorpion")));
    public static final DeferredHolder<EntityType<?>, EntityType<BasiliskEntity>> BASILISK = ENTITY_TYPES.register("basilisk",
            () -> EntityType.Builder.of(BasiliskEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(3.0F, 3.5F)
                    .clientTrackingRange(14)
                    .build(entityKey("basilisk")));
    public static final DeferredHolder<EntityType<?>, EntityType<EmperorScorpionEntity>> EMPEROR_SCORPION = ENTITY_TYPES.register("emperor_scorpion",
            () -> EntityType.Builder.of(EmperorScorpionEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(6.0F, 3.0F)
                    .clientTrackingRange(12)
                    .fireImmune()
                    .build(entityKey("emperor_scorpion")));

    public static final DeferredHolder<EntityType<?>, EntityType<ClawWallEntity>> EMPEROR_SCORPION_CLAW = ENTITY_TYPES.register("emperor_scorpion_claw",
            () -> EntityType.Builder.<ClawWallEntity>of(ClawWallEntity::new, MobCategory.MISC)
                    .sized(0.75F, 1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("emperor_scorpion_claw")));

    public static final DeferredHolder<EntityType<?>, EntityType<VenomGlobEntity>> EMPEROR_SCORPION_VENOM = ENTITY_TYPES.register("emperor_scorpion_venom",
            () -> EntityType.Builder.<VenomGlobEntity>of(VenomGlobEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("emperor_scorpion_venom")));

    public static final DeferredHolder<EntityType<?>, EntityType<EmptyShellEntity>> EMPEROR_SCORPION_SHELL = ENTITY_TYPES.register("emperor_scorpion_shell",
            () -> EntityType.Builder.<EmptyShellEntity>of(EmptyShellEntity::new, MobCategory.MISC)
                    .sized(4.4F, 2.2F)
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(entityKey("emperor_scorpion_shell")));
    public static final DeferredHolder<EntityType<?>, EntityType<LucidEyeProjectileEntity>> LUCID_PEARL_PROJECTILE = ENTITY_TYPES.register("lucid_pearl_projectile",
            () -> EntityType.Builder.<LucidEyeProjectileEntity>of(LucidEyeProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("lucid_pearl_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<VortexChargeProjectileEntity>> VORTEX_CHARGE_PROJECTILE = ENTITY_TYPES.register("vortex_charge_projectile",
            () -> EntityType.Builder.<VortexChargeProjectileEntity>of(VortexChargeProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("vortex_charge_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<CritterCageProjectileEntity>> CRITTER_CAGE_PROJECTILE = ENTITY_TYPES.register("critter_cage_projectile",
            () -> EntityType.Builder.<CritterCageProjectileEntity>of(CritterCageProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("critter_cage_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<LaunchedAnvilEntity>> LAUNCHED_ANVIL = ENTITY_TYPES.register("launched_anvil",
            () -> EntityType.Builder.<LaunchedAnvilEntity>of(LaunchedAnvilEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("launched_anvil")));
    public static final DeferredHolder<EntityType<?>, EntityType<WormHookProjectileEntity>> WORM_HOOK_PROJECTILE = ENTITY_TYPES.register("worm_hook_projectile",
            () -> EntityType.Builder.<WormHookProjectileEntity>of(WormHookProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("worm_hook_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<HushProjectileEntity>> HUSH_PROJECTILE = ENTITY_TYPES.register("hush_projectile",
            () -> EntityType.Builder.<HushProjectileEntity>of(HushProjectileEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("hush_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<BrutalflyOrbEntity>> BRUTALFLY_ORB = ENTITY_TYPES.register("brutalfly_orb",
            () -> EntityType.Builder.<BrutalflyOrbEntity>of(BrutalflyOrbEntity::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("brutalfly_orb")));
    public static final DeferredHolder<EntityType<?>, EntityType<ToreterrorEntity>> TORETERROR = ENTITY_TYPES.register("toreterror",
            () -> EntityType.Builder.of(ToreterrorEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(2.0F, 3.0F)
                    .clientTrackingRange(14)
                    .build(entityKey("toreterror")));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterBombEntity>> WATER_BOMB = ENTITY_TYPES.register("water_bomb",
            () -> EntityType.Builder.<WaterBombEntity>of(WaterBombEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(entityKey("water_bomb")));
    public static final DeferredHolder<EntityType<?>, EntityType<CrawlingBlightEntity>> CRAWLING_BLIGHT = ENTITY_TYPES.register("crawling_blight",
            () -> EntityType.Builder.of(CrawlingBlightEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.3F, 1.5F)
                    .clientTrackingRange(10)
                    .build(entityKey("crawling_blight")));
    public static final DeferredHolder<EntityType<?>, EntityType<SkulkingFrightEntity>> SKULKING_FRIGHT = ENTITY_TYPES.register("skulking_fright",
            () -> EntityType.Builder.of(SkulkingFrightEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.3F, 1.5F)
                    .clientTrackingRange(10)
                    .build(entityKey("skulking_fright")));
    public static final DeferredHolder<EntityType<?>, EntityType<ManticoreEntity>> MANTICORE = ENTITY_TYPES.register("manticore",
            () -> EntityType.Builder.of(ManticoreEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.95F, 2.75F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(entityKey("manticore")));
    public static final DeferredHolder<EntityType<?>, EntityType<JerryEntity>> JERRY = ENTITY_TYPES.register("jerry",
            () -> EntityType.Builder.of(JerryEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(1.4F, 1.4F)
                    .clientTrackingRange(10)
                    .build(entityKey("jerry")));
    public static final DeferredHolder<EntityType<?>, EntityType<CheepEntity>> CHEEP = ENTITY_TYPES.register("cheep",
            () -> EntityType.Builder.of(CheepEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(1.0F, 1.2F)
                    .clientTrackingRange(8)
                    .build(entityKey("cheep")));
    public static final DeferredHolder<EntityType<?>, EntityType<DorrieEntity>> DORRIE = ENTITY_TYPES.register("dorrie",
            () -> EntityType.Builder.of(DorrieEntity::new, MobCategory.CREATURE)
                    .sized(1.6F, 1.4F)
                    .clientTrackingRange(10)
                    .build(entityKey("dorrie")));
    public static final DeferredHolder<EntityType<?>, EntityType<HerculesBeetleEntity>> HERCULES_BEETLE = ENTITY_TYPES.register("hercules_beetle",
            () -> EntityType.Builder.of(HerculesBeetleEntity::new, MobCategory.MONSTER)
                    .sized(3.0F, 4.0F)
                    .clientTrackingRange(12)
                    .build(entityKey("hercules_beetle")));
    public static final DeferredHolder<EntityType<?>, EntityType<PrinceEntity>> PRINCE = ENTITY_TYPES.register("prince",
            () -> EntityType.Builder.of(PrinceEntity::new, MobCategory.CREATURE)
                    .sized(2.2F, 1.5F).clientTrackingRange(10).updateInterval(3).fireImmune().build(entityKey("prince")));
    public static final DeferredHolder<EntityType<?>, EntityType<PrincessEntity>> PRINCESS = ENTITY_TYPES.register("princess",
            () -> EntityType.Builder.of(PrincessEntity::new, MobCategory.CREATURE)
                    .sized(2.2F, 1.5F).clientTrackingRange(10).updateInterval(3).fireImmune().build(entityKey("princess")));
    public static final DeferredHolder<EntityType<?>, EntityType<KingEntity>> KING = ENTITY_TYPES.register("king",
            () -> EntityType.Builder.of(KingEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(KingEntity.GAMEPLAY_WIDTH, KingEntity.GAMEPLAY_HEIGHT)
                    .clientTrackingRange(16)
                    .updateInterval(3)
                    .fireImmune()
                    .build(entityKey("king")));
    public static final DeferredHolder<EntityType<?>, EntityType<QueenEntity>> QUEEN = ENTITY_TYPES.register("queen",
            () -> EntityType.Builder.of(QueenEntity::new, MobCategory.MONSTER)
                    .sized(QueenEntity.GAMEPLAY_WIDTH, QueenEntity.GAMEPLAY_HEIGHT)
                    .clientTrackingRange(16)
                    .updateInterval(3)
                    .fireImmune()
                    .build(entityKey("queen")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenShellEntity>> QUEEN_SHELL = ENTITY_TYPES.register("queen_shell",
            () -> EntityType.Builder.<QueenShellEntity>of(QueenShellEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_shell")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenTearEntity>> QUEEN_TEAR = ENTITY_TYPES.register("queen_tear",
            () -> EntityType.Builder.<QueenTearEntity>of(QueenTearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_tear")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenBeamEntity>> QUEEN_BEAM = ENTITY_TYPES.register("queen_beam",
            () -> EntityType.Builder.<QueenBeamEntity>of(QueenBeamEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_beam")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenJawsEntity>> QUEEN_JAWS = ENTITY_TYPES.register("queen_jaws",
            () -> EntityType.Builder.<QueenJawsEntity>of(QueenJawsEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_jaws")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenMarksEntity>> QUEEN_MARKS = ENTITY_TYPES.register("queen_marks",
            () -> EntityType.Builder.<QueenMarksEntity>of(QueenMarksEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_marks")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenFireballEntity>> QUEEN_FIREBALL = ENTITY_TYPES.register("queen_fireball",
            () -> EntityType.Builder.<QueenFireballEntity>of(QueenFireballEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_fireball")));

    public static final DeferredHolder<EntityType<?>, EntityType<QueenHeadEntity>> QUEEN_HEAD = ENTITY_TYPES.register("queen_head",
            () -> EntityType.Builder.<QueenHeadEntity>of(QueenHeadEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("queen_head")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingHeadEntity>> KING_HEAD = ENTITY_TYPES.register("king_head",
            () -> EntityType.Builder.<KingHeadEntity>of(KingHeadEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_head")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingSpikeEntity>> KING_SPIKE = ENTITY_TYPES.register("king_spike",
            () -> EntityType.Builder.<KingSpikeEntity>of(KingSpikeEntity::new, MobCategory.MISC)
                    .sized(1.0F, 3.0F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_spike")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingShotEntity>> KING_SHOT = ENTITY_TYPES.register("king_shot",
            () -> EntityType.Builder.<KingShotEntity>of(KingShotEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_shot")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingBeamEntity>> KING_BEAM = ENTITY_TYPES.register("king_beam",
            () -> EntityType.Builder.<KingBeamEntity>of(KingBeamEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_beam")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingHazardEntity>> KING_HAZARD = ENTITY_TYPES.register("king_hazard",
            () -> EntityType.Builder.<KingHazardEntity>of(KingHazardEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_hazard")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingBannerEntity>> KING_BANNER = ENTITY_TYPES.register("king_banner",
            () -> EntityType.Builder.<KingBannerEntity>of(KingBannerEntity::new, MobCategory.MISC)
                    .sized(1.5F, 6.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("king_banner")));

    public static final DeferredHolder<EntityType<?>, EntityType<KingCloudEntity>> KING_CLOUD = ENTITY_TYPES.register("king_cloud",
            () -> EntityType.Builder.<KingCloudEntity>of(KingCloudEntity::new, MobCategory.MISC)
                    .sized(3.0F, 1.0F)
                    .passengerAttachments(1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(entityKey("king_cloud")));
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalBoltEntity>> ROYAL_BOLT = ENTITY_TYPES.register("royal_bolt",
            () -> EntityType.Builder.<RoyalBoltEntity>of(RoyalBoltEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).fireImmune().build(entityKey("royal_bolt")));
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalIceSpikeEntity>> ROYAL_ICE_SPIKE = ENTITY_TYPES.register("royal_ice_spike",
            () -> EntityType.Builder.<RoyalIceSpikeEntity>of(RoyalIceSpikeEntity::new, MobCategory.MISC)
                    .sized(2.0F, 4.0F).clientTrackingRange(16).updateInterval(1).fireImmune().build(entityKey("royal_ice_spike")));
    public static final DeferredHolder<EntityType<?>, EntityType<OuranwoodDeerEntity>> OURANWOOD_DEER = ENTITY_TYPES.register("ouranwood_deer",
            () -> EntityType.Builder.of(OuranwoodDeerEntity::new, MobCategory.CREATURE)
                    .sized(1.125F, 1.75F)
                    .clientTrackingRange(8)
                    .build(entityKey("ouranwood_deer")));
    public static final DeferredHolder<EntityType<?>, EntityType<GlimmerEntity>> GLIMMER = ENTITY_TYPES.register("glimmer",
            () -> EntityType.Builder.of(GlimmerEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F)
                    .clientTrackingRange(8)
                    .build(entityKey("glimmer")));
    public static final DeferredHolder<EntityType<?>, EntityType<ElkaEntity>> ELKA = ENTITY_TYPES.register("elka",
            () -> EntityType.Builder.of(ElkaEntity::new, MobCategory.CREATURE)
                    .sized(2.2F, 3.5F)
                    .clientTrackingRange(10)
                    .build(entityKey("elka")));
    public static final DeferredHolder<EntityType<?>, EntityType<UpwardFallingBlockEntity>> UPWARD_FALLING_BLOCK = ENTITY_TYPES.register("upward_falling_block",
            () -> EntityType.Builder.<UpwardFallingBlockEntity>of(
                            UpwardFallingBlockEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(entityKey("upward_falling_block")));

    private AntarchyNeoforgeEntities() {}

    public static final DeferredHolder<EntityType<?>, EntityType<AntzillaEntity>> ANTZILLA = ENTITY_TYPES.register("antzilla",
            () -> EntityType.Builder.of(AntzillaEntity::new, MobCategory.MONSTER).notInPeaceful()
                    .sized(4.5F, 6.0F)
                    .eyeHeight(9.5F)
                    .clientTrackingRange(16)
                    .fireImmune()
                    .build(entityKey("antzilla")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntzillaMissileEntity>> ANTZILLA_MISSILE = ENTITY_TYPES.register("antzilla_missile",
            () -> EntityType.Builder.<AntzillaMissileEntity>of(AntzillaMissileEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("antzilla_missile")));
    public static final DeferredHolder<EntityType<?>, EntityType<WormPartEntity>> WORM_PART = ENTITY_TYPES.register("worm_part",
            () -> EntityType.Builder.<WormPartEntity>of(WormPartEntity::new, MobCategory.MISC)
                    .sized(WormPartEntity.SIZE, WormPartEntity.SIZE)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(entityKey("worm_part")));
    public static final DeferredHolder<EntityType<?>, EntityType<AlphaMantisPartEntity>> ALPHA_MANTIS_PART = ENTITY_TYPES.register("alpha_mantis_part",
            () -> EntityType.Builder.<AlphaMantisPartEntity>of(AlphaMantisPartEntity::new, MobCategory.MISC)
                    .sized(3.2F, 3.2F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(entityKey("alpha_mantis_part")));
    public static final DeferredHolder<EntityType<?>, EntityType<HerculesRockEntity>> HERCULES_ROCK = ENTITY_TYPES.register("hercules_rock",
            () -> EntityType.Builder.<HerculesRockEntity>of(HerculesRockEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("hercules_rock")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntzillaHiveEntity>> ANTZILLA_HIVE = ENTITY_TYPES.register("antzilla_hive",
            () -> EntityType.Builder.<AntzillaHiveEntity>of(AntzillaHiveEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(entityKey("antzilla_hive")));
    public static final DeferredHolder<EntityType<?>, EntityType<HiveOfferingEntity>> HIVE_OFFERING = ENTITY_TYPES.register("hive_offering",
            () -> EntityType.Builder.<HiveOfferingEntity>of(HiveOfferingEntity::new, MobCategory.MISC)
                    .sized(3.4F, 2.7F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build(entityKey("hive_offering")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntzillaRibEntity>> ANTZILLA_RIB = ENTITY_TYPES.register("antzilla_rib",
            () -> EntityType.Builder.<AntzillaRibEntity>of(AntzillaRibEntity::new, MobCategory.MISC)
                    .sized(2.4F, 14.0F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(entityKey("antzilla_rib")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntzillaCarcassEntity>> ANTZILLA_CARCASS = ENTITY_TYPES.register("antzilla_carcass",
            () -> EntityType.Builder.<AntzillaCarcassEntity>of(AntzillaCarcassEntity::new, MobCategory.MISC)
                    .sized(19.0F, 5.0F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(entityKey("antzilla_carcass")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntSwarmEntity>> ANT_SWARM = ENTITY_TYPES.register("ant_swarm",
            () -> EntityType.Builder.<AntSwarmEntity>of(AntSwarmEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.4F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(entityKey("ant_swarm")));
    public static final DeferredHolder<EntityType<?>, EntityType<AntBridgeEntity>> ANT_BRIDGE = ENTITY_TYPES.register("ant_bridge",
            () -> EntityType.Builder.<AntBridgeEntity>of(AntBridgeEntity::new, MobCategory.MISC)
                    .sized(1.0F, AntBridgeEntity.THICKNESS)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .build(entityKey("ant_bridge")));

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Antarchy.id(name));
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }

    static <T extends BaseAntEntity> EntityType<T> buildAntType(EntityType.EntityFactory<T> factory, MobCategory category, String name) {
        return EntityType.Builder.of(factory, category)
                .sized(0.6375F, 0.2125F)
                .clientTrackingRange(8)
                .build(entityKey(name));
    }

    static <T extends Cow> EntityType<T> buildCowType(EntityType.EntityFactory<T> factory, String name) {
        return EntityType.Builder.of(factory, MobCategory.CREATURE)
                .sized(0.9F, 1.4F)
                .clientTrackingRange(10)
                .build(entityKey(name));
    }
}
