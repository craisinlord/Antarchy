package com.craisinlord.antarchy.fabric.registry;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserBaseParticleOptions;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserParticleOptions;
import com.craisinlord.antarchy.content.effect.BleedingMobEffect;
import com.craisinlord.antarchy.content.effect.BloodMoonMobEffect;
import com.craisinlord.antarchy.content.effect.BloodglassWardEffect;
import com.craisinlord.antarchy.content.effect.CommandedMobEffect;
import com.craisinlord.antarchy.content.effect.DreadMobEffect;
import com.craisinlord.antarchy.content.effect.GlimmeringMobEffect;
import com.craisinlord.antarchy.content.effect.GoopedMobEffect;
import com.craisinlord.antarchy.content.effect.LumenSoakedMobEffect;
import com.craisinlord.antarchy.content.effect.GrowthMobEffect;
import com.craisinlord.antarchy.content.effect.ParalyzedMobEffect;
import com.craisinlord.antarchy.content.effect.RemembranceMobEffect;
import com.craisinlord.antarchy.content.effect.RoyalVitalityPenaltyEffect;
import com.craisinlord.antarchy.content.effect.SaucedMobEffect;
import com.craisinlord.antarchy.content.effect.EmperorVenomMobEffect;
import com.craisinlord.antarchy.content.effect.IrradiatedMobEffect;
import com.craisinlord.antarchy.content.effect.ShrinkMobEffect;
import com.craisinlord.antarchy.content.effect.StinkyMobEffect;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerVariant;
import com.craisinlord.antarchy.content.menu.DorrieInventoryMenu;
import com.craisinlord.antarchy.content.menu.GiantFryingPanMenu;
import com.craisinlord.antarchy.content.menu.RoyalJudgmentMenu;
import com.craisinlord.antarchy.content.recipe.AmericanizeRecipe;
import com.craisinlord.antarchy.content.recipe.BigBerthaVariantRecipe;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import com.craisinlord.antarchy.content.recipe.PortalGunVariantRecipe;
import com.craisinlord.antarchy.content.worldgen.OptionalBlockRule;
import com.craisinlord.antarchy.content.worldgen.ants.BrownAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.RainbowAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.RedAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.TermiteNestFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBileCystFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.TiledTemplateStructure;
import com.craisinlord.antarchy.content.worldgen.cavaryn.TiledTemplatePiece;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBileVeinFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBiomeSource;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBiowartGutDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBroodNestDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCarapaceRiftDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCavityFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCavityUnionFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCreepvineFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynEggPatchFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynGlowcapGrottoDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynMolewormWarrenDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynRibcageDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynRibcageFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynSpireDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynSpireFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWallAmberMossFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWormBoreDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWormBoreFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.ChitinSpikeConfiguration;
import com.craisinlord.antarchy.content.worldgen.cavaryn.ChitinSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.BroodWombFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynAntennaeFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynGutFixturesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.AmberSpecimenFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CrystallizedAmberLumpFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.GroundMoltingVinesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.HangingCreeprootsFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.MoltingVinesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.RollyCavesGiantCavernFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.SpitBugEggPatchFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.SpringbugEggCeilingFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.BoulderPaletteConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.BrutalflyCocoonFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.CoralSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.CranberryGroveFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.CranberryTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaBasinFill;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaBiomeDispatchRule;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaBiomeSource;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaButteFunction;
import com.craisinlord.antarchy.content.worldgen.elythia.SkyIsleBiomeFunction;
import com.craisinlord.antarchy.content.worldgen.elythia.SkyIslePlacement;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaCloudFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.SkyIsleFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.SkyIsleTerrainFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaColumnCache;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaFloraFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaGeologyFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaHydrology;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaLargeTuffBoulderFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaMountainScreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaPondFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRiverCarveFunction;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRiverCoastFade;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRiverFlatten;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRiverProject;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRiverSpan;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaRockFormationFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaShared;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaShelfLip;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaShelfTerrace;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaStoneRuinFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaStoneTorFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaSurfaceBuilder;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaSurfaceCoverFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaTuffBoulderFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaUndergroundFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.FallenOuranwoodFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.FlytrapPatchFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.FungalMushroomFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.GiantLilyPadPatchFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.GlimmeringFallFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.GlimmeringReedFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsTreeGridFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.LumenLilyPadFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.LumenPoolFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.LumenSpireFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.LumenStreamFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.MolewormCaveEntranceFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.MolewormSurfaceMoundsFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.MolewormTunnelsFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.MolewormWarrensFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.OuranwoodCocoonTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.OuranwoodTreeConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.OuranwoodTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachForestMossyBoulderFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachForestPondConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachForestPondFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachTreeConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PrimordialBorderBlendFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.RiverLogBridgeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.RiverSteppingStonesFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.StoneRuinConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.StoneTorConfiguration;
import com.craisinlord.antarchy.content.worldgen.elythia.ThrowbackNerdPoleFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.TruffaloSpireFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.TruffledLoamFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.reef.ElythiaReefFeature;
import com.craisinlord.antarchy.content.worldgen.mushroom.GlowcapHugeMushroomFeature;
import com.craisinlord.antarchy.content.worldgen.mushroom.GlowcapHugeMushroomWorldgenFeature;
import com.craisinlord.antarchy.content.worldgen.ocean.SeashellFeature;
import com.craisinlord.antarchy.content.worldgen.ocean.StarCoralPatchFeature;
import com.craisinlord.antarchy.content.worldgen.overworld.CornPatchFeature;
import com.craisinlord.antarchy.content.worldgen.royal.RoyalTreeConfiguration;
import com.craisinlord.antarchy.content.worldgen.royal.RoyalTreeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.AntiwaterSpringsConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.GrandCavernStructure;
import com.craisinlord.antarchy.content.worldgen.thoraxis.AntiwaterSpringsFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.BedBugNestFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.BedBugSurfaceClusterFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.DimensionalTearFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.LucidAntiwaterPoolFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NadirTreeConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NadirTreeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NaturalDirectionalVineFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NyxiteSpikeConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NyxiteSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.PotentNyxiteFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenHavocTrailFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisAntiwaterPoolConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisBiomeSource;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisBloodCrystalConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisBloodCrystalFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisIchorLakeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisRibColumnsConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisRibColumnsFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisSpikeConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisTerrainFunction;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisTransitionThroatFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideMountainsFunction;
import com.craisinlord.antarchy.content.worldgen.thoraxis.TyphoniteSpikeConfiguration;
import com.craisinlord.antarchy.content.worldgen.thoraxis.TyphoniteSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.TyphoniteSwirlFeature;
import com.craisinlord.antarchy.content.worldgen.truffalo.TruffaloTreeConfiguration;
import com.craisinlord.antarchy.content.worldgen.truffalo.TruffaloTreeFeature;
import com.craisinlord.antarchy.fabric.AntarchyFabricContent;
import com.craisinlord.antarchy.fabric.content.fluid.AntiwaterFluid;
import com.craisinlord.antarchy.fabric.content.fluid.SimpleFluid;
import com.craisinlord.anthology.effect.AnthologyEffects;
import com.craisinlord.antos.fabric.AntOSFabricContent;
import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.advancements.critereon.EntitySubPredicate;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import com.craisinlord.antarchy.content.fossil.FossilRarity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.material.Fluid;

public final class AntarchyFabricMisc {

    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Antarchy.MODID);

    public static final DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, Antarchy.MODID);

    public static final DeferredHolder<PoiType, PoiType> COMPUTER_POI = POI_TYPES.register("computer",
            () -> new PoiType(
                    Set.copyOf(computerPoiStates()),
                    1,
                    1));

    private static Set<BlockState> computerPoiStates() {
        Block block = AntOSFabricContent.COMPUTER;
        return Set.copyOf(block.getStateDefinition().getPossibleStates());
    }

    public static final DeferredHolder<VillagerProfession, VillagerProfession> COMPUTER_SCIENTIST = VILLAGER_PROFESSIONS.register("computer_scientist",
            () -> new VillagerProfession(
                    "computer_scientist",
                    holder -> holder.value() == COMPUTER_POI.get(),
                    holder -> holder.value() == COMPUTER_POI.get(),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_LIBRARIAN));

    public static final DeferredHolder<PoiType, PoiType> PEST_CONTROL_POI = POI_TYPES.register("pest_control",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.ANT_TRAP.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<PoiType, PoiType> ELYTHIA_PORTAL_POI = POI_TYPES.register("elythia_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.ELYTHIA_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> THORAXIS_PORTAL_POI = POI_TYPES.register("thoraxis_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.THORAXIS_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> CAVARYN_PORTAL_POI = POI_TYPES.register("cavaryn_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.CAVARYN_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> PEST_CONTROL = VILLAGER_PROFESSIONS.register("pest_control",
            () -> new VillagerProfession("pest_control", holder -> holder.value() == PEST_CONTROL_POI.get(),
                    holder -> holder.value() == PEST_CONTROL_POI.get(), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_FLETCHER));

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Antarchy.MODID);

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTION_TYPES = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Antarchy.MODID);
    public static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Antarchy.MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Antarchy.MODID);
    public static final DeferredHolder<StructureType<?>, StructureType<GrandCavernStructure>> GRAND_CAVERN = STRUCTURE_TYPES.register("grand_cavern",
            () -> () -> GrandCavernStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<TiledTemplateStructure>> TILED_TEMPLATE = STRUCTURE_TYPES.register("tiled_template",
            () -> () -> TiledTemplateStructure.CODEC);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Antarchy.MODID);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TILED_TEMPLATE_PIECE = STRUCTURE_PIECES.register("tiled_template_piece",
            () -> (StructurePieceType) TiledTemplatePiece::new);
    public static final DeferredRegister<MapCodec<? extends SurfaceRules.RuleSource>> MATERIAL_RULES = DeferredRegister.create(Registries.MATERIAL_RULE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends EntitySubPredicate>> ENTITY_SUB_PREDICATES = DeferredRegister.create(Registries.ENTITY_SUB_PREDICATE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, Antarchy.MODID);

    private static final TagKey<DamageType> BYPASSES_BLOODGLASS =
            TagKey.create(Registries.DAMAGE_TYPE, Antarchy.id("bypasses_bloodglass"));

    public static final DeferredHolder<Attribute, Attribute> DOUBLE_DAMAGE_CHANCE = ATTRIBUTES.register(
            "double_damage_chance",
            () -> new RangedAttribute("attribute.antarchy.double_damage_chance", 0.0D, 0.0D, 1.0D).setSyncable(true)
    );

    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Antarchy.MODID);

    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Antarchy.MODID);

    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Antarchy.MODID);

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Antarchy.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<DorrieInventoryMenu>> DORRIE_INVENTORY_MENU =
            MENUS.register("dorrie_inventory", () -> new MenuType<>(DorrieInventoryMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<RoyalJudgmentMenu>> ROYAL_JUDGMENT_MENU =
            MENUS.register("royal_judgment", () -> new MenuType<>(RoyalJudgmentMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<GiantFryingPanMenu>> GIANT_FRYING_PAN_MENU =
            MENUS.register("giant_frying_pan", () -> new MenuType<>(GiantFryingPanMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Antarchy.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Antarchy.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Antarchy.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlimmerVariant>> GLIMMER_VARIANT =
            DATA_COMPONENT_TYPES.register("glimmer_variant",
                    () -> DataComponentType.<GlimmerVariant>builder()
                            .persistent(GlimmerVariant.CODEC)
                            .networkSynchronized(GlimmerVariant.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FossilRarity>> FOSSIL_RARITY =
            DATA_COMPONENT_TYPES.register("fossil_rarity",
                    () -> DataComponentType.<FossilRarity>builder()
                            .persistent(FossilRarity.CODEC)
                            .networkSynchronized(FossilRarity.STREAM_CODEC)
                            .build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> AMERICAN =
            DATA_COMPONENT_TYPES.register("american",
                    () -> DataComponentType.<Unit>builder()
                            .persistent(Unit.CODEC)
                            .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                            .build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> CRITTER_CAGE_ENTITY_TYPE_COMPONENT =
            DATA_COMPONENT_TYPES.register("critter_cage_entity_type",
                    () -> DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ResourceLocation.STREAM_CODEC)
                            .build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CRITTER_CAGE_PRIMARY_COLOR_COMPONENT =
            DATA_COMPONENT_TYPES.register("critter_cage_primary_color",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.INT)
                            .build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CRITTER_CAGE_SECONDARY_COLOR_COMPONENT =
            DATA_COMPONENT_TYPES.register("critter_cage_secondary_color",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.INT)
                            .build());

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AmericanizeRecipe>> AMERICANIZE_SERIALIZER =
            RECIPE_SERIALIZERS.register("americanize", () -> AmericanizeRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PortalGunVariantRecipe>> PORTAL_GUN_VARIANT_SERIALIZER =
            RECIPE_SERIALIZERS.register("portal_gun_variant", () -> PortalGunVariantRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BigBerthaVariantRecipe>> BIG_BERTHA_VARIANT_SERIALIZER =
            RECIPE_SERIALIZERS.register("big_bertha_variant", () -> BigBerthaVariantRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BileDigestionRecipe>> BILE_DIGESTION_SERIALIZER =
            RECIPE_SERIALIZERS.register("bile_digestion", () -> BileDigestionRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeType<?>, RecipeType<BileDigestionRecipe>> BILE_DIGESTION_RECIPE_TYPE =
            RECIPE_TYPES.register("bile_digestion", () -> BileDigestionRecipe.TYPE);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ULTIMATE_ARMOR_MATERIAL = ARMOR_MATERIALS.register("ultimate",
            () -> new ArmorMaterial(
                    createUltimateArmorDefense(),
                    10,
                    SoundEvents.ARMOR_EQUIP_DIAMOND,
                    AntarchyFabricItems::ultimateRepairIngredient,
                    List.of(new ArmorMaterial.Layer(Antarchy.id("ultimate_armor"))),
                    2.0F,
                    (float) AntarchySettings.ultimateArmorKnockbackResistance()
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> NIGHTMARE_ARMOR_MATERIAL = ARMOR_MATERIALS.register("nightmare",
            () -> new ArmorMaterial(
                    createNightmareArmorDefense(),
                    10,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(AntarchyFabricItems.NIGHTMARE_SCALE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("nightmare_armor"))),
                    3.0F,
                    (float) AntarchySettings.nightmareArmorKnockbackResistance()
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> PRIMORDIAL_ARMOR_MATERIAL = ARMOR_MATERIALS.register("primordial",
            () -> new ArmorMaterial(
                    createPrimordialArmorDefense(),
                    15,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(AntarchyFabricItems.PRIMORDIAL_SCUTE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("primordial"))),
                    3.5F,
                    0.1F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BLOOD_CRYSTAL_ARMOR_MATERIAL = ARMOR_MATERIALS.register("blood_crystal",
            () -> new ArmorMaterial(
                    createBloodCrystalArmorDefense(),
                    30,
                    Holder.direct(AntarchyFabricSounds.BLOOD_CRYSTAL_ARMOR_EQUIP.get()),
                    AntarchyFabricItems::bloodCrystalRepairIngredient,
                    List.of(new ArmorMaterial.Layer(Antarchy.id("blood_crystal"))),
                    0.0F,
                    0.0F
            ));
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TIGERS_EYE_ARMOR_MATERIAL = ARMOR_MATERIALS.register("tigers_eye",
            () -> new ArmorMaterial(
                    createDiamondArmorDefense(),
                    18,
                    SoundEvents.ARMOR_EQUIP_GOLD,
                    () -> Ingredient.of(AntarchyFabricItems.TIGERS_EYE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("tigers_eye"))),
                    2.0F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MOGGLES_ARMOR_MATERIAL = ARMOR_MATERIALS.register("moggles",
            () -> new ArmorMaterial(
                    createMogglesArmorDefense(),
                    12,
                    SoundEvents.ARMOR_EQUIP_GOLD,
                    () -> Ingredient.of(Items.GOLD_INGOT),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("moggles"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FALLEN_KING_CROWN_ARMOR_MATERIAL = ARMOR_MATERIALS.register("fallen_king_crown",
            () -> new ArmorMaterial(
                    createFallenKingCrownDefense(),
                    25,
                    SoundEvents.ARMOR_EQUIP_GOLD,
                    () -> Ingredient.of(Items.GOLD_INGOT),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("fallen_king_crown"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ROYAL_GUARDIAN_ARMOR_MATERIAL = ARMOR_MATERIALS.register("royal_guardian",
            () -> new ArmorMaterial(
                    new EnumMap<>(ArmorItem.Type.class),
                    AntarchySettings.royalArmorEnchantability(),
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(AntarchyFabricItems.KING_SCALE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("royal_guardian"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ROYAL_ASSAILANT_ARMOR_MATERIAL = ARMOR_MATERIALS.register("royal_assailant",
            () -> new ArmorMaterial(
                    new EnumMap<>(ArmorItem.Type.class),
                    AntarchySettings.royalArmorEnchantability(),
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(AntarchyFabricItems.QUEEN_SCALE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("royal_assailant"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ANTZILLA_ARMOR_MATERIAL = ARMOR_MATERIALS.register("antzilla",
            () -> new ArmorMaterial(
                    new EnumMap<>(ArmorItem.Type.class),
                    AntarchySettings.royalArmorEnchantability(),
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(AntarchyFabricItems.ANTZILLA_SCALE.get()),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("antzilla"))),
                    0.0F,
                    0.0F
            ));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REMEMBRANCE_FLAME = PARTICLE_TYPES.register("remembrance_flame",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REMEMBRANCE_MOTE = PARTICLE_TYPES.register("remembrance_mote",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DREAM_FIRE_FLAME = PARTICLE_TYPES.register("dream_fire_flame",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BUG_SPRAY_PARTICLE = PARTICLE_TYPES.register("bug_spray",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NIGHTMARE_FIRE_FLAME = PARTICLE_TYPES.register("nightmare_fire_flame",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STINKY_GAS = PARTICLE_TYPES.register("stinky_gas",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPIRACLE_FOG = PARTICLE_TYPES.register("spiracle_fog",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STINKY_FLY = PARTICLE_TYPES.register("stinky_fly",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PEACH_LEAVES_PARTICLE = PARTICLE_TYPES.register("peach_leaves_particle",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LOTUS_POLLEN = PARTICLE_TYPES.register("lotus_pollen",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPORAL_GLINT_SLOW = PARTICLE_TYPES.register("temporal_glint_slow",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPORAL_GLINT_FAST = PARTICLE_TYPES.register("temporal_glint_fast",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HYPNOTIC_GAS = PARTICLE_TYPES.register("hypnotic_gas",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HYPNOTIC_GAS_CLOUD = PARTICLE_TYPES.register("hypnotic_gas_cloud",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HYPNOTIC_GAS_DOWN = PARTICLE_TYPES.register("hypnotic_gas_down",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HYPNOTIC_GAS_CLOUD_DOWN = PARTICLE_TYPES.register("hypnotic_gas_cloud_down",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREFLY = PARTICLE_TYPES.register("firefly",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GROUND_MIST = PARTICLE_TYPES.register("ground_mist",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_LINE = PARTICLE_TYPES.register("wind_line",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ORANGE_ASH = PARTICLE_TYPES.register("orange_ash",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUCID_BOLT_IMPACT_SMALL = PARTICLE_TYPES.register("lucid_bolt_impact_small",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUCID_BOLT_IMPACT_LARGE = PARTICLE_TYPES.register("lucid_bolt_impact_large",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> UNDERTRIAL_SPAWNER_DETECTION = PARTICLE_TYPES.register("undertrial_spawner_detection",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> UNDERTRIAL_OMEN = PARTICLE_TYPES.register("undertrial_omen",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> UNDERVAULT_CONNECTION = PARTICLE_TYPES.register("undervault_connection",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUMEN_DRIP = PARTICLE_TYPES.register("lumen_drip",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_ACID_PUFF = PARTICLE_TYPES.register("antzilla_acid_puff",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_HOT_PUFF = PARTICLE_TYPES.register("antzilla_hot_puff",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_SMOKE_PUFF = PARTICLE_TYPES.register("antzilla_smoke_puff",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_BASE = PARTICLE_TYPES.register("inverted_geyser_base",
            () -> particleType(InvertedGeyserBaseParticleOptions::codec, InvertedGeyserBaseParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserParticleOptions>> INVERTED_GEYSER_PLUME = PARTICLE_TYPES.register("inverted_geyser_plume",
            () -> particleType(InvertedGeyserParticleOptions::codec, InvertedGeyserParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_POOF = PARTICLE_TYPES.register("inverted_geyser_poof",
            () -> particleType(InvertedGeyserBaseParticleOptions::codec, InvertedGeyserBaseParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserParticleOptions>> INVERTED_GEYSER_ERUPTION = PARTICLE_TYPES.register("inverted_geyser_eruption",
            () -> particleType(InvertedGeyserParticleOptions::codec, InvertedGeyserParticleOptions::streamCodec));

    public static final DeferredHolder<MobEffect, DreadMobEffect> DREAD = MOB_EFFECTS.register("dread", DreadMobEffect::new);
    public static final DeferredHolder<MobEffect, BleedingMobEffect> BLEEDING = MOB_EFFECTS.register("bleeding", BleedingMobEffect::new);
    public static final DeferredHolder<MobEffect, BloodMoonMobEffect> BLOOD_MOON = MOB_EFFECTS.register("blood_moon", BloodMoonMobEffect::new);
    public static final DeferredHolder<MobEffect, SaucedMobEffect> SAUCED = MOB_EFFECTS.register("sauced", SaucedMobEffect::new);
    public static final DeferredHolder<MobEffect, EmperorVenomMobEffect> EMPEROR_VENOM = MOB_EFFECTS.register("emperor_venom", EmperorVenomMobEffect::new);
    public static final DeferredHolder<MobEffect, IrradiatedMobEffect> IRRADIATED = MOB_EFFECTS.register("irradiated", IrradiatedMobEffect::new);

    public static final DeferredHolder<MobEffect, ParalyzedMobEffect> PARALYZED = MOB_EFFECTS.register("paralyzed", ParalyzedMobEffect::new);

    public static final DeferredHolder<MobEffect, CommandedMobEffect> COMMANDED = MOB_EFFECTS.register("commanded", CommandedMobEffect::new);

    public static final DeferredHolder<MobEffect, StinkyMobEffect> STINKY = MOB_EFFECTS.register("stinky", StinkyMobEffect::new);

    public static final DeferredHolder<MobEffect, GoopedMobEffect> GOOPED = MOB_EFFECTS.register("gooped", GoopedMobEffect::new);

    public static final DeferredHolder<MobEffect, BloodglassWardEffect> BLOODGLASS_WARD = MOB_EFFECTS.register("bloodglass_ward", BloodglassWardEffect::new);

    public static final DeferredHolder<MobEffect, GlimmeringMobEffect> GLIMMERING = MOB_EFFECTS.register("glimmering", GlimmeringMobEffect::new);
    public static final DeferredHolder<MobEffect, LumenSoakedMobEffect> LUMEN_SOAKED = MOB_EFFECTS.register("lumen_soaked", LumenSoakedMobEffect::new);
    public static final DeferredHolder<MobEffect, RemembranceMobEffect> REMEMBRANCE = MOB_EFFECTS.register("remembrance", RemembranceMobEffect::new);
    public static final DeferredHolder<MobEffect, RoyalVitalityPenaltyEffect> ROYAL_VITALITY_PENALTY = MOB_EFFECTS.register("royal_vitality_penalty", RoyalVitalityPenaltyEffect::new);

    public static final DeferredHolder<Attribute, Attribute> BLOODGLASS_MAX_HEARTS = ATTRIBUTES.register(
            "bloodglass_max_hearts",
            () -> new RangedAttribute("attribute.antarchy.bloodglass_max_hearts", 0.0D, 0.0D, 8.0D).setSyncable(true)
    );

    public static final DeferredHolder<Potion, Potion> INVERSION = POTIONS.register("inversion",
            () -> new Potion(new MobEffectInstance(AnthologyEffects.inverted(), 600)));

    public static final DeferredHolder<Potion, Potion> LONG_INVERSION = POTIONS.register("long_inversion",
            () -> new Potion("inversion", new MobEffectInstance(AnthologyEffects.inverted(), 2400)));
    public static final DeferredHolder<Potion, Potion> REMEMBRANCE_POTION = POTIONS.register("remembrance",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(REMEMBRANCE), 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_REMEMBRANCE = POTIONS.register("long_remembrance",
            () -> new Potion("remembrance", new MobEffectInstance(mobEffectHolder(REMEMBRANCE), 9600)));
    public static final DeferredHolder<Potion, Potion> COMMAND = POTIONS.register("command",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(COMMANDED), 600)));
    public static final DeferredHolder<Potion, Potion> LONG_COMMAND = POTIONS.register("long_command",
            () -> new Potion("command", new MobEffectInstance(mobEffectHolder(COMMANDED), 1200)));
    public static final DeferredHolder<Potion, Potion> TIME_DILATION = POTIONS.register("time_dilation",
            () -> new Potion(new MobEffectInstance(AnthologyEffects.dilated(), 1200)));
    public static final DeferredHolder<Potion, Potion> LONG_TIME_DILATION = POTIONS.register("long_time_dilation",
            () -> new Potion("time_dilation", new MobEffectInstance(AnthologyEffects.dilated(), 1200, 1)));
    public static final DeferredHolder<Potion, Potion> TIME_CONTRACTION = POTIONS.register("time_contraction",
            () -> new Potion(new MobEffectInstance(AnthologyEffects.contracted(), 1200)));
    public static final DeferredHolder<Potion, Potion> LONG_TIME_CONTRACTION = POTIONS.register("long_time_contraction",
            () -> new Potion("time_contraction", new MobEffectInstance(AnthologyEffects.contracted(), 1200, 1)));

    public static final DeferredHolder<Potion, Potion> STINKY_POTION = POTIONS.register("stinky",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(STINKY), 1200)));

    public static final DeferredHolder<Potion, Potion> LONG_STINKY = POTIONS.register("long_stinky",
            () -> new Potion("stinky", new MobEffectInstance(mobEffectHolder(STINKY), 2400)));

    public static final DeferredHolder<MobEffect, ShrinkMobEffect> SHRINKING_EFFECT = MOB_EFFECTS.register("shrinking", ShrinkMobEffect::new);

    public static final DeferredHolder<MobEffect, GrowthMobEffect> GROWTH_EFFECT = MOB_EFFECTS.register("growth", GrowthMobEffect::new);

    public static final DeferredHolder<Potion, Potion> PARALYSIS = POTIONS.register("paralysis",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(PARALYZED), 200)));

    public static final DeferredHolder<Potion, Potion> LONG_PARALYSIS = POTIONS.register("long_paralysis",
            () -> new Potion("paralysis", new MobEffectInstance(mobEffectHolder(PARALYZED), 400)));

    public static final DeferredHolder<Potion, Potion> HASTE = POTIONS.register("haste",
            () -> new Potion(new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 0)));

    public static final DeferredHolder<Potion, Potion> STRONG_HASTE = POTIONS.register("strong_haste",
            () -> new Potion("haste", new MobEffectInstance(MobEffects.DIG_SPEED, 600, 1)));

    public static final DeferredHolder<Potion, Potion> SHRINKING = POTIONS.register("shrinking",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 1200, 0)));

    public static final DeferredHolder<Potion, Potion> STRONG_SHRINKING = POTIONS.register("strong_shrinking",
            () -> new Potion("shrinking", new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 900, 1)));

    public static final DeferredHolder<Potion, Potion> EXTREME_SHRINKING = POTIONS.register("extreme_shrinking",
            () -> new Potion("shrinking", new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 600, 2)));

    public static final DeferredHolder<Potion, Potion> GROWING = POTIONS.register("growing",
            () -> new Potion(new MobEffectInstance(mobEffectHolder(GROWTH_EFFECT), 1200, 0)));

    public static final DeferredHolder<Potion, Potion> STRONG_GROWING = POTIONS.register("strong_growing",
            () -> new Potion("growing", new MobEffectInstance(mobEffectHolder(GROWTH_EFFECT), 900, 1)));

    public static final DeferredHolder<Potion, Potion> EXTREME_GROWING = POTIONS.register("extreme_growing",
            () -> new Potion("growing", new MobEffectInstance(mobEffectHolder(GROWTH_EFFECT), 600, 2)));

    public static final DeferredHolder<Fluid, Fluid> BILE = FLUIDS.register("bile",
            () -> new SimpleFluid.Source(
                    () -> AntarchyFabricContent.lookupFlowingFluid("bile"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_bile"),
                    () -> AntarchyFabricContent.lookupItem("bile_bucket"),
                    "bile",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Fluid, Fluid> FLOWING_BILE = FLUIDS.register("flowing_bile",
            () -> new SimpleFluid.Flowing(
                    () -> AntarchyFabricContent.lookupFlowingFluid("bile"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_bile"),
                    () -> AntarchyFabricContent.lookupItem("bile_bucket"),
                    "bile",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Fluid, Fluid> ICHOR = FLUIDS.register("ichor",
            () -> new SimpleFluid.Source(
                    () -> AntarchyFabricContent.lookupFlowingFluid("ichor"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_ichor"),
                    () -> AntarchyFabricContent.lookupItem("ichor_bucket"),
                    "ichor",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Fluid, Fluid> FLOWING_ICHOR = FLUIDS.register("flowing_ichor",
            () -> new SimpleFluid.Flowing(
                    () -> AntarchyFabricContent.lookupFlowingFluid("ichor"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_ichor"),
                    () -> AntarchyFabricContent.lookupItem("ichor_bucket"),
                    "ichor",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Fluid, Fluid> ANTIWATER = FLUIDS.register("antiwater",
            AntiwaterFluid.Source::new);

    public static final DeferredHolder<Fluid, Fluid> FLOWING_ANTIWATER = FLUIDS.register("flowing_antiwater",
            AntiwaterFluid.Flowing::new);

    public static final DeferredHolder<Fluid, Fluid> LUMEN = FLUIDS.register("lumen",
            () -> new SimpleFluid.Source(
                    () -> AntarchyFabricContent.lookupFlowingFluid("lumen"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_lumen"),
                    () -> AntarchyFabricContent.lookupItem("lumen_bucket"),
                    "lumen",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Fluid, Fluid> FLOWING_LUMEN = FLUIDS.register("flowing_lumen",
            () -> new SimpleFluid.Flowing(
                    () -> AntarchyFabricContent.lookupFlowingFluid("lumen"),
                    () -> AntarchyFabricContent.lookupFlowingFluid("flowing_lumen"),
                    () -> AntarchyFabricContent.lookupItem("lumen_bucket"),
                    "lumen",
                    4,
                    1,
                    5
            ));

    public static final DeferredHolder<Feature<?>, RedAntNestFeature> RED_ANT_NEST_FEATURE = FEATURES.register("red_ant_nest",
            () -> new RedAntNestFeature(SimpleBlockConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, BrownAntNestFeature> BROWN_ANT_NEST_FEATURE = FEATURES.register("brown_ant_nest",
            () -> new BrownAntNestFeature(SimpleBlockConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, RainbowAntNestFeature> RAINBOW_ANT_NEST_FEATURE = FEATURES.register("rainbow_ant_nest",
            () -> new RainbowAntNestFeature(SimpleBlockConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, TermiteNestFeature> TERMITE_NEST_FEATURE = FEATURES.register("termite_nest",
            () -> new TermiteNestFeature(SimpleBlockConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, OuranwoodTreeFeature> OURANWOOD_LARGE_TREE = FEATURES.register("ouranwood_large_tree",
            () -> new OuranwoodTreeFeature(OuranwoodTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, OuranwoodTreeFeature> OURANWOOD_YOUNG_TREE = FEATURES.register("ouranwood_young_tree",
            () -> new OuranwoodTreeFeature(OuranwoodTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, OuranwoodTreeFeature> OURANWOOD_MEDIUM_TREE = FEATURES.register("ouranwood_medium_tree",
            () -> new OuranwoodTreeFeature(OuranwoodTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, OuranwoodCocoonTreeFeature> OURANWOOD_COCOON_TREE = FEATURES.register("ouranwood_cocoon_tree",
            () -> new OuranwoodCocoonTreeFeature(OuranwoodTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CranberryTreeFeature> CRANBERRY_TREE_FEATURE = FEATURES.register("cranberry_tree",
            () -> new CranberryTreeFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CranberryGroveFeature> CRANBERRY_GROVE_FEATURE = FEATURES.register("cranberry_grove",
            () -> new CranberryGroveFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, PeachTreeFeature> PEACH_TREE_FEATURE = FEATURES.register("peach_tree",
            () -> new PeachTreeFeature(PeachTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, PeachTreeFeature> PEACH_LARGE_TREE_FEATURE = FEATURES.register("peach_large_tree",
            () -> new PeachTreeFeature(PeachTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, NadirTreeFeature> NADIR_TREE_FEATURE = FEATURES.register("nadir_tree",
            () -> new NadirTreeFeature(NadirTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, TruffaloTreeFeature> TRUFFALO_TREE_FEATURE = FEATURES.register("truffalo_tree",
            () -> new TruffaloTreeFeature(TruffaloTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, RoyalTreeFeature> ROYAL_TREE_FEATURE = FEATURES.register("royal_tree",
            () -> new RoyalTreeFeature(RoyalTreeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, KingsTreeGridFeature> KINGS_TREE_GRID = FEATURES.register("kings_tree_grid",
            () -> new KingsTreeGridFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> ELYTHIA_FOREST_FLORA = FEATURES.register("elythia_forest_flora",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.FOREST));

    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> ELYTHIA_MEADOW_FLORA = FEATURES.register("elythia_meadow_flora",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.MEADOW));
    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> PRIMORDIAL_PLAINS_FLORA = FEATURES.register("primordial_plains_flora",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.PRIMORDIAL_PLAINS));

    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> PEACH_FOREST_FLORA = FEATURES.register("peach_forest_flora",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.PEACH_FOREST));

    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> FLOWER_FOREST_MILKWEED = FEATURES.register("flower_forest_milkweed",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.FLOWER_FOREST_MILKWEED));

    public static final DeferredHolder<Feature<?>, CornPatchFeature> CORN_PATCH = FEATURES.register("corn_patch",
            () -> new CornPatchFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, StarCoralPatchFeature> STAR_CORAL_PATCH = FEATURES.register("star_coral_patch",
            () -> new StarCoralPatchFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, SeashellFeature> SEASHELL_PATCH = FEATURES.register("seashell_patch",
            () -> new SeashellFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaFloraFeature> ELYTHIA_BUTTERFLY_FIELDS_FLORA = FEATURES.register("butterfly_fields_flora",
            () -> new ElythiaFloraFeature(NoneFeatureConfiguration.CODEC, ElythiaFloraFeature.Variant.BUTTERFLY_FIELDS));

    public static final DeferredHolder<Feature<?>, ElythiaSurfaceCoverFeature> ELYTHIA_SURFACE_COVER = FEATURES.register("elythia_surface_cover",
            () -> new ElythiaSurfaceCoverFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, TruffledLoamFeature> TRUFFLED_LOAM = FEATURES.register("truffled_loam",
            () -> new TruffledLoamFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, PrimordialBorderBlendFeature> PRIMORDIAL_BORDER_BLEND = FEATURES.register("primordial_border_blend",
            () -> new PrimordialBorderBlendFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ThrowbackNerdPoleFeature> THROWBACK_NERD_POLE = FEATURES.register("throwback_nerd_pole",
            () -> new ThrowbackNerdPoleFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaMountainScreeFeature> ELYTHIA_MOUNTAIN_SCREE = FEATURES.register("elythia_mountain_scree",
            () -> new ElythiaMountainScreeFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaGeologyFeature> ELYTHIA_GEOLOGY = FEATURES.register("elythia_geology",
            () -> new ElythiaGeologyFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ElythiaUndergroundFeature> ELYTHIA_UNDERGROUND = FEATURES.register("elythia_underground",
            () -> new ElythiaUndergroundFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, BrutalflyCocoonFeature> BRUTALFLY_COCOON = FEATURES.register("brutalfly_cocoon",
            () -> new BrutalflyCocoonFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, MolewormTunnelsFeature> ELYTHIA_MOLEWORM_TUNNELS = FEATURES.register("elythia_moleworm_tunnels",
            () -> new MolewormTunnelsFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, MolewormCaveEntranceFeature> ELYTHIA_MOLEWORM_CAVE_ENTRANCES = FEATURES.register("elythia_moleworm_cave_entrances",
            () -> new MolewormCaveEntranceFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, MolewormWarrensFeature> ELYTHIA_MOLEWORM_WARRENS = FEATURES.register("elythia_moleworm_warrens",
            () -> new MolewormWarrensFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, MolewormSurfaceMoundsFeature> ELYTHIA_MOLEWORM_SURFACE_MOUNDS = FEATURES.register("elythia_moleworm_surface_mounds",
            () -> new MolewormSurfaceMoundsFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, FlytrapPatchFeature> FLYTRAP_PATCH = FEATURES.register("flytrap_patch",
            () -> new FlytrapPatchFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<ElythiaBiomeSource>> ELYTHIA_BIOME_SOURCE = BIOME_SOURCES.register("elythia_biome_source",
            () -> ElythiaBiomeSource.CODEC);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverCarveFunction>> ELYTHIA_RIVER_CARVE = DENSITY_FUNCTION_TYPES.register("elythia_river_carve",
            () -> ElythiaRiverCarveFunction.CODEC);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaHydrology>> ELYTHIA_HYDROLOGY = DENSITY_FUNCTION_TYPES.register("elythia_hydrology",
            () -> ElythiaHydrology.CODEC);
    public static final DeferredHolder<MapCodec<? extends SurfaceRules.RuleSource>, MapCodec<ElythiaBiomeDispatchRule.Source>> ELYTHIA_BIOME_DISPATCH = MATERIAL_RULES.register("elythia_biome_dispatch",
            () -> ElythiaBiomeDispatchRule.Source.CODEC);
    public static final DeferredHolder<MapCodec<? extends SurfaceRules.RuleSource>, MapCodec<OptionalBlockRule.Source>> OPTIONAL_BLOCK = MATERIAL_RULES.register("optional_block",
            () -> OptionalBlockRule.Source.CODEC);
    public static final DeferredHolder<MapCodec<? extends SurfaceRules.RuleSource>, MapCodec<ElythiaSurfaceBuilder.Root>> ELYTHIA_SURFACE_ROOT = MATERIAL_RULES.register("elythia_surface_root",
            () -> ElythiaSurfaceBuilder.Root.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaShared>> ELYTHIA_SHARED = DENSITY_FUNCTION_TYPES.register("elythia_shared",
            () -> ElythiaShared.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverProject>> ELYTHIA_RIVER_PROJECT = DENSITY_FUNCTION_TYPES.register("elythia_river_project",
            () -> ElythiaRiverProject.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverSpan>> ELYTHIA_RIVER_SPAN = DENSITY_FUNCTION_TYPES.register("elythia_river_span",
            () -> ElythiaRiverSpan.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverCoastFade>> ELYTHIA_RIVER_COAST_FADE = DENSITY_FUNCTION_TYPES.register("elythia_river_coast_fade",
            () -> ElythiaRiverCoastFade.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaBasinFill>> ELYTHIA_BASIN_FILL = DENSITY_FUNCTION_TYPES.register("elythia_basin_fill",
            () -> ElythiaBasinFill.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaColumnCache>> ELYTHIA_COLUMN_CACHE = DENSITY_FUNCTION_TYPES.register("elythia_column_cache",
            () -> ElythiaColumnCache.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverFlatten>> ELYTHIA_RIVER_FLATTEN = DENSITY_FUNCTION_TYPES.register("elythia_river_flatten",
            () -> ElythiaRiverFlatten.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaShelfTerrace>> ELYTHIA_SHELF_TERRACE = DENSITY_FUNCTION_TYPES.register("elythia_shelf_terrace",
            () -> ElythiaShelfTerrace.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaShelfLip>> ELYTHIA_SHELF_LIP = DENSITY_FUNCTION_TYPES.register("elythia_shelf_lip",
            () -> ElythiaShelfLip.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaButteFunction>> ELYTHIA_BUTTE = DENSITY_FUNCTION_TYPES.register("elythia_butte",
            () -> ElythiaButteFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<SkyIsleBiomeFunction>> ELYTHIA_SKY_ISLE = DENSITY_FUNCTION_TYPES.register("elythia_sky_isle",
            () -> SkyIsleBiomeFunction.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<SkyIslePlacement>> SKY_ISLE_CROWN = STRUCTURE_PLACEMENTS.register("sky_isle_crown",
            () -> () -> SkyIslePlacement.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ThoraxisTerrainFunction>> THORAXIS_TERRAIN = DENSITY_FUNCTION_TYPES.register("thoraxis_terrain",
            () -> ThoraxisTerrainFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<CavarynWormBoreFunction>> CAVARYN_WORM_BORE = DENSITY_FUNCTION_TYPES.register("cavaryn_worm_bore",
            () -> CavarynWormBoreFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<CavarynCavityFunction>> CAVARYN_CAVITY = DENSITY_FUNCTION_TYPES.register("cavaryn_cavity",
            () -> CavarynCavityFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<CavarynSpireFunction>> CAVARYN_SPIRES = DENSITY_FUNCTION_TYPES.register("cavaryn_spires",
            () -> CavarynSpireFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<CavarynRibcageFunction>> CAVARYN_RIBCAGE = DENSITY_FUNCTION_TYPES.register("cavaryn_ribcage",
            () -> CavarynRibcageFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<CavarynCavityUnionFunction>> CAVARYN_CAVITY_UNION = DENSITY_FUNCTION_TYPES.register("cavaryn_cavity_union",
            () -> CavarynCavityUnionFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ThoraxisUndersideMountainsFunction>> THORAXIS_UNDERSIDE_MOUNTAINS = DENSITY_FUNCTION_TYPES.register("thoraxis_underside_mountains",
            () -> ThoraxisUndersideMountainsFunction.CODEC);

    public static final DeferredHolder<Feature<?>, ElythiaPondFeature> ELYTHIA_POND = FEATURES.register("elythia_pond",
            () -> new ElythiaPondFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, LumenPoolFeature> LUMEN_POOL = FEATURES.register("lumen_pools",
            () -> new LumenPoolFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, GlimmeringFallFeature> GLIMMERING_FALL = FEATURES.register("glimmering_fall",
            () -> new GlimmeringFallFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, LumenLilyPadFeature> LUMEN_LILY_PADS = FEATURES.register("lumen_lily_pads",
            () -> new LumenLilyPadFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, GlimmeringReedFeature> GLIMMERING_REEDS = FEATURES.register("glimmering_reeds",
            () -> new GlimmeringReedFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, NaturalDirectionalVineFeature> SPIRALING_VINES = FEATURES.register("spiraling_vines",
            () -> new NaturalDirectionalVineFeature(NoneFeatureConfiguration.CODEC, "spiraling_vines", Direction.UP, 4, 12));
    public static final DeferredHolder<Feature<?>, NaturalDirectionalVineFeature> GOREVINE = FEATURES.register("gorevine",
            () -> new NaturalDirectionalVineFeature(NoneFeatureConfiguration.CODEC, "gorevine", Direction.DOWN, 8, 16));

    public static final DeferredHolder<Feature<?>, GiantLilyPadPatchFeature> GIANT_LILY_PAD_PATCH = FEATURES.register("giant_lily_pad_patch",
            () -> new GiantLilyPadPatchFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, GiantLilyPadPatchFeature> GIANT_LILY_PAD_PATCH_PEACH_FOREST = FEATURES.register("giant_lily_pad_patch_peach_forest",
            () -> new GiantLilyPadPatchFeature(NoneFeatureConfiguration.CODEC, 0.5F));

    public static final DeferredHolder<Feature<?>, LumenStreamFeature> LUMEN_STREAM = FEATURES.register("lumen_streams",
            () -> new LumenStreamFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, LumenSpireFeature> LUMEN_SPIRE = FEATURES.register("lumen_spires",
            () -> new LumenSpireFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaStoneTorFeature> ELYTHIA_STONE_TOR = FEATURES.register("elythia_stone_tor",
            () -> new ElythiaStoneTorFeature(StoneTorConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ElythiaRockFormationFeature> ELYTHIA_ROCK_FORMATION = FEATURES.register("elythia_rock_formation",
            () -> new ElythiaRockFormationFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ElythiaStoneRuinFeature> ELYTHIA_STONE_RUIN = FEATURES.register("elythia_stone_ruin",
            () -> new ElythiaStoneRuinFeature(StoneRuinConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ElythiaTuffBoulderFeature> ELYTHIA_TUFF_BOULDER = FEATURES.register("elythia_tuff_boulder",
            () -> new ElythiaTuffBoulderFeature(BoulderPaletteConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaLargeTuffBoulderFeature> ELYTHIA_LARGE_TUFF_BOULDER = FEATURES.register("elythia_large_tuff_boulder",
            () -> new ElythiaLargeTuffBoulderFeature(BoulderPaletteConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, PeachForestMossyBoulderFeature> PEACH_FOREST_MOSSY_BOULDER = FEATURES.register("peach_forest_mossy_boulder",
            () -> new PeachForestMossyBoulderFeature(BoulderPaletteConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, PeachForestPondFeature> PEACH_FOREST_POND = FEATURES.register("peach_forest_pond",
            () -> new PeachForestPondFeature(PeachForestPondConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ThoraxisTransitionThroatFeature> THORAXIS_TRANSITION_THROAT = FEATURES.register("thoraxis_transition_throat",
            ThoraxisTransitionThroatFeature::new);
    public static final DeferredHolder<Feature<?>, QueenHavocTrailFeature> QUEEN_HAVOC_TRAIL = FEATURES.register("queen_havoc_trail",
            QueenHavocTrailFeature::new);

    public static final DeferredHolder<Feature<?>, ThoraxisRibColumnsFeature> THORAXIS_RIB_COLUMNS = FEATURES.register("thoraxis_rib_columns",
            () -> new ThoraxisRibColumnsFeature(ThoraxisRibColumnsConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ThoraxisSpikeFeature> THORAXIS_SPIKE = FEATURES.register("thoraxis_spike",
            () -> new ThoraxisSpikeFeature(ThoraxisSpikeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, NyxiteSpikeFeature> NYXITE_SPIKES = FEATURES.register("nyxite_spikes",
            () -> new NyxiteSpikeFeature(NyxiteSpikeConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, TyphoniteSpikeFeature> TYPHONITE_SPIKES = FEATURES.register("typhonite_spikes",
            () -> new TyphoniteSpikeFeature(TyphoniteSpikeConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, TyphoniteSwirlFeature> TYPHONITE_SWIRLS = FEATURES.register("typhonite_swirls",
            () -> new TyphoniteSwirlFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ChitinSpikeFeature> CAVARYN_CHITIN_SPIKES = FEATURES.register("cavaryn_chitin_spikes",
            () -> new ChitinSpikeFeature(ChitinSpikeConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CavarynBileVeinFeature> CAVARYN_BILE_VEINS = FEATURES.register("cavaryn_bile_veins",
            () -> new CavarynBileVeinFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CrystallizedAmberLumpFeature> CRYSTALLIZED_AMBER_LUMP = FEATURES.register("crystallized_amber_lump",
            () -> new CrystallizedAmberLumpFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, AmberSpecimenFeature> AMBER_SPECIMEN = FEATURES.register("amber_specimen",
            () -> new AmberSpecimenFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, BroodWombFeature> BROOD_WOMB_FEATURE = FEATURES.register("brood_womb",
            () -> new BroodWombFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynAntennaeFeature> CAVARYN_ANTENNAE = FEATURES.register("cavaryn_antennae",
            () -> new CavarynAntennaeFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynGutFixturesFeature> CAVARYN_GUT_FIXTURES = FEATURES.register("cavaryn_gut_fixtures",
            () -> new CavarynGutFixturesFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CavarynBileCystFeature> CAVARYN_BILE_CYSTS = FEATURES.register("cavaryn_bile_cysts",
            () -> new CavarynBileCystFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CavarynCreepvineFeature> CAVARYN_CREEPVINE = FEATURES.register("cavaryn_creepvine",
            () -> new CavarynCreepvineFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, HangingCreeprootsFeature> HANGING_CREEPROOTS = FEATURES.register("hanging_creeproots",
            () -> new HangingCreeprootsFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, MoltingVinesFeature> MOLTING_VINES = FEATURES.register("molting_vines",
            () -> new MoltingVinesFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, GroundMoltingVinesFeature> GROUND_MOLTING_VINES = FEATURES.register("ground_molting_vines",
            () -> new GroundMoltingVinesFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, SpringbugEggCeilingFeature> SPRINGBUG_EGG_CEILING = FEATURES.register("springbug_egg_ceiling",
            () -> new SpringbugEggCeilingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, SpitBugEggPatchFeature> SPIT_BUG_EGG_PATCH = FEATURES.register("spit_bug_egg_patch",
            () -> new SpitBugEggPatchFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, RollyCavesGiantCavernFeature> ROLLY_CAVES_GIANT_CAVERN = FEATURES.register("rolly_caves_giant_cavern",
            () -> new RollyCavesGiantCavernFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynWormBoreDressingFeature> CAVARYN_WORM_BORE_DRESSING = FEATURES.register("cavaryn_worm_bore_dressing",
            () -> new CavarynWormBoreDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynBroodNestDressingFeature> CAVARYN_BROOD_NEST_DRESSING = FEATURES.register("cavaryn_brood_nest_dressing",
            () -> new CavarynBroodNestDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynBroodNestDressingFeature> CAVARYN_BROOD_GALLERY_DRESSING = FEATURES.register("cavaryn_brood_gallery_dressing",
            () -> new CavarynBroodNestDressingFeature(NoneFeatureConfiguration.CODEC, CavarynBroodNestDressingFeature.GALLERY_NOISE));
    public static final DeferredHolder<Feature<?>, CavarynGlowcapGrottoDressingFeature> CAVARYN_GLOWCAP_GROTTO_DRESSING = FEATURES.register("cavaryn_glowcap_grotto_dressing",
            () -> new CavarynGlowcapGrottoDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynMolewormWarrenDressingFeature> CAVARYN_MOLEWORM_WARREN_DRESSING = FEATURES.register("cavaryn_moleworm_warren_dressing",
            () -> new CavarynMolewormWarrenDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynCarapaceRiftDressingFeature> CAVARYN_CARAPACE_RIFT_DRESSING = FEATURES.register("cavaryn_carapace_rift_dressing",
            () -> new CavarynCarapaceRiftDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynSpireDressingFeature> CAVARYN_SPIRE_DRESSING = FEATURES.register("cavaryn_spire_dressing",
            () -> new CavarynSpireDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynRibcageDressingFeature> CAVARYN_RIBCAGE_DRESSING = FEATURES.register("cavaryn_ribcage_dressing",
            () -> new CavarynRibcageDressingFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CavarynBiowartGutDressingFeature> CAVARYN_BIOWART_GUT_DRESSING = FEATURES.register("cavaryn_biowart_gut_dressing",
            () -> new CavarynBiowartGutDressingFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CavarynWallAmberMossFeature> CAVARYN_WALL_AMBER_MOSS = FEATURES.register("cavaryn_wall_amber_moss",
            () -> new CavarynWallAmberMossFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, AntiwaterSpringsFeature> ANTIWATER_SPRINGS = FEATURES.register("antiwater_springs",
            () -> new AntiwaterSpringsFeature(AntiwaterSpringsConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, PotentNyxiteFeature> POTENT_NYXITE_FEATURE = FEATURES.register("potent_nyxite",
            () -> new PotentNyxiteFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ThoraxisBloodCrystalFeature> THORAXIS_BLOOD_CRYSTAL_SPIRES = FEATURES.register("thoraxis_blood_crystal_spires",
            () -> new ThoraxisBloodCrystalFeature(ThoraxisBloodCrystalConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ElythiaCloudFeature> ELYTHIA_CLOUDS = FEATURES.register("elythia_clouds",
            () -> new ElythiaCloudFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, SkyIsleTerrainFeature> SKY_ISLE_TERRAIN = FEATURES.register("sky_isle_terrain",
            () -> new SkyIsleTerrainFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, SkyIsleFeature> SKY_ISLE = FEATURES.register("sky_isle",
            () -> new SkyIsleFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, BedBugNestFeature> BED_BUG_NEST = FEATURES.register("bed_bug_nest",
            () -> new BedBugNestFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, BedBugSurfaceClusterFeature> BED_BUG_SURFACE_CLUSTER = FEATURES.register("bed_bug_surface_cluster",
            () -> new BedBugSurfaceClusterFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CavarynEggPatchFeature> CAVARYN_TERROR_EGG_PATCH = FEATURES.register("cavaryn_terror_egg_patch",
            () -> new CavarynEggPatchFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, GlowcapHugeMushroomFeature> HUGE_GLOWCAP_MUSHROOM = FEATURES.register("huge_glowcap_mushroom",
            () -> new GlowcapHugeMushroomFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, GlowcapHugeMushroomWorldgenFeature> HUGE_GLOWCAP_MUSHROOM_WORLDGEN = FEATURES.register("huge_glowcap_mushroom_worldgen",
            () -> new GlowcapHugeMushroomWorldgenFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, LucidAntiwaterPoolFeature> LUCID_ANTIWATER_POOL = FEATURES.register("lucid_antiwater_pool",
            () -> new LucidAntiwaterPoolFeature(ThoraxisAntiwaterPoolConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, DimensionalTearFeature> DIMENSIONAL_TEAR = FEATURES.register("dimensional_tear",
            () -> new DimensionalTearFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ThoraxisIchorLakeFeature> THORAXIS_ICHOR_LAKE = FEATURES.register("thoraxis_ichor_lake",
            () -> new ThoraxisIchorLakeFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CoralSpikeFeature> ELYTHIA_CORAL_SPIKE = FEATURES.register("elythia_coral_spike",
            () -> new CoralSpikeFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ElythiaReefFeature> ELYTHIA_REEF = FEATURES.register("elythia_reef",
            () -> new ElythiaReefFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, TruffaloSpireFeature> TRUFFALO_SPIRE = FEATURES.register("truffalo_spire",
            () -> new TruffaloSpireFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, FallenOuranwoodFeature> FALLEN_OURANWOOD_TREE = FEATURES.register("fallen_ouranwood_tree",
            () -> new FallenOuranwoodFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, RiverSteppingStonesFeature> RIVER_STEPPING_STONES = FEATURES.register("river_stepping_stones",
            () -> new RiverSteppingStonesFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, RiverLogBridgeFeature> RIVER_LOG_BRIDGE = FEATURES.register("river_log_bridge",
            () -> new RiverLogBridgeFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, FungalMushroomFeature> FUNGAL_MUSHROOM = FEATURES.register("fungal_mushroom",
            () -> new FungalMushroomFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<ThoraxisBiomeSource>> THORAXIS_BIOME_SOURCE = BIOME_SOURCES.register("thoraxis_biome_source",
            () -> ThoraxisBiomeSource.CODEC);
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<CavarynBiomeSource>> CAVARYN_BIOME_SOURCE = BIOME_SOURCES.register("cavaryn_biome_source",
            () -> CavarynBiomeSource.CODEC);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SPRINGY_BOOTS_ARMOR_MATERIAL = ARMOR_MATERIALS.register("springy_boots",
            () -> new ArmorMaterial(
                    createSpringyBootsDefense(),
                    15,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(Items.NETHERITE_BOOTS),
                    List.of(new ArmorMaterial.Layer(Antarchy.id("springy_boots"))),
                    3.0F,
                    0.1F
            ));

    public static Holder<MobEffect> mobEffectHolder(DeferredHolder<MobEffect, ? extends MobEffect> effect) {
        Holder<MobEffect> holder = effect.registeredHolder();
        if (holder != null) {
            return holder;
        }
        holder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get());
        if (holder.kind() == Holder.Kind.REFERENCE) {
            effect.cacheRegisteredHolder(holder);
        }
        return holder;
    }

    public static Holder<Attribute> attributeHolder(DeferredHolder<Attribute, ? extends Attribute> attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute.get());
    }

    private static EnumMap<ArmorItem.Type, Integer> createUltimateArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 6);
        defense.put(ArmorItem.Type.LEGGINGS, 12);
        defense.put(ArmorItem.Type.CHESTPLATE, 16);
        defense.put(ArmorItem.Type.HELMET, 6);
        defense.put(ArmorItem.Type.BODY, 16);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createNightmareArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 4);
        defense.put(ArmorItem.Type.LEGGINGS, 9);
        defense.put(ArmorItem.Type.CHESTPLATE, 11);
        defense.put(ArmorItem.Type.HELMET, 4);
        defense.put(ArmorItem.Type.BODY, 11);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createSpringyBootsDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.LEGGINGS, 0);
        defense.put(ArmorItem.Type.CHESTPLATE, 0);
        defense.put(ArmorItem.Type.HELMET, 0);
        defense.put(ArmorItem.Type.BODY, 0);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createBloodCrystalArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 2);
        defense.put(ArmorItem.Type.LEGGINGS, 5);
        defense.put(ArmorItem.Type.CHESTPLATE, 6);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.BODY, 6);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createDiamondArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.LEGGINGS, 6);
        defense.put(ArmorItem.Type.CHESTPLATE, 8);
        defense.put(ArmorItem.Type.HELMET, 3);
        defense.put(ArmorItem.Type.BODY, 11);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createMogglesArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 0);
        defense.put(ArmorItem.Type.LEGGINGS, 0);
        defense.put(ArmorItem.Type.CHESTPLATE, 0);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.BODY, 2);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createPrimordialArmorDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.LEGGINGS, 6);
        defense.put(ArmorItem.Type.CHESTPLATE, 8);
        defense.put(ArmorItem.Type.HELMET, 3);
        defense.put(ArmorItem.Type.BODY, 8);
        return defense;
    }

    private static EnumMap<ArmorItem.Type, Integer> createFallenKingCrownDefense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 0);
        defense.put(ArmorItem.Type.LEGGINGS, 0);
        defense.put(ArmorItem.Type.CHESTPLATE, 0);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.BODY, 2);
        return defense;
    }

    private static SimpleParticleType simpleParticleType() {
        return new SimpleParticleType(true) {
        };
    }

    private static <T extends ParticleOptions> ParticleType<T> particleType(
            Function<ParticleType<T>, MapCodec<T>> codecFactory,
            Function<ParticleType<T>, StreamCodec<? super ByteBuf, T>> streamCodecFactory
    ) {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<T> codec() {
                return codecFactory.apply(this);
            }

            @Override
            public StreamCodec<? super ByteBuf, T> streamCodec() {
                return streamCodecFactory.apply(this);
            }
        };
    }

}
