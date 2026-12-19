package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.content.client.renderer.BroodWombRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenHeadRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenFireballRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenMarksRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenJawsRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenBeamRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenTearRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenShellRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenRenderer;
import com.craisinlord.antarchy.content.client.particle.AntzillaPuffParticle;
import com.craisinlord.antarchy.content.client.particle.HypnoticGasParticle;
import com.craisinlord.antarchy.content.client.renderer.AntzillaCarcassRenderer;
import com.craisinlord.antarchy.content.client.renderer.RisingGrowthRenderer;
import com.craisinlord.antarchy.content.client.renderer.HerculesRockRenderer;
import com.craisinlord.antarchy.content.client.renderer.AntzillaMissileRenderer;
import com.craisinlord.antarchy.content.client.renderer.AntzillaRenderer;
import com.craisinlord.antarchy.content.client.renderer.RoyalStrikeRenderer;
import com.craisinlord.antarchy.content.client.vfx.VfxEmitter;
import com.craisinlord.antarchy.content.client.BossThemeHandler;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.BluestoneWireBlock;
import com.craisinlord.antarchy.content.block.RockiteTint;
import com.craisinlord.antarchy.content.client.AntTransitClientState;
import com.craisinlord.antarchy.content.client.AntarchyArchivePreviews;
import com.craisinlord.antarchy.content.client.AntzillaScreenEffects;
import com.craisinlord.antarchy.content.client.BigBerthaClientHandler;
import com.craisinlord.antarchy.content.client.BrutalflyElytraClientHandler;
import com.craisinlord.antarchy.content.client.BrutalflyElytraHudRenderer;
import com.craisinlord.antarchy.content.client.DiamondMinecartClientHandler;
import com.craisinlord.antarchy.content.client.DorrieJumpClientHandler;
import com.craisinlord.antarchy.content.client.DorrieJumpHudRenderer;
import com.craisinlord.antarchy.content.client.DreadClientHandler;
import com.craisinlord.antarchy.content.client.DreadHudRenderer;
import com.craisinlord.antarchy.content.client.ElythiaEchoes;
import com.craisinlord.antarchy.content.client.ElythiaEventClient;
import com.craisinlord.antarchy.content.client.ElythiaFireflyManager;
import com.craisinlord.antarchy.content.client.EyeOfStormClientHandler;
import com.craisinlord.antarchy.content.client.FlytrapGooHudRenderer;
import com.craisinlord.antarchy.content.client.GiantFryingPanClientHandler;
import com.craisinlord.antarchy.content.client.GlimmeringHudRenderer;
import com.craisinlord.antarchy.content.client.GoopedHudRenderer;
import com.craisinlord.antarchy.content.client.InkedHudRenderer;
import com.craisinlord.antarchy.content.client.HerculesBeetleChargeHudRenderer;
import com.craisinlord.antarchy.content.client.HerculesBeetleClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleImpactShakeClientState;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.client.hive.FissionHeartPulse;
import com.craisinlord.antarchy.content.client.hive.HiveOfferingRenderer;
import com.craisinlord.antarchy.content.client.hive.HiveRenderer;
import com.craisinlord.antarchy.content.client.HordeHudRenderer;
import com.craisinlord.antarchy.content.client.LucidSoundHandler;
import com.craisinlord.antarchy.content.client.MogglesClientRenderer;
import com.craisinlord.antarchy.content.client.FrightWingSounds;
import com.craisinlord.antarchy.content.client.MantisWingSounds;
import com.craisinlord.antarchy.content.client.ParalyzedHudRenderer;
import com.craisinlord.antarchy.content.client.PortalGunCrosshairRenderer;
import com.craisinlord.antarchy.content.client.QueenCageClient;
import com.craisinlord.antarchy.content.client.QueenCageSheets;
import com.craisinlord.antarchy.content.client.AntSwarmClientHandler;
import com.craisinlord.antarchy.content.client.RoyalKneelClientHandler;
import com.craisinlord.antarchy.content.client.RoyalInversionClientHandler;
import com.craisinlord.antarchy.content.client.RoyalMountClientHandler;
import com.craisinlord.antarchy.content.client.SizeRaySoundHandler;
import com.craisinlord.antarchy.content.client.SpringyBootsClientHandler;
import com.craisinlord.antarchy.content.client.SpringyBootsHudRenderer;
import com.craisinlord.antarchy.content.client.StinkySoundHandler;
import com.craisinlord.antarchy.content.client.TearIdleSoundHandler;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.client.ThrowbackClientState;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.content.client.TigerEyeClientHooks;
import com.craisinlord.antarchy.content.client.particle.*;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserEruptionParticle;
import com.craisinlord.antarchy.content.client.renderer.*;
import com.craisinlord.antarchy.content.client.renderer.AntiwaterFluidRenderer;
import com.craisinlord.antarchy.content.client.renderer.EmptyShellRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingHeadRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingBannerRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingBeamRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingCloudRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingHazardRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingShotRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingSpikeRenderer;
import com.craisinlord.antarchy.content.client.renderer.StatueGeckoPoses;
import com.craisinlord.antarchy.content.client.renderer.StatueItemRenderer;
import com.craisinlord.antarchy.content.client.renderer.StatueRenderer;
import com.craisinlord.antarchy.content.client.renderer.UnderVaultRenderer;
import com.craisinlord.antarchy.content.client.renderer.VenomGlobRenderer;
import com.craisinlord.antarchy.content.client.renderer.glimmer.GlimmerRenderer;
import com.craisinlord.antarchy.content.client.screen.DorrieInventoryScreen;
import com.craisinlord.antarchy.content.client.screen.GiantFryingPanScreen;
import com.craisinlord.antarchy.content.item.AnvilCannonItem;
import com.craisinlord.antarchy.content.item.BigBerthaItem;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricBlocks;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricEntities;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricMisc;
import com.craisinlord.antarchy.mixins.client.SpecialModelRenderersAccessor;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.GeoEntityRenderer;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;

public final class AntarchyFabricClientBootstrap {
    private AntarchyFabricClientBootstrap() {
    }

    public static void register() {
        AntarchyArchivePreviews.register();
        AntarchyKeyBindings.register();
        MenuScreens.register(AntarchyFabricMisc.DORRIE_INVENTORY_MENU.get(), DorrieInventoryScreen::new);
        MenuScreens.register(AntarchyFabricMisc.GIANT_FRYING_PAN_MENU.get(), GiantFryingPanScreen::new);
        registerRenderers();
        registerEntityLayers();
        registerColors();
        registerParticles();
        registerFluids();
        registerItemProperties();
        registerClientCallbacks();
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            if (context.poseStack() != null) {
                Minecraft minecraft = Minecraft.getInstance();
                RoyalStrikeRenderer.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                KrakenMarkSheets.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            }
        });
        LevelRenderEvents.AFTER_TRANSLUCENT_TERRAIN.register(context -> {
            if (context.poseStack() != null) {
                Minecraft minecraft = Minecraft.getInstance();
                AntTransitGroundRenderer.render(context.submitNodeCollector(), context.poseStack(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                ElythiaEchoes.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                ThoraxisRainRenderer.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                ThoraxisBubbleSheets.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                QueenCageSheets.render(context.poseStack(), context.submitNodeCollector(),
                        context.levelState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    private static void registerRenderers() {
        BlockEntityRendererRegistry.register((BlockEntityType) AntarchyFabricBlocks.BROOD_WOMB_BLOCK_ENTITY.get(), (BlockEntityRendererProvider) BroodWombRenderer::new);
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.DREAM_CAMPFIRE_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) CampfireRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.SEASHELL_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) SeashellRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.LUCID_ANCHOR_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) LucidAnchorBlockEntityRenderer::new
        );
        StatueGeckoPoses.bind();
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.STATUE_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) StatueRenderer::new
        );
        SpecialModelRenderersAccessor.antarchy$idMapper().put(
                StatueItemRenderer.Unbaked.ID,
                StatueItemRenderer.Unbaked.MAP_CODEC
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.CRITTER_CAGE_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) CritterCageRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.CRYSTALLIZED_AMBER_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) CrystallizedAmberRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.UNDERTRIAL_SPAWNER_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) UndertrialSpawnerRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.UNDERVAULT_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) UnderVaultRenderer::new
        );

        EntityRendererRegistry.register(AntarchyFabricEntities.EASTER_BUNNY.get(), context -> withTemporalGeoLayer(new EasterBunnyRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.FLYING_SQUIRREL.get(), context -> withTemporalGeoLayer(new FlyingSquirrelRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.CATERPILLAR.get(), context -> withTemporalGeoLayer(new CaterpillarRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BUTTERFLY.get(), context -> withTemporalGeoLayer(new ButterflyRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.REVERIE.get(), context -> withTemporalGeoLayer(new ReverieRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BRUTALFLY.get(), context -> withTemporalGeoLayer(new BrutalflyRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.CATERKILLER.get(), context -> withTemporalGeoLayer(new CaterkillerRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA.get(), AntzillaRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_MISSILE.get(), AntzillaMissileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.HERCULES_ROCK.get(), HerculesRockRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ALPHA_MANTIS_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.WORM_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_HIVE.get(), HiveRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.HIVE_OFFERING.get(), HiveOfferingRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_RIB.get(), RisingGrowthRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_CARCASS.get(), AntzillaCarcassRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANT_SWARM.get(), AntWaveRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANT_BRIDGE.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.RED_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BROWN_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.RAINBOW_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MOLEWORM.get(), context -> withTemporalGeoLayer(new MolewormRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.WORM.get(), context -> withTemporalGeoLayer(new BurrowingWormRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MANTIS.get(), context -> withTemporalGeoLayer(new MantisRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ALPHA_MANTIS.get(), context -> withTemporalGeoLayer(new AlphaMantisRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MOLEVORE.get(), context -> withTemporalGeoLayer(new MolevoreRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.FLYTRAP.get(), context -> withTemporalGeoLayer(new FlytrapRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.OURANWOOD_BOAT_ENTITY.get(), context -> new OuranwoodBoatRenderer<>(context, Antarchy.id("textures/entity/boat/ouranwood.png"), false));
        EntityRendererRegistry.register(AntarchyFabricEntities.OURANWOOD_CHEST_BOAT_ENTITY.get(), context -> new OuranwoodBoatRenderer<>(context, Antarchy.id("textures/entity/chest_boat/ouranwood.png"), true));
        EntityRendererRegistry.register(AntarchyFabricEntities.PEACH_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/boat/peach.png"), false));
        EntityRendererRegistry.register(AntarchyFabricEntities.PEACH_CHEST_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/chest_boat/peach.png"), true));
        EntityRendererRegistry.register(AntarchyFabricEntities.NADIR_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/boat/nadir.png"), false));
        EntityRendererRegistry.register(AntarchyFabricEntities.NADIR_CHEST_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/chest_boat/nadir.png"), true));
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/boat/royal.png"), false));
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_CHEST_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/chest_boat/royal.png"), true));
        EntityRendererRegistry.register(AntarchyFabricEntities.TRUFFALO_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/boat/truffalo.png"), false));
        EntityRendererRegistry.register(AntarchyFabricEntities.TRUFFALO_CHEST_BOAT_ENTITY.get(), context -> new PeachBoatRenderer<>(context, Antarchy.id("textures/entity/chest_boat/truffalo.png"), true));
        EntityRendererRegistry.register(AntarchyFabricEntities.APPLE_COW.get(), context -> withTemporalGeoLayer(new AppleCowRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.GOLDEN_APPLE_COW.get(), context -> withTemporalGeoLayer(new AppleCowRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ENCHANTED_GOLDEN_APPLE_COW.get(), context -> withTemporalGeoLayer(new AppleCowRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.DIAMOND_MINECART.get(), DiamondMinecartRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.DR_TRAYAURUS.get(), context -> new DrTrayaurusRenderer(context, Antarchy.id("textures/entity/dr_trayaurus.png")));
        EntityRendererRegistry.register(AntarchyFabricEntities.STRATOSHARK.get(), context -> withTemporalGeoLayer(new StratosharkRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKEN.get(), context -> withTemporalGeoLayer(new KrakenRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.TENTACLE.get(), TentacleRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKENS_GRASP_TRIDENT.get(), KrakensGraspThrownTridentRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.MISSILE_SQUID.get(), context -> withTemporalGeoLayer(new MissileSquidRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKEN_LIMB.get(), KrakenLimbRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKEN_MISSILE.get(), KrakenMissileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKEN_BOMB.get(), KrakenBombRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KRAKEN_CONDUIT.get(), KrakenConduitRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.OCTOPUS_BOMB.get(), context -> withTemporalGeoLayer(new OctopusBombRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.NIGHTMARE.get(), context -> withTemporalGeoLayer(new NightmareRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.NIGHTMARE_PORTAL.get(), NightmarePortalRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.DIMENSIONAL_TEAR.get(), DimensionalTearRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.PORTAL_GUN_PORTAL.get(), PortalGunPortalRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.HOVERBOARD.get(), HoverboardRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.PORTAL_GUN_PROJECTILE.get(), PortalGunProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.LUCID.get(), context -> withTemporalGeoLayer(new LucidRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.VORTEX.get(), context -> withTemporalGeoLayer(new VortexRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BED_BUG.get(), context -> withTemporalGeoLayer(new BedBugRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.WASP.get(), context -> withTemporalGeoLayer(new WaspRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BOMBER.get(), context -> withTemporalGeoLayer(new BomberRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BASILISK.get(), context -> withTemporalGeoLayer(new BasiliskRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SHRINK_RAY_PROJECTILE.get(), SizeRayProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.GROWTH_RAY_PROJECTILE.get(), SizeRayProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.LUCID_BOLT.get(), LucidBoltRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.LUCID_PEARL_PROJECTILE.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.VORTEX_CHARGE_PROJECTILE.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.WIND_VORTEX.get(), WindVortexRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_BLACK_HOLE.get(), RoyalBlackHoleRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_ASSAILANT_BLACK_HOLE.get(), RoyalAssailantBlackHoleRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.CRITTER_CAGE_PROJECTILE.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.LAUNCHED_ANVIL.get(), LaunchedAnvilRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.WORM_HOOK_PROJECTILE.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.HUSH_PROJECTILE.get(), HushProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.BRUTALFLY_ORB.get(), BrutalflyOrbRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.UPWARD_FALLING_BLOCK.get(), UpwardFallingBlockRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.SCORPION.get(), context -> withTemporalGeoLayer(new ScorpionRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION.get(), context -> withTemporalGeoLayer(new EmperorScorpionRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.TORETERROR.get(), context -> withTemporalGeoLayer(new ToreterrorRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.WATER_BOMB.get(), WaterBombRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.CHEEP.get(), context -> withTemporalGeoLayer(new CheepRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.DORRIE.get(), context -> withTemporalGeoLayer(new DorrieRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.OURANWOOD_DEER.get(), context -> withTemporalGeoLayer(new OuranwoodDeerRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.GLIMMER.get(), context -> withTemporalGeoLayer(new GlimmerRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ELKA.get(), context -> withTemporalGeoLayer(new ElkaRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ROLLY_POLLY.get(), context -> withTemporalGeoLayer(new RollyPollyRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.TERMITE.get(), context -> withTemporalGeoLayer(new TermiteRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.CRAWLING_BLIGHT.get(), context -> withTemporalGeoLayer(new CrawlingBlightRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SKULKING_FRIGHT.get(), context -> withTemporalGeoLayer(new SkulkingFrightRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MANTICORE.get(), context -> withTemporalGeoLayer(new ManticoreRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.HERCULES_BEETLE.get(), context -> withTemporalGeoLayer(new HerculesBeetleRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.PRINCE.get(), RoyalMountRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.PRINCESS.get(), RoyalMountRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING.get(), KingRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_CLAW.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_VENOM.get(), VenomGlobRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_SHELL.get(), EmptyShellRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_HEAD.get(), KingHeadRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_SPIKE.get(), KingSpikeRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_SHOT.get(), KingShotRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_BEAM.get(), KingBeamRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_HAZARD.get(), KingHazardRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_BANNER.get(), KingBannerRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_CLOUD.get(), KingCloudRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN.get(), QueenRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_SHELL.get(), QueenShellRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_TEAR.get(), QueenTearRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_BEAM.get(), QueenBeamRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_JAWS.get(), QueenJawsRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_MARKS.get(), QueenMarksRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_FIREBALL.get(), QueenFireballRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_HEAD.get(), QueenHeadRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_BOLT.get(), RoyalBoltRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_ICE_SPIKE.get(), RoyalIceSpikeRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.JERRY.get(), context -> withTemporalGeoLayer(new JerryRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPRINGBUG.get(), context -> withTemporalGeoLayer(new SpringbugRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPIT_BUG.get(), context -> withTemporalGeoLayer(new SpitBugRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPIT_BUG_PROJECTILE.get(), SpitBugProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.STINK_BUG.get(), StinkBugRenderer::new);

        ModelLayerRegistry.registerModelLayer(OuranwoodBoatRenderer.boatLayer(), BoatModel::createBoatModel);
        ModelLayerRegistry.registerModelLayer(OuranwoodBoatRenderer.chestBoatLayer(), BoatModel::createChestBoatModel);
        ModelLayerRegistry.registerModelLayer(PeachBoatRenderer.boatLayer(), BoatModel::createBoatModel);
        ModelLayerRegistry.registerModelLayer(PeachBoatRenderer.chestBoatLayer(), BoatModel::createChestBoatModel);
    }

    private static <T extends Entity & GeoAnimatable, S extends EntityRenderState, R extends GeoEntityRenderer<T, S>> R withTemporalGeoLayer(R renderer) {
        renderer.withRenderLayer(new TemporalContractionGeoLayer<>(renderer));
        return renderer;
    }

    private static void registerColors() {
        BlockColorRegistry.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return bluestoneWireColor(state.getValue(BluestoneWireBlock.POWER));
            }

            @Override
            public Set<Property<?>> relevantProperties() {
                return Set.of(BluestoneWireBlock.POWER);
            }
        }), AntarchyFabricBlocks.BLUESTONE_WIRE.get());
        BlockColorRegistry.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return FoliageColor.FOLIAGE_DEFAULT;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return BiomeColors.getAverageFoliageColor(level, pos);
            }
        }), AntarchyFabricBlocks.OURANWOOD_LEAVES.get());
        BlockColorRegistry.register(List.of(BlockTintSources.constant(0xFF4A0000)), AntarchyFabricBlocks.ANTIWATER_BLOCK.get());
        BlockColorRegistry.register(List.of(BlockTintSources.grass()), AntarchyFabricBlocks.SPIDER_LILY.get());
        BlockColorRegistry.register(List.of(BlockTintSources.grass()), AntarchyFabricBlocks.POTTED_SPIDER_LILY.get());
        BlockColorRegistry.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return RockiteTint.DEFAULT_COLOR;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return RockiteTint.color(pos.getY());
            }
        }), RockiteTint.blocks());
        ItemTintSources.ID_MAPPER.put(Antarchy.id("critter_cage"), CritterCageTintSource.MAP_CODEC);
    }

    private static void registerFluids() {
        FluidRenderingRegistry.register(
                AntarchyFabricMisc.BILE.get(),
                AntarchyFabricMisc.FLOWING_BILE.get(),
                translucentFluidModel(
                        Antarchy.id("block/bile/bile_still"),
                        Antarchy.id("block/bile/bile_flowing"),
                        Identifier.withDefaultNamespace("block/water_overlay"),
                        null
                )
        );

        FluidRenderingRegistry.register(
                AntarchyFabricMisc.ICHOR.get(),
                AntarchyFabricMisc.FLOWING_ICHOR.get(),
                translucentFluidModel(
                        Antarchy.id("block/ichor/ichor_still"),
                        Antarchy.id("block/ichor/ichor_flowing"),
                        Identifier.withDefaultNamespace("block/water_overlay"),
                        null
                )
        );

        FluidRenderingRegistry.register(
                AntarchyFabricMisc.ANTIWATER.get(),
                AntarchyFabricMisc.FLOWING_ANTIWATER.get(),
                translucentFluidModel(
                        Identifier.withDefaultNamespace("block/water_still"),
                        Identifier.withDefaultNamespace("block/water_flow"),
                        Identifier.withDefaultNamespace("block/water_overlay"),
                        BlockTintSources.constant(0xFFFF1A1A)
                ),
                new FluidRenderHandler() {
                    @Override
                    public void renderFluid(FluidRenderer fluidRenderer, BlockPos pos, BlockAndTintGetter world, FluidRenderer.Output output, BlockState blockState, FluidState fluidState) {
                        FluidModel model = fluidRenderer.fluidModels.get(fluidState);
                        int color = model.tintSource() != null ? model.tintSource().colorInWorld(blockState, world, pos) : -1;
                        AntiwaterFluidRenderer.render(
                                world,
                                pos,
                                output.getBuilder(model.layer()),
                                blockState,
                                fluidState,
                                model.stillMaterial().sprite(),
                                model.flowingMaterial().sprite(),
                                model.overlayMaterial() != null ? model.overlayMaterial().sprite() : null,
                                color
                        );
                    }
                }
        );

        FluidRenderingRegistry.register(
                AntarchyFabricMisc.LUMEN.get(),
                AntarchyFabricMisc.FLOWING_LUMEN.get(),
                translucentFluidModel(
                        Antarchy.id("block/lumen_still"),
                        Antarchy.id("block/lumen_flow"),
                        Identifier.withDefaultNamespace("block/water_overlay"),
                        null
                )
        );
    }

    private static FluidModel.Unbaked translucentFluidModel(Identifier still, Identifier flowing, Identifier overlay, BlockTintSource tint) {
        return new FluidModel.Unbaked(new Material(still, true), new Material(flowing, true), new Material(overlay, true), tint);
    }

    private static void registerParticles() {
        ParticleProviderRegistry registry = ParticleProviderRegistry.getInstance();
        registry.register(AntarchyFabricMisc.DREAM_FIRE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.WIND_LINE.get(), WindLineParticle.Provider::new);
        registry.register(AntarchyFabricMisc.REMEMBRANCE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.REMEMBRANCE_MOTE.get(), RemembranceMoteParticle.Provider::new);
        registry.register(AntarchyFabricMisc.LUMEN_DRIP.get(), LumenDripParticle.Provider::new);
        registry.register(AntarchyFabricMisc.NIGHTMARE_FIRE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.STINKY_GAS.get(), HypnoticGasParticle.Provider::new);
        registry.register(AntarchyFabricMisc.STINKY_FLY.get(), FireflyParticle.Provider::new);
        registry.register(AntarchyFabricMisc.KRAKEN_INK.get(), KrakenInkCloudParticle.Provider::new);
        registry.register(AntarchyFabricMisc.ANTZILLA_ACID_PUFF.get(), AntzillaPuffParticle::acid);
        registry.register(AntarchyFabricMisc.ANTZILLA_HOT_PUFF.get(), AntzillaPuffParticle::hot);
        registry.register(AntarchyFabricMisc.ANTZILLA_SMOKE_PUFF.get(), AntzillaPuffParticle::smoke);
        registry.register(AntarchyFabricMisc.SPIRACLE_FOG.get(), HypnoticGasParticle.Provider::new);
        registry.register(AntarchyFabricMisc.PEACH_LEAVES_PARTICLE.get(), PeachLeavesParticle.Provider::new);
        registry.register(AntarchyFabricMisc.BUG_SPRAY_PARTICLE.get(), BugSprayParticle.Provider::new);
        registry.register(AntarchyFabricMisc.LOTUS_POLLEN.get(), LotusPollenParticle.Provider::new);
        registry.register(AntarchyFabricMisc.HYPNOTIC_GAS.get(), HypnoticGasParticle.Provider::new);
        registry.register(AntarchyFabricMisc.HYPNOTIC_GAS_DOWN.get(), sprites -> new HypnoticGasParticle.Provider(sprites, true));
        registry.register(AntarchyFabricMisc.HYPNOTIC_GAS_CLOUD.get(), new HypnoticGasCloudParticle.Provider());
        registry.register(AntarchyFabricMisc.HYPNOTIC_GAS_CLOUD_DOWN.get(), new HypnoticGasCloudParticle.Provider(true));
        registry.register(AntarchyFabricMisc.INVERTED_GEYSER_BASE.get(), InvertedGeyserBaseParticle.Provider::new);
        registry.register(AntarchyFabricMisc.INVERTED_GEYSER_PLUME.get(), InvertedGeyserPlumeParticle.Provider::new);
        registry.register(AntarchyFabricMisc.INVERTED_GEYSER_POOF.get(), InvertedGeyserBaseParticle.Provider::new);
        registry.register(AntarchyFabricMisc.INVERTED_GEYSER_ERUPTION.get(), new InvertedGeyserEruptionParticle.Provider());
        registry.register(AntarchyFabricMisc.FIREFLY.get(), FireflyParticle.Provider::new);
        registry.register(AntarchyFabricMisc.GROUND_MIST.get(), GroundMistParticle.Provider::new);
        registry.register(AntarchyFabricMisc.TEMPORAL_GLINT_SLOW.get(), TemporalGlintParticle::slow);
        registry.register(AntarchyFabricMisc.TEMPORAL_GLINT_FAST.get(), TemporalGlintParticle::fast);
        registry.register(AntarchyFabricMisc.ORANGE_ASH.get(), OrangeAshParticle.Provider::new);
        registry.register(AntarchyFabricMisc.LUCID_BOLT_IMPACT_SMALL.get(), LucidBoltImpactParticle.SmallProvider::new);
        registry.register(AntarchyFabricMisc.LUCID_BOLT_IMPACT_LARGE.get(), LucidBoltImpactParticle.LargeProvider::new);
        registry.register(AntarchyFabricMisc.UNDERTRIAL_SPAWNER_DETECTION.get(), UndertrialParticle.DetectionProvider::new);
        registry.register(AntarchyFabricMisc.UNDERTRIAL_OMEN.get(), UndertrialParticle.OmenProvider::new);
        registry.register(AntarchyFabricMisc.UNDERVAULT_CONNECTION.get(), UndertrialParticle.OmenProvider::new);
        registry.register(AntarchyFabricMisc.VFX.get(), VfxEmitter.Provider::new);
    }

    private static void registerItemProperties() {
        RangeSelectItemModelProperties.ID_MAPPER.put(Antarchy.id("critter_cage_state"), CritterCageStateProperty.MAP_CODEC);
        RangeSelectItemModelProperties.ID_MAPPER.put(Antarchy.id("snout_compass_angle"), SnoutCompassAngleProperty.MAP_CODEC);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerEntityLayers() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, registrationHelper, context) -> {
            RenderLayerParent parent = (RenderLayerParent) renderer;
            if (entityType == EntityTypes.PLAYER) {
                if (renderer instanceof AvatarRenderer<?> playerRenderer) {
                    RenderLayerParent playerParent = (RenderLayerParent) playerRenderer;
                    registrationHelper.register((RenderLayer) new ParalyzedStonePlayerLayer(playerParent));
                    registrationHelper.register((RenderLayer) new TigerEyeCamouflagePlayerLayer(playerParent));
                    registrationHelper.register((RenderLayer) new GoopedLivingLayer(playerParent));
                    registrationHelper.register((RenderLayer) new LumenSoakedLivingLayer(playerParent));
                    registrationHelper.register((RenderLayer) new GlimmeringLivingLayer(playerParent));
                    registrationHelper.register((RenderLayer) new RoyalIndicatorLivingLayer(playerParent));
                    registrationHelper.register((RenderLayer) new TemporalContractionAvatarLayer(playerParent));
                    registrationHelper.register((RenderLayer) new BrutalflyElytraLayer(playerParent));
                    registrationHelper.register((RenderLayer) new ManticoreWingsLayer(playerParent));
                    registrationHelper.register((RenderLayer) new FallenKingCrownLayer(playerParent, context.getBlockModelResolver()));
                    registrationHelper.register((RenderLayer) AntzillaArmorGlowLayer.humanoid(playerParent, Minecraft.getInstance().getEntityModels()));
                }
                return;
            }
            if (entityType == EntityTypes.ARMOR_STAND && renderer instanceof ArmorStandRenderer armorStandRenderer) {
                registrationHelper.register(new FallenKingCrownArmorStandLayer(armorStandRenderer, context.getBlockModelResolver()));
                registrationHelper.register(AntzillaArmorGlowLayer.armorStand(armorStandRenderer, Minecraft.getInstance().getEntityModels()));
                return;
            }
            if (GeoEntityRenderer.class.isAssignableFrom(renderer.getClass())) {
                GeoEntityRenderer geoRenderer = (GeoEntityRenderer) (Object) renderer;
                geoRenderer.withRenderLayer(new ParalyzedStoneGeoLayer(geoRenderer));
                geoRenderer.withRenderLayer(new GoopedGeoLayer(geoRenderer));
                geoRenderer.withRenderLayer(new LumenSoakedGeoLayer(geoRenderer));
                geoRenderer.withRenderLayer(new RoyalIndicatorGeoLayer(geoRenderer));
                return;
            }
            registrationHelper.register((RenderLayer) new ParalyzedStoneLivingLayer(parent));
            registrationHelper.register((RenderLayer) new GoopedLivingLayer(parent));
            registrationHelper.register((RenderLayer) new LumenSoakedLivingLayer(parent));
            registrationHelper.register((RenderLayer) new GlimmeringLivingLayer(parent));
            registrationHelper.register((RenderLayer) new RoyalIndicatorLivingLayer(parent));
            registrationHelper.register((RenderLayer) new TemporalContractionAfterimageLayer(parent));
            if (renderer.getModel() instanceof HumanoidModel) {
                registrationHelper.register((RenderLayer) AntzillaArmorGlowLayer.humanoid(parent, Minecraft.getInstance().getEntityModels()));
            }
        });
    }

    private static void registerClientCallbacks() {
        TigerEyeClientHooks.setCamouflageKeyTextSupplier(() -> AntarchyKeyBindings.TIGERS_EYE_CAMOUFLAGE.getTranslatedKeyMessage());
        AntzillaArmorItem.setWaveKeyName(() -> AntarchyKeyBindings.ANT_WAVE.getTranslatedKeyMessage());
        AntzillaArmorItem.setViewer(() -> Minecraft.getInstance().player);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            QueenCageClient.tick();
            AntTransitClientState.tick();
            PrimordialGrassRenderer.tick(client);
            ElythiaEchoes.tick();
            ThrowbackClientState.tick();
            HerculesBeetleImpactShakeClientState.tick();
            HordeClientState.tick();
            FissionHeartPulse.tick();
            ElythiaEventClient.tick();
            ThoraxisEventClient.tick();
            if (client.player != null) {
                ParalyzedClientHandler.clampPlayerInput(client.player);
                BigBerthaItem.clientTick(client.player);
                AnvilCannonItem.clientTick(client.player);
            }
            BrutalflyElytraClientHandler.tick();
            BossThemeHandler.tick();
            SpringyBootsClientHandler.tick();
            DiamondMinecartClientHandler.tick();
            ParalyzedClientHandler.tick();
            DreadClientHandler.tick();
            TigerEyeCamouflageClientHandler.tick();
            RoyalInversionClientHandler.tick();
            RoyalKneelClientHandler.tick();
            AntSwarmClientHandler.tick();
            BloodCrystalKatanaTrailHandler.tick();
            ScorpionWhipTetherRenderHandler.tick();
            WormHookTetherRenderHandler.tick();
            DorrieJumpClientHandler.tick();
            HerculesBeetleClientHandler.tick();
            RoyalMountClientHandler.tick();
            GiantFryingPanClientHandler.tick();
            SizeRaySoundHandler.tick(client);
        });

        ClientTickEvents.END_CLIENT_TICK.register(BigBerthaClientHandler::tick);
        GravityGunClientHandler.register();
        PortalGunClientHandler.register();
        ClientTickEvents.END_CLIENT_TICK.register(EyeOfStormClientHandler::tick);

        ClientTickEvents.END_CLIENT_TICK.register(ElythiaFireflyManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(MantisWingSounds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FrightWingSounds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LucidSoundHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TearIdleSoundHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(MogglesClientRenderer::tick);
        ClientTickEvents.END_CLIENT_TICK.register(StinkySoundHandler::tick);
        ReverieTrailHandler.register();
        HoverboardTrailHandler.register();
        HudElementRegistry.addLast(Antarchy.id("hud"), (guiGraphics, deltaTracker) -> {
            DreadHudRenderer.render(guiGraphics);
            HordeHudRenderer.render(guiGraphics);
            GoopedHudRenderer.render(guiGraphics);
            InkedHudRenderer.render(guiGraphics);
            GlimmeringHudRenderer.render(guiGraphics);
            ParalyzedHudRenderer.render(guiGraphics);
            if (!Minecraft.getInstance().gui.hud.isHidden()) {
                BrutalflyElytraHudRenderer.render(guiGraphics);
            }
            SpringyBootsHudRenderer.render(guiGraphics);
            FlytrapGooHudRenderer.render(guiGraphics);
            DorrieJumpHudRenderer.render(guiGraphics);
            HerculesBeetleChargeHudRenderer.render(guiGraphics);
            AntzillaScreenEffects.render(guiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false));
            PortalGunCrosshairRenderer.render(guiGraphics);
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            BloodCrystalKatanaTrailHandler.render(context);
            ScorpionWhipTetherRenderHandler.render(context);
            WormHookTetherRenderHandler.render(context);
        });
    }

    private static int bluestoneWireColor(int power) {
        float normalized = power / 15.0F;
        int red = (int) (6.0F + normalized * 54.0F);
        int green = (int) (22.0F + normalized * 132.0F);
        int blue = (int) (64.0F + normalized * 191.0F);
        return ARGB.color(255, red, green, blue);
    }
}
