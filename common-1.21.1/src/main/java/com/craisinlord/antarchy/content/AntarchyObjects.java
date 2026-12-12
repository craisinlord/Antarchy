package com.craisinlord.antarchy.content;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.AntNestBlockEntity;
import com.craisinlord.antarchy.content.block.entity.CritterCageBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.DimensionalTearMarkerBlockEntity;
import com.craisinlord.antarchy.content.block.entity.DreamCampfireBlockEntity;
import com.craisinlord.antarchy.content.block.entity.AntennaeBlockEntity;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import com.craisinlord.antarchy.content.block.entity.SpiracleBlockEntity;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import com.craisinlord.antarchy.content.block.entity.HushweedBlockEntity;
import com.craisinlord.antarchy.content.block.entity.LucidAnchorBlockEntity;
import com.craisinlord.antarchy.content.block.entity.RemembranceTorchBlockEntity;
import com.craisinlord.antarchy.content.block.entity.RoyalEggBlockEntity;
import com.craisinlord.antarchy.content.block.entity.SeashellBlockEntity;
import com.craisinlord.antarchy.content.block.entity.VortexLensBlockEntity;
import com.craisinlord.antarchy.content.block.entity.WaspNestBlockEntity;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserBaseParticleOptions;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserParticleOptions;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import com.craisinlord.antarchy.content.entity.BomberEntity;
import com.craisinlord.antarchy.content.entity.ButterflyEntity;
import com.craisinlord.antarchy.content.entity.CaterpillarEntity;
import com.craisinlord.antarchy.content.entity.CheepEntity;
import com.craisinlord.antarchy.content.entity.CrawlingBlightEntity;
import com.craisinlord.antarchy.content.entity.CritterCageProjectileEntity;
import com.craisinlord.antarchy.content.entity.DorrieEntity;
import com.craisinlord.antarchy.content.entity.EasterBunnyEntity;
import com.craisinlord.antarchy.content.entity.ElkaEntity;
import com.craisinlord.antarchy.content.entity.FlytrapEntity;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.emperor.ClawWallEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.craisinlord.antarchy.content.entity.emperor.VenomGlobEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaRibEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntBridgeEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarmEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.antarchy.content.entity.mantis.AlphaMantisPartEntity;
import com.craisinlord.antarchy.content.entity.HushProjectileEntity;
import com.craisinlord.antarchy.content.entity.LaunchedAnvilEntity;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import com.craisinlord.antarchy.content.entity.OuranwoodDeerEntity;
import com.craisinlord.antarchy.content.entity.ReverieEntity;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import com.craisinlord.antarchy.content.entity.StinkBugEntity;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.entity.WaspEntity;
import com.craisinlord.antarchy.content.entity.WaterBombEntity;
import com.craisinlord.antarchy.content.entity.WormHookProjectileEntity;
import com.craisinlord.antarchy.content.entity.HoverboardEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyOrbEntity;
import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerEntity;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerVariant;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenLimb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenMissile;
import com.craisinlord.antarchy.content.entity.kraken.KrakensGraspThrownTrident;
import com.craisinlord.antarchy.content.entity.kraken.TentacleEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareBiteEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmarePortalEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenShellEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenJawsEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenFireballEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
import com.craisinlord.antarchy.content.entity.king.KingHeadEntity;
import com.craisinlord.antarchy.content.entity.king.KingSpikeEntity;
import com.craisinlord.antarchy.content.entity.king.KingShotEntity;
import com.craisinlord.antarchy.content.entity.king.KingPropEntity;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.entity.royal.PrinceEntity;
import com.craisinlord.antarchy.content.entity.royal.PrincessEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalAssailantBlackHoleEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalBlackHoleEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalBoltEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalElementalProjectileEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalIceSpikeEntity;
import com.craisinlord.antarchy.content.entity.stratoshark.StratosharkEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexChargeProjectileEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexEntity;
import com.craisinlord.antarchy.content.entity.vortex.WindVortexEntity;
import com.craisinlord.antarchy.content.menu.DorrieInventoryMenu;
import com.craisinlord.antarchy.content.menu.GiantFryingPanMenu;
import com.craisinlord.antarchy.content.menu.RoyalJudgmentMenu;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import com.craisinlord.antarchy.content.fossil.FossilRarity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

public final class AntarchyObjects {
    private static final Supplier<?> UNBOUND = () -> {
        throw new IllegalStateException("Antarchy object supplier was accessed before registration finished");
    };

    public static final Supplier<EntityType<EasterBunnyEntity>> EASTER_BUNNY = lookup(Registries.ENTITY_TYPE, "easter_bunny");
    public static final Supplier<EntityType<FlyingSquirrelEntity>> FLYING_SQUIRREL = lookup(Registries.ENTITY_TYPE, "flying_squirrel");
    public static final Supplier<EntityType<KrakenEntity>> KRAKEN = lookup(Registries.ENTITY_TYPE, "kraken");
    public static final Supplier<EntityType<MissileSquidEntity>> MISSILE_SQUID = lookup(Registries.ENTITY_TYPE, "missile_squid");
    public static final Supplier<EntityType<KrakenLimb>> KRAKEN_LIMB = lookup(Registries.ENTITY_TYPE, "kraken_limb");
    public static final Supplier<EntityType<KrakenMissile>> KRAKEN_MISSILE = lookup(Registries.ENTITY_TYPE, "kraken_missile");
    public static final Supplier<EntityType<KrakenBomb>> KRAKEN_BOMB = lookup(Registries.ENTITY_TYPE, "kraken_bomb");
    public static final Supplier<EntityType<TentacleEntity>> TENTACLE = lookup(Registries.ENTITY_TYPE, "tentacle");
    public static final Supplier<EntityType<KrakensGraspThrownTrident>> KRAKENS_GRASP_TRIDENT = lookup(Registries.ENTITY_TYPE, "krakens_grasp_trident");
    public static final Supplier<EntityType<OctopusBombEntity>> OCTOPUS_BOMB = lookup(Registries.ENTITY_TYPE, "octopus_bomb");
    public static final Supplier<EntityType<NightmareEntity>> NIGHTMARE = lookup(Registries.ENTITY_TYPE, "nightmare");
    public static final Supplier<EntityType<NightmarePortalEntity>> NIGHTMARE_PORTAL = lookup(Registries.ENTITY_TYPE, "nightmare_portal");
    public static final Supplier<EntityType<DimensionalTearEntity>> DIMENSIONAL_TEAR = lookup(Registries.ENTITY_TYPE, "dimensional_tear");
    public static final Supplier<Block> REMEMBRANCE_TORCH = lookup(Registries.BLOCK, "remembrance_torch");
    public static final Supplier<BlockEntityType<RemembranceTorchBlockEntity>> REMEMBRANCE_TORCH_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "remembrance_torch");
    public static final Supplier<Block> DIMENSIONAL_TEAR_MARKER = lookup(Registries.BLOCK, "dimensional_tear_marker");
    public static final Supplier<BlockEntityType<DimensionalTearMarkerBlockEntity>> DIMENSIONAL_TEAR_MARKER_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "dimensional_tear_marker");
    public static final Supplier<EntityType<NightmareBiteEntity>> NIGHTMARE_BITE = lookup(Registries.ENTITY_TYPE, "nightmare_bite");
    public static final Supplier<EntityType<LucidEntity>> LUCID = lookup(Registries.ENTITY_TYPE, "lucid");
    public static final Supplier<EntityType<VortexEntity>> VORTEX = lookup(Registries.ENTITY_TYPE, "vortex");
    public static final Supplier<EntityType<WindVortexEntity>> WIND_VORTEX = lookup(Registries.ENTITY_TYPE, "wind_vortex");
    public static final Supplier<EntityType<VortexChargeProjectileEntity>> VORTEX_CHARGE_PROJECTILE = lookup(Registries.ENTITY_TYPE, "vortex_charge_projectile");
    public static final Supplier<EntityType<RoyalBlackHoleEntity>> ROYAL_BLACK_HOLE = lookup(Registries.ENTITY_TYPE, "royal_black_hole");
    public static final Supplier<EntityType<RoyalAssailantBlackHoleEntity>> ROYAL_ASSAILANT_BLACK_HOLE = lookup(Registries.ENTITY_TYPE, "royal_assailant_black_hole");
    public static final Supplier<Block> VORTEX_LENS = lookup(Registries.BLOCK, "vortex_lens");
    public static final Supplier<BlockEntityType<VortexLensBlockEntity>> VORTEX_LENS_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "vortex_lens");
    public static final Supplier<EntityType<MolewormEntity>> MOLEWORM = lookup(Registries.ENTITY_TYPE, "moleworm");
    public static final Supplier<EntityType<MantisEntity>> MANTIS = lookup(Registries.ENTITY_TYPE, "mantis");
    public static final Supplier<EntityType<AlphaMantisPartEntity>> ALPHA_MANTIS_PART = lookup(Registries.ENTITY_TYPE, "alpha_mantis_part");
    public static final Supplier<EntityType<BedBugEntity>> BED_BUG = lookup(Registries.ENTITY_TYPE, "bed_bug");
    public static final Supplier<EntityType<WaspEntity>> WASP = lookup(Registries.ENTITY_TYPE, "wasp");
    public static final Supplier<EntityType<BomberEntity>> BOMBER = lookup(Registries.ENTITY_TYPE, "bomber");
    public static final Supplier<EntityType<ScorpionEntity>> SCORPION = lookup(Registries.ENTITY_TYPE, "scorpion");
    public static final Supplier<EntityType<CaterpillarEntity>> CATERPILLAR = lookup(Registries.ENTITY_TYPE, "caterpillar");
    public static final Supplier<EntityType<ButterflyEntity>> BUTTERFLY = lookup(Registries.ENTITY_TYPE, "butterfly");
    public static final Supplier<EntityType<ReverieEntity>> REVERIE = lookup(Registries.ENTITY_TYPE, "reverie");
    public static final Supplier<EntityType<FlytrapEntity>> FLYTRAP = lookup(Registries.ENTITY_TYPE, "flytrap");
    public static final Supplier<EntityType<BrutalflyEntity>> BRUTALFLY = lookup(Registries.ENTITY_TYPE, "brutalfly");
    public static final Supplier<EntityType<HoverboardEntity>> HOVERBOARD = lookup(Registries.ENTITY_TYPE, "hoverboard");
    public static final Supplier<EntityType<BrutalflyOrbEntity>> BRUTALFLY_ORB = lookup(Registries.ENTITY_TYPE, "brutalfly_orb");
    public static final Supplier<EntityType<HushProjectileEntity>> HUSH_PROJECTILE = lookup(Registries.ENTITY_TYPE, "hush_projectile");
    public static final Supplier<EntityType<ToreterrorEntity>> TORETERROR = lookup(Registries.ENTITY_TYPE, "toreterror");
    public static final Supplier<EntityType<WaterBombEntity>> WATER_BOMB = lookup(Registries.ENTITY_TYPE, "water_bomb");
    public static final Supplier<EntityType<CrawlingBlightEntity>> CRAWLING_BLIGHT = lookup(Registries.ENTITY_TYPE, "crawling_blight");
    public static final Supplier<EntityType<SkulkingFrightEntity>> SKULKING_FRIGHT = lookup(Registries.ENTITY_TYPE, "skulking_fright");
    public static final Supplier<EntityType<ManticoreEntity>> MANTICORE = lookup(Registries.ENTITY_TYPE, "manticore");
    public static final Supplier<EntityType<StinkBugEntity>> STINK_BUG = lookup(Registries.ENTITY_TYPE, "stink_bug");
    public static final Supplier<EntityType<RollyPollyEntity>> ROLLY_POLLY = lookup(Registries.ENTITY_TYPE, "rolly_polly");
    public static final Supplier<EntityType<CheepEntity>> CHEEP = lookup(Registries.ENTITY_TYPE, "cheep");
    public static final Supplier<EntityType<DorrieEntity>> DORRIE = lookup(Registries.ENTITY_TYPE, "dorrie");
    public static final Supplier<EntityType<HerculesBeetleEntity>> HERCULES_BEETLE = lookup(Registries.ENTITY_TYPE, "hercules_beetle");
    public static final Supplier<EntityType<HerculesRockEntity>> HERCULES_ROCK = lookup(Registries.ENTITY_TYPE, "hercules_rock");
    public static final Supplier<EntityType<ClawWallEntity>> EMPEROR_SCORPION_CLAW = lookup(Registries.ENTITY_TYPE, "emperor_scorpion_claw");
    public static final Supplier<EntityType<VenomGlobEntity>> EMPEROR_SCORPION_VENOM = lookup(Registries.ENTITY_TYPE, "emperor_scorpion_venom");
    public static final Supplier<EntityType<EmptyShellEntity>> EMPEROR_SCORPION_SHELL = lookup(Registries.ENTITY_TYPE, "emperor_scorpion_shell");
    public static final Supplier<EntityType<AntzillaEntity>> ANTZILLA = lookup(Registries.ENTITY_TYPE, "antzilla");
    public static final Supplier<EntityType<AntzillaMissileEntity>> ANTZILLA_MISSILE = lookup(Registries.ENTITY_TYPE, "antzilla_missile");
    public static final Supplier<EntityType<AntzillaRibEntity>> ANTZILLA_RIB = lookup(Registries.ENTITY_TYPE, "antzilla_rib");
    public static final Supplier<EntityType<AntSwarmEntity>> ANT_SWARM = lookup(Registries.ENTITY_TYPE, "ant_swarm");
    public static final Supplier<EntityType<AntBridgeEntity>> ANT_BRIDGE = lookup(Registries.ENTITY_TYPE, "ant_bridge");
    public static final Supplier<EntityType<AntzillaCarcassEntity>> ANTZILLA_CARCASS = lookup(Registries.ENTITY_TYPE, "antzilla_carcass");
    public static final Supplier<Item> ANTZILLA_SCALE = lookup(Registries.ITEM, "antzilla_scale");
    public static final Supplier<Item> FISSION_HEART = lookup(Registries.ITEM, "fission_heart");
    public static final Supplier<EntityType<PrinceEntity>> PRINCE = lookup(Registries.ENTITY_TYPE, "prince");
    public static final Supplier<EntityType<PrincessEntity>> PRINCESS = lookup(Registries.ENTITY_TYPE, "princess");
    public static final Supplier<EntityType<RoyalBoltEntity>> ROYAL_BOLT = lookup(Registries.ENTITY_TYPE, "royal_bolt");
    public static final Supplier<EntityType<RoyalElementalProjectileEntity>> ROYAL_ELEMENTAL_PROJECTILE = lookup(Registries.ENTITY_TYPE, "royal_elemental_projectile");
    public static final Supplier<EntityType<RoyalIceSpikeEntity>> ROYAL_ICE_SPIKE = lookup(Registries.ENTITY_TYPE, "royal_ice_spike");
    public static final Supplier<EntityType<KingEntity>> KING = lookup(Registries.ENTITY_TYPE, "king");
    public static final Supplier<EntityType<QueenEntity>> QUEEN = lookup(Registries.ENTITY_TYPE, "queen");
    public static final Supplier<EntityType<QueenShellEntity>> QUEEN_SHELL = lookup(Registries.ENTITY_TYPE, "queen_shell");
    public static final Supplier<EntityType<QueenTearEntity>> QUEEN_TEAR = lookup(Registries.ENTITY_TYPE, "queen_tear");
    public static final Supplier<EntityType<QueenBeamEntity>> QUEEN_BEAM = lookup(Registries.ENTITY_TYPE, "queen_beam");
    public static final Supplier<EntityType<QueenJawsEntity>> QUEEN_JAWS = lookup(Registries.ENTITY_TYPE, "queen_jaws");
    public static final Supplier<EntityType<QueenFireballEntity>> QUEEN_FIREBALL = lookup(Registries.ENTITY_TYPE, "queen_fireball");
    public static final Supplier<EntityType<QueenHeadEntity>> QUEEN_HEAD = lookup(Registries.ENTITY_TYPE, "queen_head");
    public static final Supplier<EntityType<KingHeadEntity>> KING_HEAD = lookup(Registries.ENTITY_TYPE, "king_head");
    public static final Supplier<EntityType<KingSpikeEntity>> KING_SPIKE = lookup(Registries.ENTITY_TYPE, "king_spike");
    public static final Supplier<EntityType<KingShotEntity>> KING_SHOT = lookup(Registries.ENTITY_TYPE, "king_shot");
    public static final Supplier<EntityType<KingPropEntity>> KING_PROP = lookup(Registries.ENTITY_TYPE, "king_prop");
    public static final Supplier<Block> PRINCE_EGG = lookup(Registries.BLOCK, "prince_egg");
    public static final Supplier<Block> PRINCESS_EGG = lookup(Registries.BLOCK, "princess_egg");
    public static final Supplier<BlockEntityType<RoyalEggBlockEntity>> ROYAL_EGG_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "royal_egg");
    public static final Supplier<EntityType<OuranwoodDeerEntity>> OURANWOOD_DEER = lookup(Registries.ENTITY_TYPE, "ouranwood_deer");
    public static final Supplier<EntityType<GlimmerEntity>> GLIMMER = lookup(Registries.ENTITY_TYPE, "glimmer");
    public static final Supplier<EntityType<StratosharkEntity>> STRATOSHARK = lookup(Registries.ENTITY_TYPE, "stratoshark");
    public static final Supplier<Item> SPIRIT_APPLE = lookup(Registries.ITEM, "spirit_apple");
    public static final Supplier<EntityType<ElkaEntity>> ELKA = lookup(Registries.ENTITY_TYPE, "elka");
    public static final Supplier<Item> PEACH = lookup(Registries.ITEM, "peach");
    public static final Supplier<Item> CORN = lookup(Registries.ITEM, "corn");
    public static final Supplier<Item> CORN_SEEDS = lookup(Registries.ITEM, "corn_seeds");
    public static final Supplier<Block> WILD_CORN = lookup(Registries.BLOCK, "wild_corn");
    public static final Supplier<Block> STAR_CORAL_BLOCK = lookup(Registries.BLOCK, "star_coral_block");
    public static final Supplier<Block> STAR_CORAL = lookup(Registries.BLOCK, "star_coral");
    public static final Supplier<Block> STAR_CORAL_FAN = lookup(Registries.BLOCK, "star_coral_fan");
    public static final Supplier<Item> COOKED_CORNDOG = lookup(Registries.ITEM, "cooked_corndog");
    public static final Supplier<Item> GLIMMER_BOTTLE = lookup(Registries.ITEM, "glimmer_bottle");
    public static final Supplier<DataComponentType<GlimmerVariant>> GLIMMER_VARIANT_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "glimmer_variant");
    public static final Supplier<MenuType<DorrieInventoryMenu>> DORRIE_INVENTORY_MENU = lookup(Registries.MENU, "dorrie_inventory");
    public static final Supplier<MenuType<RoyalJudgmentMenu>> ROYAL_JUDGMENT_MENU = lookup(Registries.MENU, "royal_judgment");
    public static final Supplier<MenuType<GiantFryingPanMenu>> GIANT_FRYING_PAN_MENU = lookup(Registries.MENU, "giant_frying_pan");
    public static final Supplier<Block> DUPLICATOR_LOG = lookup(Registries.BLOCK, "duplicator_log");
    public static final Supplier<Block> DUPLICATOR_SAPLING = lookup(Registries.BLOCK, "duplicator_sapling");
    public static final Supplier<Block> DUCT_TAPE = lookup(Registries.BLOCK, "duct_tape");
    public static final Supplier<Block> INFESTED_ROOTED_DIRT = lookup(Registries.BLOCK, "infested_rooted_dirt");
    public static final Supplier<Block> INFESTED_COARSE_DIRT = lookup(Registries.BLOCK, "infested_coarse_dirt");
    public static final Supplier<Block> NYXITE = lookup(Registries.BLOCK, "nyxite");
    public static final Supplier<Block> SHELLSTONE = lookup(Registries.BLOCK, "shellstone");
    public static final Supplier<Block> POLISHED_SHELLSTONE = lookup(Registries.BLOCK, "polished_shellstone");
    public static final Supplier<Block> SHELLSTONE_BRICKS = lookup(Registries.BLOCK, "shellstone_bricks");
    public static final Supplier<Block> CHISELED_SHELLSTONE = lookup(Registries.BLOCK, "chiseled_shellstone");
    public static final Supplier<Block> MOSSY_SHELLSTONE_BRICKS = lookup(Registries.BLOCK, "mossy_shellstone_bricks");
    public static final Supplier<Block> CRACKED_SHELLSTONE_BRICKS = lookup(Registries.BLOCK, "cracked_shellstone_bricks");
    public static final Supplier<Block> MOSSY_SHELLSTONE_BRICK_STAIRS = lookup(Registries.BLOCK, "mossy_shellstone_brick_stairs");
    public static final Supplier<Block> MOSSY_SHELLSTONE_BRICK_SLAB = lookup(Registries.BLOCK, "mossy_shellstone_brick_slab");
    public static final Supplier<Block> MOSSY_SHELLSTONE_BRICK_WALL = lookup(Registries.BLOCK, "mossy_shellstone_brick_wall");
    public static final Supplier<Block> SHELLSTONE_STAIRS = lookup(Registries.BLOCK, "shellstone_stairs");
    public static final Supplier<Block> SHELLSTONE_SLAB = lookup(Registries.BLOCK, "shellstone_slab");
    public static final Supplier<Block> SHELLSTONE_WALL = lookup(Registries.BLOCK, "shellstone_wall");
    public static final Supplier<Block> POLISHED_SHELLSTONE_STAIRS = lookup(Registries.BLOCK, "polished_shellstone_stairs");
    public static final Supplier<Block> POLISHED_SHELLSTONE_SLAB = lookup(Registries.BLOCK, "polished_shellstone_slab");
    public static final Supplier<Block> POLISHED_SHELLSTONE_WALL = lookup(Registries.BLOCK, "polished_shellstone_wall");
    public static final Supplier<Block> SHELLSTONE_BRICK_STAIRS = lookup(Registries.BLOCK, "shellstone_brick_stairs");
    public static final Supplier<Block> SHELLSTONE_BRICK_SLAB = lookup(Registries.BLOCK, "shellstone_brick_slab");
    public static final Supplier<Block> SHELLSTONE_BRICK_WALL = lookup(Registries.BLOCK, "shellstone_brick_wall");
    public static final Supplier<Block> CLOUD_BLOCK = lookup(Registries.BLOCK, "cloud_block");
    public static final Supplier<Block> FLYTRAP_GOO_BLOCK = lookup(Registries.BLOCK, "flytrap_goo_block");
    public static final Supplier<Block> PALE_NYXITE = lookup(Registries.BLOCK, "pale_nyxite");
    public static final Supplier<Block> NYXITE_SPIKE = lookup(Registries.BLOCK, "nyxite_spike");
    public static final Supplier<Block> CHITIN_BLOCK = lookup(Registries.BLOCK, "chitin_block");
    public static final Supplier<Block> CHITIN_SPIKE = lookup(Registries.BLOCK, "chitin_spike");
    public static final Supplier<Block> POTENT_NYXITE = lookup(Registries.BLOCK, "potent_nyxite");
    public static final Supplier<Block> ANTIMETAL = lookup(Registries.BLOCK, "antimetal");
    public static final Supplier<Block> POLISHED_ANTIMETAL = lookup(Registries.BLOCK, "polished_antimetal");
    public static final Supplier<Block> BUDDING_BLOOD_CRYSTAL = lookup(Registries.BLOCK, "budding_blood_crystal");
    public static final Supplier<Block> SMALL_BLOOD_CRYSTAL_BUD = lookup(Registries.BLOCK, "small_blood_crystal_bud");
    public static final Supplier<Block> MEDIUM_BLOOD_CRYSTAL_BUD = lookup(Registries.BLOCK, "medium_blood_crystal_bud");
    public static final Supplier<Block> LARGE_BLOOD_CRYSTAL_BUD = lookup(Registries.BLOCK, "large_blood_crystal_bud");
    public static final Supplier<Block> BLOOD_CRYSTAL_CRYSTAL = lookup(Registries.BLOCK, "blood_crystal_cluster");
    public static final Supplier<Item> OURANWOOD_ACORN = lookup(Registries.ITEM, "ouranwood_acorn");
    public static final Supplier<Item> KRAKEN_TOOTH = lookup(Registries.ITEM, "kraken_tooth");
    public static final Supplier<Item> KRAKEN_TENTACLE = lookup(Registries.ITEM, "kraken_tentacle");
    public static final Supplier<Item> KRAKENS_GRASP = lookup(Registries.ITEM, "krakens_grasp");
    public static final Supplier<Item> MOGGLES = lookup(Registries.ITEM, "moggles");
    public static final Supplier<Item> REVERIE_BOTTLE = lookup(Registries.ITEM, "reverie_bottle");
    public static final Supplier<Item> CRITTER_CAGE = lookup(Registries.ITEM, "critter_cage");
    public static final Supplier<Item> STATUE_ITEM = lookup(Registries.ITEM, "statue");
    public static final Supplier<Item> FALLEN_KING_CROWN = lookup(Registries.ITEM, "fallen_king_crown");
    public static final Supplier<Block> FALLEN_KING_CROWN_BLOCK = lookup(Registries.BLOCK, "fallen_king_crown");
    public static final Supplier<Item> STINK_BUG_ITEM = lookup(Registries.ITEM, "stink_bug");
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> DREAD = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<Attribute>> DOUBLE_DAMAGE_CHANCE = (Supplier<Holder<Attribute>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<Attribute>> BLOODGLASS_MAX_HEARTS = (Supplier<Holder<Attribute>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> BLOODGLASS_WARD = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> PARALYZED_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> INVERTED_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> STINKY_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> GLIMMERING_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> REMEMBRANCE_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> ROYAL_VITALITY_PENALTY_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> BLEEDING_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> BLOOD_MOON_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> SAUCED_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> EMPEROR_VENOM_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    @SuppressWarnings("unchecked")
    public static Supplier<Holder<MobEffect>> IRRADIATED_EFFECT = (Supplier<Holder<MobEffect>>) UNBOUND;
    public static final Supplier<Fluid> LUMEN = lookup(Registries.FLUID, "lumen");
    public static final Supplier<Fluid> FLOWING_LUMEN = lookup(Registries.FLUID, "flowing_lumen");
    public static final Supplier<Item> LUMEN_BUCKET = lookup(Registries.ITEM, "lumen_bucket");
    public static final Supplier<Block> LUMEN_BLOCK = lookup(Registries.BLOCK, "lumen");
    public static final Supplier<Block> LUMEN_FROGLIGHT = lookup(Registries.BLOCK, "lumen_froglight");
    public static final Supplier<Block> GLIMMERING_REED = lookup(Registries.BLOCK, "glimmering_reed");
    public static final Supplier<Block> OURANWOOD_ACORN_BLOCK = lookup(Registries.BLOCK, "ouranwood_acorn");
    public static final Supplier<Block> MOSSY_OURANWOOD_LOG = lookup(Registries.BLOCK, "mossy_ouranwood_log");
    public static final Supplier<Block> MOSSY_OURANWOOD_WOOD = lookup(Registries.BLOCK, "mossy_ouranwood_wood");
    public static final Supplier<Block> ORANGE_MILKWEED = lookup(Registries.BLOCK, "orange_milkweed");
    public static final Supplier<Block> PINK_MILKWEED = lookup(Registries.BLOCK, "pink_milkweed");
    public static final Supplier<Block> BED_BUG_EGG = lookup(Registries.BLOCK, "bed_bug_egg");
    public static final Supplier<Block> CRAWLING_BLIGHT_EGGS = lookup(Registries.BLOCK, "crawling_blight_egg");
    public static final Supplier<Block> SKULKING_FRIGHT_EGGS = lookup(Registries.BLOCK, "skulking_fright_egg");
    public static final Supplier<Block> WASP_NEST = lookup(Registries.BLOCK, "wasp_nest");
    public static final Supplier<Block> UMBRAL_MOSS_BLOCK = lookup(Registries.BLOCK, "umbral_moss_block");
    public static final Supplier<Block> UMBRAL_MOSS_CARPET = lookup(Registries.BLOCK, "umbral_moss_carpet");
    public static final Supplier<Block> BLUSH_MOSS_BLOCK = lookup(Registries.BLOCK, "blush_moss_block");
    public static final Supplier<Block> BLUSH_MOSS_CARPET = lookup(Registries.BLOCK, "blush_moss_carpet");
    public static final Supplier<Block> HUSHWEED = lookup(Registries.BLOCK, "hushweed");
    public static final Supplier<Block> SQUIRREL_NEST_BLOCK = lookup(Registries.BLOCK, "ouranwood_squirrel_nest");
    public static final Supplier<Block> BRUTALFLY_COCOON_SPAWNER = lookup(Registries.BLOCK, "brutalfly_cocoon_spawner");
    public static final Supplier<Block> GIANT_LILY_PAD = lookup(Registries.BLOCK, "giant_lily_pad");
    public static final Supplier<Block> LOTUS = lookup(Registries.BLOCK, "lotus");
    public static final Supplier<Block> SEASHELL = lookup(Registries.BLOCK, "seashell");
    public static final Supplier<Block> CRITTER_CAGE_BLOCK = lookup(Registries.BLOCK, "critter_cage_block");
    public static final Supplier<Block> STATUE_BLOCK = lookup(Registries.BLOCK, "statue");
    public static final Supplier<Block> LOAM = lookup(Registries.BLOCK, "loam");
    public static final Supplier<Block> PRIMORDIAL_LOAM = lookup(Registries.BLOCK, "primordial_loam");
    public static final Supplier<Block> PRIMORDIAL_GRASS = lookup(Registries.BLOCK, "primordial_grass");
    public static final Supplier<Block> LUCID_ANCHOR = lookup(Registries.BLOCK, "lucid_anchor");
    public static final Supplier<BlockEntityType<AntNestBlockEntity>> ANT_NEST_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "ant_nest");
    public static final Supplier<BlockEntityType<DreamCampfireBlockEntity>> DREAM_CAMPFIRE_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "dream_campfire");
    public static final Supplier<BlockEntityType<WaspNestBlockEntity>> WASP_NEST_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "wasp_nest");
    public static final Supplier<BlockEntityType<HushweedBlockEntity>> HUSHWEED_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "hushweed");
    public static final Supplier<BlockEntityType<SeashellBlockEntity>> SEASHELL_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "seashell");
    public static final Supplier<BlockEntityType<CritterCageBlockEntity>> CRITTER_CAGE_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "critter_cage_block");
    public static final Supplier<BlockEntityType<StatueBlockEntity>> STATUE_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "statue");
    public static final Supplier<BlockEntityType<LucidAnchorBlockEntity>> LUCID_ANCHOR_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "lucid_anchor");
    public static final Supplier<SimpleParticleType> STINKY_GAS = lookup(Registries.PARTICLE_TYPE, "stinky_gas");
    public static final Supplier<SimpleParticleType> SPIRACLE_FOG = lookup(Registries.PARTICLE_TYPE, "spiracle_fog");
    public static final Supplier<SimpleParticleType> BUG_SPRAY_PARTICLE = lookup(Registries.PARTICLE_TYPE, "bug_spray");
    public static final Supplier<SimpleParticleType> NIGHTMARE_FIRE_FLAME = lookup(Registries.PARTICLE_TYPE, "nightmare_fire_flame");
    public static final Supplier<SimpleParticleType> STINKY_FLY = lookup(Registries.PARTICLE_TYPE, "stinky_fly");
    public static final Supplier<SimpleParticleType> PEACH_LEAVES_PARTICLE = lookup(Registries.PARTICLE_TYPE, "peach_leaves_particle");
    public static final Supplier<SimpleParticleType> ANTZILLA_ACID_PUFF = lookup(Registries.PARTICLE_TYPE, "antzilla_acid_puff");
    public static final Supplier<SimpleParticleType> ANTZILLA_HOT_PUFF = lookup(Registries.PARTICLE_TYPE, "antzilla_hot_puff");
    public static final Supplier<SimpleParticleType> ANTZILLA_SMOKE_PUFF = lookup(Registries.PARTICLE_TYPE, "antzilla_smoke_puff");
    public static final Supplier<SimpleParticleType> LOTUS_POLLEN = lookup(Registries.PARTICLE_TYPE, "lotus_pollen");
    public static final Supplier<SimpleParticleType> TEMPORAL_GLINT_SLOW = lookup(Registries.PARTICLE_TYPE, "temporal_glint_slow");
    public static final Supplier<SimpleParticleType> TEMPORAL_GLINT_FAST = lookup(Registries.PARTICLE_TYPE, "temporal_glint_fast");
    public static final Supplier<SimpleParticleType> LUCID_BOLT_IMPACT_SMALL = lookup(Registries.PARTICLE_TYPE, "lucid_bolt_impact_small");
    public static final Supplier<SimpleParticleType> LUCID_BOLT_IMPACT_LARGE = lookup(Registries.PARTICLE_TYPE, "lucid_bolt_impact_large");
    public static final Supplier<SimpleParticleType> FIREFLY_PARTICLE = lookup(Registries.PARTICLE_TYPE, "firefly");
    public static final Supplier<SimpleParticleType> GROUND_MIST = lookup(Registries.PARTICLE_TYPE, "ground_mist");
    public static final Supplier<ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_BASE = lookup(Registries.PARTICLE_TYPE, "inverted_geyser_base");
    public static final Supplier<ParticleType<InvertedGeyserParticleOptions>> INVERTED_GEYSER_PLUME = lookup(Registries.PARTICLE_TYPE, "inverted_geyser_plume");
    public static final Supplier<ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_POOF = lookup(Registries.PARTICLE_TYPE, "inverted_geyser_poof");
    public static final Supplier<DataComponentType<FossilRarity>> FOSSIL_RARITY_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "fossil_rarity");
    public static final Supplier<DataComponentType<Unit>> AMERICAN_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "american");
    public static final Supplier<EntityType<CritterCageProjectileEntity>> CRITTER_CAGE_PROJECTILE = lookup(Registries.ENTITY_TYPE, "critter_cage_projectile");
    public static final Supplier<EntityType<LaunchedAnvilEntity>> LAUNCHED_ANVIL = lookup(Registries.ENTITY_TYPE, "launched_anvil");
    public static final Supplier<EntityType<WormHookProjectileEntity>> WORM_HOOK_PROJECTILE = lookup(Registries.ENTITY_TYPE, "worm_hook_projectile");
    public static final Supplier<Item> WORM_HOOK = lookup(Registries.ITEM, "worm_hook");
    public static final Supplier<DataComponentType<ResourceLocation>> CRITTER_CAGE_ENTITY_TYPE_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "critter_cage_entity_type");
    public static final Supplier<DataComponentType<Integer>> CRITTER_CAGE_PRIMARY_COLOR_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "critter_cage_primary_color");
    public static final Supplier<DataComponentType<Integer>> CRITTER_CAGE_SECONDARY_COLOR_COMPONENT = lookup(Registries.DATA_COMPONENT_TYPE, "critter_cage_secondary_color");
    public static final Supplier<Block> CRYSTALLIZED_AMBER = lookup(Registries.BLOCK, "crystallized_amber");
    public static final Supplier<Block> WAKING_WOMB = lookup(Registries.BLOCK, "waking_womb");
    public static final Supplier<Block> ELDER_BROOD_WOMB = lookup(Registries.BLOCK, "elder_brood_womb");
    public static final Supplier<Block> BROOD_WOMB = lookup(Registries.BLOCK, "brood_womb");
    public static final Supplier<Item> ULTIMATE_BRUSH = lookup(Registries.ITEM, "ultimate_brush");
    public static final Supplier<BlockEntityType<CrystallizedAmberBlockEntity>> CRYSTALLIZED_AMBER_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "crystallized_amber");
    public static final Supplier<BlockEntityType<BroodWombBlockEntity>> BROOD_WOMB_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "brood_womb");
    public static final Supplier<BlockEntityType<SpiracleBlockEntity>> SPIRACLE_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "spiracle");
    public static final Supplier<BlockEntityType<AntennaeBlockEntity>> ANTENNAE_BLOCK_ENTITY = lookup(Registries.BLOCK_ENTITY_TYPE, "antennae");
    public static final Supplier<RecipeType<BileDigestionRecipe>> BILE_DIGESTION_RECIPE_TYPE = lookup(Registries.RECIPE_TYPE, "bile_digestion");

    private AntarchyObjects() {
    }

    private static <T> Supplier<T> lookup(ResourceKey<? extends Registry<? super T>> registryKey, String path) {
        return new Supplier<>() {
            private T value;

            @Override
            @SuppressWarnings("unchecked")
            public T get() {
                if (this.value == null) {
                    Registry<?> registry = BuiltInRegistries.REGISTRY.get(registryKey.location());
                    Object found = registry == null
                            ? null
                            : registry.getOptional(Antarchy.id(path)).orElse(null);
                    if (found == null) {
                        throw new IllegalStateException("Antarchy object supplier was accessed before registration finished");
                    }
                    this.value = (T) found;
                }
                return this.value;
            }
        };
    }

    public static void setDread(Supplier<Holder<MobEffect>> supplier) {
        DREAD = supplier;
    }

    public static void setDoubleDamageChance(Supplier<Holder<Attribute>> supplier) {
        DOUBLE_DAMAGE_CHANCE = supplier;
    }

    public static void setBloodglassMaxHearts(Supplier<Holder<Attribute>> supplier) {
        BLOODGLASS_MAX_HEARTS = supplier;
    }

    public static void setBloodglassWard(Supplier<Holder<MobEffect>> supplier) {
        BLOODGLASS_WARD = supplier;
    }

    public static void setParalyzedEffect(Supplier<Holder<MobEffect>> supplier) {
        PARALYZED_EFFECT = supplier;
    }

    public static void setInvertedEffect(Supplier<Holder<MobEffect>> supplier) {
        INVERTED_EFFECT = supplier;
    }

    public static void setStinkyEffect(Supplier<Holder<MobEffect>> supplier) {
        STINKY_EFFECT = supplier;
    }

    public static void setGlimmeringEffect(Supplier<Holder<MobEffect>> supplier) {
        GLIMMERING_EFFECT = supplier;
    }

    public static void setRemembranceEffect(Supplier<Holder<MobEffect>> supplier) {
        REMEMBRANCE_EFFECT = supplier;
    }

    public static void setRoyalVitalityPenaltyEffect(Supplier<Holder<MobEffect>> supplier) {
        ROYAL_VITALITY_PENALTY_EFFECT = supplier;
    }

    public static void setBleedingEffect(Supplier<Holder<MobEffect>> supplier) {
        BLEEDING_EFFECT = supplier;
    }

    public static void setBloodMoonEffect(Supplier<Holder<MobEffect>> supplier) {
        BLOOD_MOON_EFFECT = supplier;
    }

    public static void setSaucedEffect(Supplier<Holder<MobEffect>> supplier) {
        SAUCED_EFFECT = supplier;
    }

    public static void setEmperorVenomEffect(Supplier<Holder<MobEffect>> supplier) {
        EMPEROR_VENOM_EFFECT = supplier;
    }

    public static void setIrradiatedEffect(Supplier<Holder<MobEffect>> supplier) {
        IRRADIATED_EFFECT = supplier;
    }

    public static boolean isDuplicatorTreeBlock(BlockState state) {
        return state.is(DUPLICATOR_LOG.get()) || state.is(DUPLICATOR_SAPLING.get());
    }

    public static BlockBehaviour.Properties shellstoneProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).requiresCorrectToolForDrops();
    }
}
