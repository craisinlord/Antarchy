package com.craisinlord.antarchy.fabric.registry;

import net.minecraft.world.level.levelgen.feature.NoOpFeature;
import net.minecraft.world.item.crafting.RecipeType;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import com.craisinlord.antarchy.content.worldgen.cavaryn.TiledTemplatePiece;
import com.craisinlord.antarchy.content.worldgen.cavaryn.TiledTemplateStructure;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserBaseParticleOptions;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserParticleOptions;
import com.craisinlord.antarchy.content.client.vfx.VfxOptions;
import com.craisinlord.antarchy.content.effect.IrradiatedMobEffect;
import com.craisinlord.antarchy.content.effect.LumenSoakedMobEffect;
import com.craisinlord.antarchy.content.effect.BleedingMobEffect;
import com.craisinlord.antarchy.content.effect.BloodMoonMobEffect;
import com.craisinlord.antarchy.content.effect.BloodglassWardEffect;
import com.craisinlord.antarchy.content.effect.CommandedMobEffect;
import com.craisinlord.antarchy.content.effect.DreadMobEffect;
import com.craisinlord.antarchy.content.effect.EmperorVenomMobEffect;
import com.craisinlord.antarchy.content.effect.GlimmeringMobEffect;
import com.craisinlord.antarchy.content.effect.GoopedMobEffect;
import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import com.craisinlord.antarchy.content.effect.GrowthMobEffect;
import com.craisinlord.antarchy.content.effect.ParalyzedMobEffect;
import com.craisinlord.antarchy.content.effect.RemembranceMobEffect;
import com.craisinlord.antarchy.content.effect.RoyalVitalityPenaltyEffect;
import com.craisinlord.antarchy.content.effect.SaucedMobEffect;
import com.craisinlord.antarchy.content.effect.ShrinkMobEffect;
import com.craisinlord.antarchy.content.effect.StinkyMobEffect;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerVariant;
import com.craisinlord.antarchy.content.item.AntarchyRepairTags;
import com.craisinlord.antarchy.content.menu.DorrieInventoryMenu;
import com.craisinlord.antarchy.content.menu.GiantFryingPanMenu;
import com.craisinlord.antarchy.content.recipe.AmericanizeRecipe;
import com.craisinlord.antarchy.content.recipe.BigBerthaVariantRecipe;
import com.craisinlord.antarchy.content.recipe.PortalGunVariantRecipe;
import com.craisinlord.antarchy.content.worldgen.OptionalBiomeRule;
import com.craisinlord.antarchy.content.worldgen.OptionalBlockRule;
import com.craisinlord.antarchy.content.worldgen.ants.BrownAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.RainbowAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.RedAntNestFeature;
import com.craisinlord.antarchy.content.worldgen.ants.TermiteNestFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.AmberSpecimenFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBileCystFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBileVeinFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBiomeSource;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBiowartGutDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.BroodWombFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynBroodNestDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCarapaceRiftDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCavityFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCavityUnionFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynCreepvineFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynEggPatchFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynGlowcapGrottoDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynGutFixturesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynMolewormWarrenDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynRibcageDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynRibcageFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynSpireDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynSpireFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWallAmberMossFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWormBoreDressingFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CavarynWormBoreFunction;
import com.craisinlord.antarchy.content.worldgen.cavaryn.ChitinSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.CrystallizedAmberLumpFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.GroundMoltingVinesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.HangingCreeprootsFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.MoltingVinesFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.RollyCavesGiantCavernFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.SpitBugEggPatchFeature;
import com.craisinlord.antarchy.content.worldgen.cavaryn.SpringbugEggCeilingFeature;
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
import com.craisinlord.antarchy.content.worldgen.elythia.OuranwoodTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachForestMossyBoulderFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachForestPondFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PeachTreeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.PrimordialBorderBlendFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.RiverLogBridgeFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.RiverSteppingStonesFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.ThrowbackNerdPoleFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.TruffaloSpireFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.TruffledLoamFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.reef.ElythiaReefFeature;
import com.craisinlord.antarchy.content.worldgen.mushroom.GlowcapHugeMushroomFeature;
import com.craisinlord.antarchy.content.worldgen.mushroom.GlowcapHugeMushroomWorldgenFeature;
import com.craisinlord.antarchy.content.worldgen.ocean.SeashellFeature;
import com.craisinlord.antarchy.content.worldgen.ocean.StarCoralPatchFeature;
import com.craisinlord.antarchy.content.worldgen.overworld.CornPatchFeature;
import com.craisinlord.antarchy.content.worldgen.royal.RoyalTreeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.AntiwaterSpringsFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.GrandCavernStructure;
import com.craisinlord.antarchy.content.worldgen.thoraxis.BedBugNestFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.BedBugSurfaceClusterFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.DimensionalTearFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.LucidAntiwaterPoolFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NadirTreeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NaturalDirectionalVineFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.NyxiteSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.PotentNyxiteFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageGroundPiece;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageStructure;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisBiomeSource;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisBloodCrystalFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisIchorLakeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisRibColumnsFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisTerrainFunction;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisTransitionThroatFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideMountainsFunction;
import com.craisinlord.antarchy.content.worldgen.thoraxis.TyphoniteSpikeFeature;
import com.craisinlord.antarchy.content.worldgen.thoraxis.TyphoniteSwirlFeature;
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
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.EnumMap;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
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
                    Component.translatable("entity.minecraft.villager.computer_scientist"),
                    holder -> holder.value() == COMPUTER_POI.get(),
                    holder -> holder.value() == COMPUTER_POI.get(),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_LIBRARIAN,
                    Int2ObjectMap.ofEntries()));

    public static final DeferredHolder<PoiType, PoiType> PEST_CONTROL_POI = POI_TYPES.register("pest_control",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.ANT_TRAP.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<PoiType, PoiType> ELYTHIA_PORTAL_POI = POI_TYPES.register("elythia_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.ELYTHIA_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> THORAXIS_PORTAL_POI = POI_TYPES.register("thoraxis_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.THORAXIS_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> CAVARYN_PORTAL_POI = POI_TYPES.register("cavaryn_portal",
            () -> new PoiType(Set.copyOf(AntarchyFabricBlocks.CAVARYN_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> PEST_CONTROL = VILLAGER_PROFESSIONS.register("pest_control",
            () -> new VillagerProfession(Component.translatable("entity.minecraft.villager.pest_control"), holder -> holder.value() == PEST_CONTROL_POI.get(),
                    holder -> holder.value() == PEST_CONTROL_POI.get(), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_FLETCHER,
                    Int2ObjectMap.ofEntries()));

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURES = DeferredRegister.create(Registries.FEATURE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, Antarchy.MODID);

    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTION_TYPES = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Antarchy.MODID);
    public static final DeferredRegister<MapCodec<? extends StructurePlacement>> STRUCTURE_PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Antarchy.MODID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Antarchy.MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Antarchy.MODID);
    public static final DeferredHolder<StructureType<?>, StructureType<GrandCavernStructure>> GRAND_CAVERN = STRUCTURE_TYPES.register("grand_cavern",
            () -> () -> GrandCavernStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<TiledTemplateStructure>> TILED_TEMPLATE = STRUCTURE_TYPES.register("tiled_template",
            () -> () -> TiledTemplateStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TILED_TEMPLATE_PIECE = STRUCTURE_PIECES.register("tiled_template_piece",
            () -> (StructurePieceType) TiledTemplatePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<QueenCageStructure>> QUEEN_CAGE = STRUCTURE_TYPES.register("queen_cage", () -> () -> QueenCageStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> QUEEN_CAGE_GROUND_PIECE = STRUCTURE_PIECES.register("queen_cage_ground", () -> (StructurePieceType) QueenCageGroundPiece::new);
    public static final DeferredRegister<MapCodec<? extends MaterialRule>> MATERIAL_RULES = DeferredRegister.create(Registries.MATERIAL_RULE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<Codec<? extends EntitySubPredicate>> ENTITY_SUB_PREDICATES = DeferredRegister.create(Registries.ENTITY_SUB_PREDICATE_TYPE, Antarchy.MODID);

    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, Antarchy.MODID);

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

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> AMERICAN =
            DATA_COMPONENT_TYPES.register("american",
                    () -> DataComponentType.<Unit>builder()
                            .persistent(Unit.CODEC)
                            .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                            .build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> CRITTER_CAGE_ENTITY_TYPE_COMPONENT =
            DATA_COMPONENT_TYPES.register("critter_cage_entity_type",
                    () -> DataComponentType.<Identifier>builder()
                            .persistent(Identifier.CODEC)
                            .networkSynchronized(Identifier.STREAM_CODEC)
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

    public static final ArmorMaterial ULTIMATE_ARMOR_MATERIAL = new ArmorMaterial(
            62,
            createUltimateArmorDefense(),
            10,
            SoundEvents.ARMOR_EQUIP_DIAMOND,
            2.0F,
            (float) AntarchySettings.ultimateArmorKnockbackResistance(),
            AntarchyRepairTags.ULTIMATE,
            equipmentAsset("ultimate_armor")
    );

    public static final ArmorMaterial NIGHTMARE_ARMOR_MATERIAL = new ArmorMaterial(
            41,
            createNightmareArmorDefense(),
            10,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.0F,
            (float) AntarchySettings.nightmareArmorKnockbackResistance(),
            AntarchyRepairTags.NIGHTMARE,
            equipmentAsset("nightmare_armor")
    );

    public static final ArmorMaterial PRIMORDIAL_ARMOR_MATERIAL = new ArmorMaterial(
            37,
            createPrimordialArmorDefense(),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.5F,
            0.1F,
            AntarchyRepairTags.PRIMORDIAL,
            equipmentAsset("primordial")
    );

    public static final ArmorMaterial BLOOD_CRYSTAL_ARMOR_MATERIAL = new ArmorMaterial(
            0,
            createBloodCrystalArmorDefense(),
            30,
            Holder.direct(SoundEvent.createVariableRangeEvent(Antarchy.id("blood_crystal_armor_equip"))),
            0.0F,
            0.0F,
            AntarchyRepairTags.BLOOD_CRYSTAL,
            equipmentAsset("blood_crystal")
    );
    public static final ArmorMaterial TIGERS_EYE_ARMOR_MATERIAL = new ArmorMaterial(
            33,
            createDiamondArmorDefense(),
            18,
            SoundEvents.ARMOR_EQUIP_GOLD,
            2.0F,
            0.0F,
            AntarchyRepairTags.TIGERS_EYE,
            equipmentAsset("tigers_eye")
    );

    public static final ArmorMaterial MOGGLES_ARMOR_MATERIAL = new ArmorMaterial(
            0,
            createMogglesArmorDefense(),
            12,
            SoundEvents.ARMOR_EQUIP_GOLD,
            0.0F,
            0.0F,
            ItemTags.REPAIRS_GOLD_ARMOR,
            equipmentAsset("moggles")
    );

    public static final ArmorMaterial FALLEN_KING_CROWN_ARMOR_MATERIAL = new ArmorMaterial(
            7,
            createFallenKingCrownDefense(),
            25,
            SoundEvents.ARMOR_EQUIP_GOLD,
            0.0F,
            0.0F,
            ItemTags.REPAIRS_GOLD_ARMOR,
            equipmentAsset("fallen_king_crown")
    );

    public static final ArmorMaterial ROYAL_GUARDIAN_ARMOR_MATERIAL = new ArmorMaterial(
            AntarchySettings.royalArmorDurabilityMultiplier(),
            new EnumMap<>(ArmorType.class),
            AntarchySettings.royalArmorEnchantability(),
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            0.0F,
            0.0F,
            AntarchyRepairTags.ROYAL_GUARDIAN,
            equipmentAsset("royal_guardian")
    );

    public static final ArmorMaterial ROYAL_ASSAILANT_ARMOR_MATERIAL = new ArmorMaterial(
            AntarchySettings.royalArmorDurabilityMultiplier(),
            new EnumMap<>(ArmorType.class),
            AntarchySettings.royalArmorEnchantability(),
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            0.0F,
            0.0F,
            AntarchyRepairTags.ROYAL_ASSAILANT,
            equipmentAsset("royal_assailant")
    );

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DREAM_FIRE_FLAME = PARTICLE_TYPES.register("dream_fire_flame",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_LINE = PARTICLE_TYPES.register("wind_line",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REMEMBRANCE_FLAME = PARTICLE_TYPES.register("remembrance_flame",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REMEMBRANCE_MOTE = PARTICLE_TYPES.register("remembrance_mote",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUMEN_DRIP = PARTICLE_TYPES.register("lumen_drip",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BUG_SPRAY_PARTICLE = PARTICLE_TYPES.register("bug_spray",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NIGHTMARE_FIRE_FLAME = PARTICLE_TYPES.register("nightmare_fire_flame",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STINKY_GAS = PARTICLE_TYPES.register("stinky_gas",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STINKY_FLY = PARTICLE_TYPES.register("stinky_fly",
            () -> simpleParticleType());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PEACH_LEAVES_PARTICLE = PARTICLE_TYPES.register("peach_leaves_particle",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LOTUS_POLLEN = PARTICLE_TYPES.register("lotus_pollen",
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

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPORAL_GLINT_SLOW = PARTICLE_TYPES.register("temporal_glint_slow",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPORAL_GLINT_FAST = PARTICLE_TYPES.register("temporal_glint_fast",
            () -> simpleParticleType());
    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_BASE = PARTICLE_TYPES.register("inverted_geyser_base",
            () -> particleType(InvertedGeyserBaseParticleOptions::codec, InvertedGeyserBaseParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserParticleOptions>> INVERTED_GEYSER_PLUME = PARTICLE_TYPES.register("inverted_geyser_plume",
            () -> particleType(InvertedGeyserParticleOptions::codec, InvertedGeyserParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserBaseParticleOptions>> INVERTED_GEYSER_POOF = PARTICLE_TYPES.register("inverted_geyser_poof",
            () -> particleType(InvertedGeyserBaseParticleOptions::codec, InvertedGeyserBaseParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<InvertedGeyserParticleOptions>> INVERTED_GEYSER_ERUPTION = PARTICLE_TYPES.register("inverted_geyser_eruption",
            () -> particleType(InvertedGeyserParticleOptions::codec, InvertedGeyserParticleOptions::streamCodec));

    public static final DeferredHolder<ParticleType<?>, ParticleType<VfxOptions>> VFX = PARTICLE_TYPES.register("vfx",
            () -> particleType(VfxOptions::codec, VfxOptions::streamCodec));

    public static final DeferredHolder<MobEffect, DreadMobEffect> DREAD = MOB_EFFECTS.register("dread", DreadMobEffect::new);
    public static final DeferredHolder<MobEffect, BleedingMobEffect> BLEEDING = MOB_EFFECTS.register("bleeding", BleedingMobEffect::new);
    public static final DeferredHolder<MobEffect, BloodMoonMobEffect> BLOOD_MOON = MOB_EFFECTS.register("blood_moon", BloodMoonMobEffect::new);
    public static final DeferredHolder<MobEffect, SaucedMobEffect> SAUCED = MOB_EFFECTS.register("sauced", SaucedMobEffect::new);
    public static final DeferredHolder<MobEffect, EmperorVenomMobEffect> EMPEROR_VENOM = MOB_EFFECTS.register("emperor_venom", EmperorVenomMobEffect::new);

    public static final DeferredHolder<MobEffect, ParalyzedMobEffect> PARALYZED = MOB_EFFECTS.register("paralyzed", ParalyzedMobEffect::new);

    public static final DeferredHolder<MobEffect, CommandedMobEffect> COMMANDED = MOB_EFFECTS.register("commanded", CommandedMobEffect::new);

    public static final DeferredHolder<MobEffect, StinkyMobEffect> STINKY = MOB_EFFECTS.register("stinky", StinkyMobEffect::new);

    public static final DeferredHolder<MobEffect, GoopedMobEffect> GOOPED = MOB_EFFECTS.register("gooped", GoopedMobEffect::new);
    public static final DeferredHolder<MobEffect, InkedMobEffect> INKED = MOB_EFFECTS.register("inked", InkedMobEffect::new);

    public static final DeferredHolder<MobEffect, BloodglassWardEffect> BLOODGLASS_WARD = MOB_EFFECTS.register("bloodglass_ward", BloodglassWardEffect::new);

    public static final DeferredHolder<MobEffect, GlimmeringMobEffect> GLIMMERING = MOB_EFFECTS.register("glimmering", GlimmeringMobEffect::new);
    public static final DeferredHolder<MobEffect, RemembranceMobEffect> REMEMBRANCE = MOB_EFFECTS.register("remembrance", RemembranceMobEffect::new);
    public static final DeferredHolder<MobEffect, RoyalVitalityPenaltyEffect> ROYAL_VITALITY_PENALTY = MOB_EFFECTS.register("royal_vitality_penalty", RoyalVitalityPenaltyEffect::new);

    public static final DeferredHolder<Attribute, Attribute> BLOODGLASS_MAX_HEARTS = ATTRIBUTES.register(
            "bloodglass_max_hearts",
            () -> new RangedAttribute("attribute.antarchy.bloodglass_max_hearts", 0.0D, 0.0D, 8.0D).setSyncable(true)
    );

    public static final DeferredHolder<Potion, Potion> INVERSION = POTIONS.register("inversion",
            () -> new Potion("inversion", new MobEffectInstance(AnthologyEffects.inverted(), 600)));

    public static final DeferredHolder<Potion, Potion> LONG_INVERSION = POTIONS.register("long_inversion",
            () -> new Potion("inversion", new MobEffectInstance(AnthologyEffects.inverted(), 2400)));
    public static final DeferredHolder<Potion, Potion> REMEMBRANCE_POTION = POTIONS.register("remembrance",
            () -> new Potion("remembrance", new MobEffectInstance(mobEffectHolder(REMEMBRANCE), 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_REMEMBRANCE = POTIONS.register("long_remembrance",
            () -> new Potion("remembrance", new MobEffectInstance(mobEffectHolder(REMEMBRANCE), 9600)));
    public static final DeferredHolder<Potion, Potion> COMMAND = POTIONS.register("command",
            () -> new Potion("command", new MobEffectInstance(mobEffectHolder(COMMANDED), 600)));
    public static final DeferredHolder<Potion, Potion> LONG_COMMAND = POTIONS.register("long_command",
            () -> new Potion("command", new MobEffectInstance(mobEffectHolder(COMMANDED), 1200)));
    public static final DeferredHolder<Potion, Potion> TIME_DILATION = POTIONS.register("time_dilation",
            () -> new Potion("time_dilation", new MobEffectInstance(AnthologyEffects.dilated(), 1200)));
    public static final DeferredHolder<Potion, Potion> LONG_TIME_DILATION = POTIONS.register("long_time_dilation",
            () -> new Potion("time_dilation", new MobEffectInstance(AnthologyEffects.dilated(), 1200, 1)));
    public static final DeferredHolder<Potion, Potion> TIME_CONTRACTION = POTIONS.register("time_contraction",
            () -> new Potion("time_contraction", new MobEffectInstance(AnthologyEffects.contracted(), 1200)));
    public static final DeferredHolder<Potion, Potion> LONG_TIME_CONTRACTION = POTIONS.register("long_time_contraction",
            () -> new Potion("time_contraction", new MobEffectInstance(AnthologyEffects.contracted(), 1200, 1)));

    public static final DeferredHolder<Potion, Potion> STINKY_POTION = POTIONS.register("stinky",
            () -> new Potion("stinky", new MobEffectInstance(mobEffectHolder(STINKY), 1200)));

    public static final DeferredHolder<Potion, Potion> LONG_STINKY = POTIONS.register("long_stinky",
            () -> new Potion("stinky", new MobEffectInstance(mobEffectHolder(STINKY), 2400)));

    public static final DeferredHolder<MobEffect, ShrinkMobEffect> SHRINKING_EFFECT = MOB_EFFECTS.register("shrinking", ShrinkMobEffect::new);

    public static final DeferredHolder<MobEffect, GrowthMobEffect> GROWTH_EFFECT = MOB_EFFECTS.register("growth", GrowthMobEffect::new);
    public static final DeferredHolder<MobEffect, LumenSoakedMobEffect> LUMEN_SOAKED = MOB_EFFECTS.register("lumen_soaked", LumenSoakedMobEffect::new);
    public static final DeferredHolder<MobEffect, IrradiatedMobEffect> IRRADIATED = MOB_EFFECTS.register("irradiated", IrradiatedMobEffect::new);

    public static final DeferredHolder<Potion, Potion> PARALYSIS = POTIONS.register("paralysis",
            () -> new Potion("paralysis", new MobEffectInstance(mobEffectHolder(PARALYZED), 200)));

    public static final DeferredHolder<Potion, Potion> LONG_PARALYSIS = POTIONS.register("long_paralysis",
            () -> new Potion("paralysis", new MobEffectInstance(mobEffectHolder(PARALYZED), 400)));

    public static final DeferredHolder<Potion, Potion> HASTE = POTIONS.register("haste",
            () -> new Potion("haste", new MobEffectInstance(MobEffects.HASTE, 1200, 0)));

    public static final DeferredHolder<Potion, Potion> STRONG_HASTE = POTIONS.register("strong_haste",
            () -> new Potion("haste", new MobEffectInstance(MobEffects.HASTE, 600, 1)));

    public static final DeferredHolder<Potion, Potion> SHRINKING = POTIONS.register("shrinking",
            () -> new Potion("shrinking", new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 1200, 0)));

    public static final DeferredHolder<Potion, Potion> STRONG_SHRINKING = POTIONS.register("strong_shrinking",
            () -> new Potion("shrinking", new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 900, 1)));

    public static final DeferredHolder<Potion, Potion> EXTREME_SHRINKING = POTIONS.register("extreme_shrinking",
            () -> new Potion("shrinking", new MobEffectInstance(mobEffectHolder(SHRINKING_EFFECT), 600, 2)));

    public static final DeferredHolder<Potion, Potion> GROWING = POTIONS.register("growing",
            () -> new Potion("growing", new MobEffectInstance(mobEffectHolder(GROWTH_EFFECT), 1200, 0)));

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

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RedAntNestFeature>> RED_ANT_NEST_FEATURE = FEATURES.register("red_ant_nest",
            () -> RedAntNestFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<BrownAntNestFeature>> BROWN_ANT_NEST_FEATURE = FEATURES.register("brown_ant_nest",
            () -> BrownAntNestFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RainbowAntNestFeature>> RAINBOW_ANT_NEST_FEATURE = FEATURES.register("rainbow_ant_nest",
            () -> RainbowAntNestFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TermiteNestFeature>> TERMITE_NEST_FEATURE = FEATURES.register("termite_nest",
            () -> TermiteNestFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<OuranwoodTreeFeature>> OURANWOOD_LARGE_TREE = FEATURES.register("ouranwood_large_tree",
            () -> OuranwoodTreeFeature.LARGE_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<OuranwoodTreeFeature>> OURANWOOD_YOUNG_TREE = FEATURES.register("ouranwood_young_tree",
            () -> OuranwoodTreeFeature.YOUNG_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<OuranwoodTreeFeature>> OURANWOOD_MEDIUM_TREE = FEATURES.register("ouranwood_medium_tree",
            () -> OuranwoodTreeFeature.MEDIUM_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<OuranwoodCocoonTreeFeature>> OURANWOOD_COCOON_TREE = FEATURES.register("ouranwood_cocoon_tree",
            () -> OuranwoodCocoonTreeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PeachTreeFeature>> PEACH_TREE_FEATURE = FEATURES.register("peach_tree",
            () -> PeachTreeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PeachTreeFeature>> PEACH_LARGE_TREE_FEATURE = FEATURES.register("peach_large_tree",
            () -> PeachTreeFeature.LARGE_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<NadirTreeFeature>> NADIR_TREE_FEATURE = FEATURES.register("nadir_tree",
            () -> NadirTreeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TruffaloTreeFeature>> TRUFFALO_TREE_FEATURE = FEATURES.register("truffalo_tree",
            () -> TruffaloTreeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RoyalTreeFeature>> ROYAL_TREE_FEATURE = FEATURES.register("royal_tree",
            () -> RoyalTreeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<KingsTreeGridFeature>> KINGS_TREE_GRID = FEATURES.register("kings_tree_grid",
            () -> KingsTreeGridFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> ELYTHIA_FOREST_FLORA = FEATURES.register("elythia_forest_flora",
            () -> ElythiaFloraFeature.FOREST_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> ELYTHIA_MEADOW_FLORA = FEATURES.register("elythia_meadow_flora",
            () -> ElythiaFloraFeature.MEADOW_CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> PRIMORDIAL_PLAINS_FLORA = FEATURES.register("primordial_plains_flora",
            () -> ElythiaFloraFeature.PRIMORDIAL_PLAINS_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> PEACH_FOREST_FLORA = FEATURES.register("peach_forest_flora",
            () -> ElythiaFloraFeature.PEACH_FOREST_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> FLOWER_FOREST_MILKWEED = FEATURES.register("flower_forest_milkweed",
            () -> ElythiaFloraFeature.FLOWER_FOREST_MILKWEED_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CornPatchFeature>> CORN_PATCH = FEATURES.register("corn_patch",
            () -> CornPatchFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<StarCoralPatchFeature>> STAR_CORAL_PATCH = FEATURES.register("star_coral_patch",
            () -> StarCoralPatchFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<SeashellFeature>> SEASHELL_PATCH = FEATURES.register("seashell_patch",
            () -> SeashellFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaFloraFeature>> ELYTHIA_BUTTERFLY_FIELDS_FLORA = FEATURES.register("butterfly_fields_flora",
            () -> ElythiaFloraFeature.BUTTERFLY_FIELDS_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaSurfaceCoverFeature>> ELYTHIA_SURFACE_COVER = FEATURES.register("elythia_surface_cover",
            () -> ElythiaSurfaceCoverFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaUndergroundFeature>> ELYTHIA_UNDERGROUND = FEATURES.register("elythia_underground",
            () -> ElythiaUndergroundFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<BrutalflyCocoonFeature>> BRUTALFLY_COCOON = FEATURES.register("brutalfly_cocoon",
            () -> BrutalflyCocoonFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<MolewormTunnelsFeature>> ELYTHIA_MOLEWORM_TUNNELS = FEATURES.register("elythia_moleworm_tunnels",
            () -> MolewormTunnelsFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<MolewormCaveEntranceFeature>> ELYTHIA_MOLEWORM_CAVE_ENTRANCES = FEATURES.register("elythia_moleworm_cave_entrances",
            () -> MolewormCaveEntranceFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<MolewormWarrensFeature>> ELYTHIA_MOLEWORM_WARRENS = FEATURES.register("elythia_moleworm_warrens",
            () -> MolewormWarrensFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<MolewormSurfaceMoundsFeature>> ELYTHIA_MOLEWORM_SURFACE_MOUNDS = FEATURES.register("elythia_moleworm_surface_mounds",
            () -> MolewormSurfaceMoundsFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<FlytrapPatchFeature>> FLYTRAP_PATCH = FEATURES.register("flytrap_patch",
            () -> FlytrapPatchFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<ElythiaBiomeSource>> ELYTHIA_BIOME_SOURCE = BIOME_SOURCES.register("elythia_biome_source",
            () -> ElythiaBiomeSource.CODEC);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaRiverCarveFunction>> ELYTHIA_RIVER_CARVE = DENSITY_FUNCTION_TYPES.register("elythia_river_carve",
            () -> ElythiaRiverCarveFunction.CODEC);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ElythiaHydrology>> ELYTHIA_HYDROLOGY = DENSITY_FUNCTION_TYPES.register("elythia_hydrology",
            () -> ElythiaHydrology.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaPondFeature>> ELYTHIA_POND = FEATURES.register("elythia_pond",
            () -> ElythiaPondFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<LumenPoolFeature>> LUMEN_POOL = FEATURES.register("lumen_pools",
            () -> LumenPoolFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<LumenLilyPadFeature>> LUMEN_LILY_PADS = FEATURES.register("lumen_lily_pads",
            () -> LumenLilyPadFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GlimmeringReedFeature>> GLIMMERING_REEDS = FEATURES.register("glimmering_reeds",
            () -> GlimmeringReedFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<NaturalDirectionalVineFeature>> SPIRALING_VINES = FEATURES.register("spiraling_vines",
            () -> NaturalDirectionalVineFeature.SPIRALING_VINES_CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<NaturalDirectionalVineFeature>> GOREVINE = FEATURES.register("gorevine",
            () -> NaturalDirectionalVineFeature.GOREVINE_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GiantLilyPadPatchFeature>> GIANT_LILY_PAD_PATCH = FEATURES.register("giant_lily_pad_patch",
            () -> GiantLilyPadPatchFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GiantLilyPadPatchFeature>> GIANT_LILY_PAD_PATCH_PEACH_FOREST = FEATURES.register("giant_lily_pad_patch_peach_forest",
            () -> GiantLilyPadPatchFeature.PEACH_FOREST_CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<LumenStreamFeature>> LUMEN_STREAM = FEATURES.register("lumen_streams",
            () -> LumenStreamFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<LumenSpireFeature>> LUMEN_SPIRE = FEATURES.register("lumen_spires",
            () -> LumenSpireFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaGeologyFeature>> ELYTHIA_GEOLOGY = FEATURES.register("elythia_geology",
            () -> ElythiaGeologyFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaMountainScreeFeature>> ELYTHIA_MOUNTAIN_SCREE = FEATURES.register("elythia_mountain_scree",
            () -> ElythiaMountainScreeFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaRockFormationFeature>> ELYTHIA_ROCK_FORMATION = FEATURES.register("elythia_rock_formation",
            () -> ElythiaRockFormationFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaStoneTorFeature>> ELYTHIA_STONE_TOR = FEATURES.register("elythia_stone_tor",
            () -> ElythiaStoneTorFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaStoneRuinFeature>> ELYTHIA_STONE_RUIN = FEATURES.register("elythia_stone_ruin",
            () -> ElythiaStoneRuinFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaTuffBoulderFeature>> ELYTHIA_TUFF_BOULDER = FEATURES.register("elythia_tuff_boulder",
            () -> ElythiaTuffBoulderFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaLargeTuffBoulderFeature>> ELYTHIA_LARGE_TUFF_BOULDER = FEATURES.register("elythia_large_tuff_boulder",
            () -> ElythiaLargeTuffBoulderFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PeachForestMossyBoulderFeature>> PEACH_FOREST_MOSSY_BOULDER = FEATURES.register("peach_forest_mossy_boulder",
            () -> PeachForestMossyBoulderFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PeachForestPondFeature>> PEACH_FOREST_POND = FEATURES.register("peach_forest_pond",
            () -> PeachForestPondFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThoraxisTransitionThroatFeature>> THORAXIS_TRANSITION_THROAT = FEATURES.register("thoraxis_transition_throat",
            () -> ThoraxisTransitionThroatFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<NoOpFeature>> QUEEN_HAVOC_TRAIL = FEATURES.register("queen_havoc_trail",
            () -> MapCodec.unit(NoOpFeature::new));

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThoraxisRibColumnsFeature>> THORAXIS_RIB_COLUMNS = FEATURES.register("thoraxis_rib_columns",
            () -> ThoraxisRibColumnsFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThoraxisSpikeFeature>> THORAXIS_SPIKE = FEATURES.register("thoraxis_spike",
            () -> ThoraxisSpikeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<NyxiteSpikeFeature>> NYXITE_SPIKES = FEATURES.register("nyxite_spikes",
            () -> NyxiteSpikeFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TyphoniteSpikeFeature>> TYPHONITE_SPIKES = FEATURES.register("typhonite_spikes",
            () -> TyphoniteSpikeFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TyphoniteSwirlFeature>> TYPHONITE_SWIRLS = FEATURES.register("typhonite_swirls",
            () -> TyphoniteSwirlFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ChitinSpikeFeature>> CAVARYN_CHITIN_SPIKES = FEATURES.register("cavaryn_chitin_spikes",
            () -> ChitinSpikeFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CrystallizedAmberLumpFeature>> CRYSTALLIZED_AMBER_LUMP = FEATURES.register("crystallized_amber_lump", () -> CrystallizedAmberLumpFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<AmberSpecimenFeature>> AMBER_SPECIMEN = FEATURES.register("amber_specimen", () -> AmberSpecimenFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynGutFixturesFeature>> CAVARYN_GUT_FIXTURES = FEATURES.register("cavaryn_gut_fixtures", () -> CavarynGutFixturesFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynBileVeinFeature>> CAVARYN_BILE_VEINS = FEATURES.register("cavaryn_bile_veins",
            () -> CavarynBileVeinFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynBileCystFeature>> CAVARYN_BILE_CYSTS = FEATURES.register("cavaryn_bile_cysts",
            () -> CavarynBileCystFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynCreepvineFeature>> CAVARYN_CREEPVINE = FEATURES.register("cavaryn_creepvine",
            () -> CavarynCreepvineFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<HangingCreeprootsFeature>> HANGING_CREEPROOTS = FEATURES.register("hanging_creeproots",
            () -> HangingCreeprootsFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<MoltingVinesFeature>> MOLTING_VINES = FEATURES.register("molting_vines",
            () -> MoltingVinesFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GroundMoltingVinesFeature>> GROUND_MOLTING_VINES = FEATURES.register("ground_molting_vines",
            () -> GroundMoltingVinesFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<SpringbugEggCeilingFeature>> SPRINGBUG_EGG_CEILING = FEATURES.register("springbug_egg_ceiling",
            () -> SpringbugEggCeilingFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<SpitBugEggPatchFeature>> SPIT_BUG_EGG_PATCH = FEATURES.register("spit_bug_egg_patch",
            () -> SpitBugEggPatchFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RollyCavesGiantCavernFeature>> ROLLY_CAVES_GIANT_CAVERN = FEATURES.register("rolly_caves_giant_cavern",
            () -> RollyCavesGiantCavernFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynWallAmberMossFeature>> CAVARYN_WALL_AMBER_MOSS = FEATURES.register("cavaryn_wall_amber_moss",
            () -> CavarynWallAmberMossFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<AntiwaterSpringsFeature>> ANTIWATER_SPRINGS = FEATURES.register("antiwater_springs",
            () -> AntiwaterSpringsFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PotentNyxiteFeature>> POTENT_NYXITE_FEATURE = FEATURES.register("potent_nyxite",
            () -> PotentNyxiteFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThoraxisBloodCrystalFeature>> THORAXIS_BLOOD_CRYSTAL_SPIRES = FEATURES.register("thoraxis_blood_crystal_spires",
            () -> ThoraxisBloodCrystalFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaCloudFeature>> ELYTHIA_CLOUDS = FEATURES.register("elythia_clouds",
            () -> ElythiaCloudFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<SkyIsleTerrainFeature>> SKY_ISLE_TERRAIN = FEATURES.register("sky_isle_terrain",
            () -> SkyIsleTerrainFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<SkyIsleFeature>> SKY_ISLE = FEATURES.register("sky_isle",
            () -> SkyIsleFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<BedBugNestFeature>> BED_BUG_NEST = FEATURES.register("bed_bug_nest",
            () -> BedBugNestFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<BedBugSurfaceClusterFeature>> BED_BUG_SURFACE_CLUSTER = FEATURES.register("bed_bug_surface_cluster",
            () -> BedBugSurfaceClusterFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynEggPatchFeature>> CAVARYN_TERROR_EGG_PATCH = FEATURES.register("cavaryn_terror_egg_patch",
            () -> CavarynEggPatchFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GlowcapHugeMushroomFeature>> HUGE_GLOWCAP_MUSHROOM = FEATURES.register("huge_glowcap_mushroom",
            () -> GlowcapHugeMushroomFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GlowcapHugeMushroomWorldgenFeature>> HUGE_GLOWCAP_MUSHROOM_WORLDGEN = FEATURES.register("huge_glowcap_mushroom_worldgen",
            () -> GlowcapHugeMushroomWorldgenFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<LucidAntiwaterPoolFeature>> LUCID_ANTIWATER_POOL = FEATURES.register("lucid_antiwater_pool",
            () -> LucidAntiwaterPoolFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<DimensionalTearFeature>> DIMENSIONAL_TEAR = FEATURES.register("dimensional_tear",
            () -> DimensionalTearFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThoraxisIchorLakeFeature>> THORAXIS_ICHOR_LAKE = FEATURES.register("thoraxis_ichor_lake",
            () -> ThoraxisIchorLakeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CoralSpikeFeature>> ELYTHIA_CORAL_SPIKE = FEATURES.register("elythia_coral_spike",
            () -> CoralSpikeFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<FallenOuranwoodFeature>> FALLEN_OURANWOOD_TREE = FEATURES.register("fallen_ouranwood_tree",
            () -> FallenOuranwoodFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<FungalMushroomFeature>> FUNGAL_MUSHROOM = FEATURES.register("fungal_mushroom",
            () -> FungalMushroomFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<ThoraxisBiomeSource>> THORAXIS_BIOME_SOURCE = BIOME_SOURCES.register("thoraxis_biome_source",
            () -> ThoraxisBiomeSource.CODEC);
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<CavarynBiomeSource>> CAVARYN_BIOME_SOURCE = BIOME_SOURCES.register("cavaryn_biome_source",
            () -> CavarynBiomeSource.CODEC);

    public static final ArmorMaterial SPRINGY_BOOTS_ARMOR_MATERIAL = new ArmorMaterial(
            37,
            createSpringyBootsDefense(),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.0F,
            0.1F,
            AntarchyRepairTags.SPRINGY_BOOTS,
            equipmentAsset("springy_boots")
    );

    public static Holder<MobEffect> mobEffectHolder(DeferredHolder<MobEffect, ? extends MobEffect> effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get());
    }

    public static Holder<Attribute> attributeHolder(DeferredHolder<Attribute, ? extends Attribute> attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute.get());
    }

    private static ResourceKey<EquipmentAsset> equipmentAsset(String path) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, Antarchy.id(path));
    }

    private static EnumMap<ArmorType, Integer> createUltimateArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 6);
        defense.put(ArmorType.LEGGINGS, 12);
        defense.put(ArmorType.CHESTPLATE, 16);
        defense.put(ArmorType.HELMET, 6);
        defense.put(ArmorType.BODY, 16);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createNightmareArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 4);
        defense.put(ArmorType.LEGGINGS, 9);
        defense.put(ArmorType.CHESTPLATE, 11);
        defense.put(ArmorType.HELMET, 4);
        defense.put(ArmorType.BODY, 11);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createSpringyBootsDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 3);
        defense.put(ArmorType.LEGGINGS, 0);
        defense.put(ArmorType.CHESTPLATE, 0);
        defense.put(ArmorType.HELMET, 0);
        defense.put(ArmorType.BODY, 0);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createBloodCrystalArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 2);
        defense.put(ArmorType.LEGGINGS, 5);
        defense.put(ArmorType.CHESTPLATE, 6);
        defense.put(ArmorType.HELMET, 2);
        defense.put(ArmorType.BODY, 6);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createDiamondArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 3);
        defense.put(ArmorType.LEGGINGS, 6);
        defense.put(ArmorType.CHESTPLATE, 8);
        defense.put(ArmorType.HELMET, 3);
        defense.put(ArmorType.BODY, 11);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createMogglesArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 0);
        defense.put(ArmorType.LEGGINGS, 0);
        defense.put(ArmorType.CHESTPLATE, 0);
        defense.put(ArmorType.HELMET, 2);
        defense.put(ArmorType.BODY, 2);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createPrimordialArmorDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 3);
        defense.put(ArmorType.LEGGINGS, 6);
        defense.put(ArmorType.CHESTPLATE, 8);
        defense.put(ArmorType.HELMET, 3);
        defense.put(ArmorType.BODY, 8);
        return defense;
    }

    private static EnumMap<ArmorType, Integer> createFallenKingCrownDefense() {
        EnumMap<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, 0);
        defense.put(ArmorType.LEGGINGS, 0);
        defense.put(ArmorType.CHESTPLATE, 0);
        defense.put(ArmorType.HELMET, 2);
        defense.put(ArmorType.BODY, 2);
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
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynWormBoreDressingFeature>> CAVARYN_WORM_BORE_DRESSING = FEATURES.register("cavaryn_worm_bore_dressing",
            () -> CavarynWormBoreDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynBroodNestDressingFeature>> CAVARYN_BROOD_NEST_DRESSING = FEATURES.register("cavaryn_brood_nest_dressing",
            () -> CavarynBroodNestDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynBroodNestDressingFeature>> CAVARYN_BROOD_GALLERY_DRESSING = FEATURES.register("cavaryn_brood_gallery_dressing",
            () -> CavarynBroodNestDressingFeature.GALLERY_CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynGlowcapGrottoDressingFeature>> CAVARYN_GLOWCAP_GROTTO_DRESSING = FEATURES.register("cavaryn_glowcap_grotto_dressing",
            () -> CavarynGlowcapGrottoDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynMolewormWarrenDressingFeature>> CAVARYN_MOLEWORM_WARREN_DRESSING = FEATURES.register("cavaryn_moleworm_warren_dressing",
            () -> CavarynMolewormWarrenDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynCarapaceRiftDressingFeature>> CAVARYN_CARAPACE_RIFT_DRESSING = FEATURES.register("cavaryn_carapace_rift_dressing",
            () -> CavarynCarapaceRiftDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynSpireDressingFeature>> CAVARYN_SPIRE_DRESSING = FEATURES.register("cavaryn_spire_dressing",
            () -> CavarynSpireDressingFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynRibcageDressingFeature>> CAVARYN_RIBCAGE_DRESSING = FEATURES.register("cavaryn_ribcage_dressing",
            () -> CavarynRibcageDressingFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<BroodWombFeature>> BROOD_WOMB = FEATURES.register("brood_womb",
            () -> BroodWombFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CavarynBiowartGutDressingFeature>> CAVARYN_BIOWART_GUT_DRESSING = FEATURES.register("cavaryn_biowart_gut_dressing",
            () -> CavarynBiowartGutDressingFeature.CODEC);;
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ElythiaReefFeature>> ELYTHIA_REEF = FEATURES.register("elythia_reef",
            () -> ElythiaReefFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ThoraxisTerrainFunction>> THORAXIS_TERRAIN = DENSITY_FUNCTION_TYPES.register("thoraxis_terrain",
            () -> ThoraxisTerrainFunction.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ThoraxisUndersideMountainsFunction>> THORAXIS_UNDERSIDE_MOUNTAINS = DENSITY_FUNCTION_TYPES.register("thoraxis_underside_mountains",
            () -> ThoraxisUndersideMountainsFunction.CODEC);

    public static final DeferredHolder<MapCodec<? extends MaterialRule>, MapCodec<ElythiaBiomeDispatchRule.Source>> ELYTHIA_BIOME_DISPATCH = MATERIAL_RULES.register("elythia_biome_dispatch",
            () -> ElythiaBiomeDispatchRule.Source.CODEC);
    public static final DeferredHolder<MapCodec<? extends MaterialRule>, MapCodec<OptionalBlockRule.Source>> OPTIONAL_BLOCK = MATERIAL_RULES.register("optional_block",
            () -> OptionalBlockRule.Source.CODEC);
    public static final DeferredHolder<MapCodec<? extends MaterialRule>, MapCodec<OptionalBiomeRule.Source>> OPTIONAL_BIOME = MATERIAL_RULES.register("optional_biome",
            () -> OptionalBiomeRule.Source.CODEC);
    public static final DeferredHolder<MapCodec<? extends MaterialRule>, MapCodec<ElythiaSurfaceBuilder.Root>> ELYTHIA_SURFACE_ROOT = MATERIAL_RULES.register("elythia_surface_root",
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
    public static final DeferredHolder<MapCodec<? extends StructurePlacement>, MapCodec<SkyIslePlacement>> SKY_ISLE_CROWN = STRUCTURE_PLACEMENTS.register("sky_isle_crown",
            () -> SkyIslePlacement.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ThrowbackNerdPoleFeature>> THROWBACK_NERD_POLE = FEATURES.register("throwback_nerd_pole", () -> ThrowbackNerdPoleFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<GlimmeringFallFeature>> GLIMMERING_FALL = FEATURES.register("glimmering_fall", () -> GlimmeringFallFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TruffaloSpireFeature>> TRUFFALO_SPIRE = FEATURES.register("truffalo_spire", () -> TruffaloSpireFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RiverSteppingStonesFeature>> RIVER_STEPPING_STONES = FEATURES.register("river_stepping_stones", () -> RiverSteppingStonesFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RiverLogBridgeFeature>> RIVER_LOG_BRIDGE = FEATURES.register("river_log_bridge", () -> RiverLogBridgeFeature.CODEC);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GROUND_MIST = PARTICLE_TYPES.register("ground_mist", () -> new SimpleParticleType(true) {});
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> KRAKEN_INK = PARTICLE_TYPES.register("kraken_ink", () -> new SimpleParticleType(true) {});
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_ACID_PUFF = PARTICLE_TYPES.register("antzilla_acid_puff", () -> new SimpleParticleType(true) {});
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_HOT_PUFF = PARTICLE_TYPES.register("antzilla_hot_puff", () -> new SimpleParticleType(true) {});
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANTZILLA_SMOKE_PUFF = PARTICLE_TYPES.register("antzilla_smoke_puff", () -> new SimpleParticleType(true) {});
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPIRACLE_FOG = PARTICLE_TYPES.register("spiracle_fog", () -> new SimpleParticleType(true) {});

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<TruffledLoamFeature>> TRUFFLED_LOAM_FEATURE = FEATURES.register("truffled_loam", () -> TruffledLoamFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<PrimordialBorderBlendFeature>> PRIMORDIAL_BORDER_BLEND = FEATURES.register("primordial_border_blend", () -> PrimordialBorderBlendFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CranberryTreeFeature>> CRANBERRY_TREE_FEATURE = FEATURES.register("cranberry_tree", () -> CranberryTreeFeature.CODEC);
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<CranberryGroveFeature>> CRANBERRY_GROVE_FEATURE = FEATURES.register("cranberry_grove", () -> CranberryGroveFeature.CODEC);}
