package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.content.client.QueenCageRenderer;
import com.craisinlord.antarchy.content.client.QueenCageClient;
import com.craisinlord.antarchy.content.client.renderer.AntWaveRenderer;
import com.craisinlord.antarchy.content.client.renderer.CaterkillerRenderer;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.hive.FissionHeartPulse;
import com.craisinlord.antarchy.content.client.hive.HiveOfferingRenderer;
import com.craisinlord.antarchy.content.client.hive.HiveRenderer;
import com.craisinlord.antarchy.content.block.BluestoneWireBlock;
import com.craisinlord.antarchy.content.block.RockiteTint;
import com.craisinlord.antarchy.content.client.AntTransitClientState;
import com.craisinlord.antarchy.content.client.AntarchyArchivePreviews;
import com.craisinlord.antarchy.content.client.BigBerthaClientHandler;
import com.craisinlord.antarchy.content.client.BloodCrystalKatanaTrailHandler;
import com.craisinlord.antarchy.content.client.renderer.RoyalStrikeRenderer;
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
import com.craisinlord.antarchy.content.client.GravityGunClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleChargeHudRenderer;
import com.craisinlord.antarchy.content.client.BossThemeHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleImpactShakeClientState;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.client.HordeHudRenderer;
import com.craisinlord.antarchy.content.client.AntzillaScreenEffects;
import com.craisinlord.antarchy.content.client.LucidSoundHandler;
import com.craisinlord.antarchy.content.client.MogglesClientRenderer;
import com.craisinlord.antarchy.content.client.ParalyzedClientHandler;
import com.craisinlord.antarchy.content.client.ParalyzedHudRenderer;
import com.craisinlord.antarchy.content.client.PortalGunCrosshairRenderer;
import com.craisinlord.antarchy.content.client.ReverieTrailHandler;
import com.craisinlord.antarchy.content.client.AntSwarmClientHandler;
import com.craisinlord.antarchy.content.client.RoyalKneelClientHandler;
import com.craisinlord.antarchy.content.client.RoyalInversionClientHandler;
import com.craisinlord.antarchy.content.client.RoyalMountClientHandler;
import com.craisinlord.antarchy.content.client.ScorpionWhipTetherRenderHandler;
import com.craisinlord.antarchy.content.client.SizeRaySoundHandler;
import com.craisinlord.antarchy.content.client.SnoutCompassAngle;
import com.craisinlord.antarchy.content.client.SpringyBootsClientHandler;
import com.craisinlord.antarchy.content.client.SpringyBootsHudRenderer;
import com.craisinlord.antarchy.content.client.StinkySoundHandler;
import com.craisinlord.antarchy.content.client.FrightWingSounds;
import com.craisinlord.antarchy.content.client.MantisWingSounds;
import com.craisinlord.antarchy.content.client.TearIdleSoundHandler;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.client.ThrowbackClientState;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.content.client.TigerEyeClientHooks;
import com.craisinlord.antarchy.content.client.WormHookTetherRenderHandler;
import com.craisinlord.antarchy.content.client.particle.*;
import com.craisinlord.antarchy.content.client.vfx.VfxEmitter;
import com.craisinlord.antarchy.content.client.renderer.*;
import net.minecraft.client.renderer.entity.NoopRenderer;
import com.craisinlord.antarchy.content.client.renderer.AntiwaterFluidRenderer;
import com.craisinlord.antarchy.content.client.renderer.BroodWombRenderer;
import com.craisinlord.antarchy.content.client.renderer.CrystallizedAmberRenderer;
import com.craisinlord.antarchy.content.client.renderer.StatueGeckoPoses;
import com.craisinlord.antarchy.content.client.renderer.StatueItemRenderer;
import com.craisinlord.antarchy.content.client.renderer.StatueRenderer;
import com.craisinlord.antarchy.content.client.renderer.UnderVaultRenderer;
import com.craisinlord.antarchy.content.client.renderer.glimmer.GlimmerRenderer;
import com.craisinlord.antarchy.content.client.screen.DorrieInventoryScreen;
import com.craisinlord.antarchy.content.client.screen.GiantFryingPanScreen;
import com.craisinlord.antarchy.content.item.CritterCageItem;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricBlocks;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricEntities;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricItems;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricMisc;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.joml.Matrix4f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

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
        registerRenderLayers();
        registerItemProperties();
        registerClientCallbacks();
    }

    private static void registerRenderers() {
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
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.CRITTER_CAGE_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) CritterCageRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.CRYSTALLIZED_AMBER_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) CrystallizedAmberRenderer::new
        );
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.BROOD_WOMB_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) BroodWombRenderer::new
        );
        StatueGeckoPoses.bind();
        BlockEntityRendererRegistry.register(
                (BlockEntityType) AntarchyFabricBlocks.STATUE_BLOCK_ENTITY.get(),
                (BlockEntityRendererProvider) StatueRenderer::new
        );
        BuiltinItemRendererRegistry.INSTANCE.register(
                AntarchyFabricItems.STATUE.get(),
                StatueItemRenderer::render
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
        EntityRendererRegistry.register(AntarchyFabricEntities.RED_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.BROWN_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.RAINBOW_ANT.get(), context -> withTemporalGeoLayer(new AntRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MOLEWORM.get(), context -> withTemporalGeoLayer(new MolewormRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.WORM.get(), context -> withTemporalGeoLayer(new BurrowingWormRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MANTIS.get(), context -> withTemporalGeoLayer(new MantisRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.ALPHA_MANTIS.get(), context -> withTemporalGeoLayer(new AlphaMantisRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.MOLEVORE.get(), context -> withTemporalGeoLayer(new MolevoreStreakRenderer(context)));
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
        EntityRendererRegistry.register(AntarchyFabricEntities.CATERKILLER.get(), context -> withTemporalGeoLayer(new CaterkillerRenderer(context)));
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
        EntityRendererRegistry.register(AntarchyFabricEntities.HERCULES_ROCK.get(), HerculesRockRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ALPHA_MANTIS_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.WORM_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_CLAW.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_VENOM.get(), VenomGlobRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.EMPEROR_SCORPION_SHELL.get(), EmptyShellRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA.get(), AntzillaRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_MISSILE.get(), AntzillaMissileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_RIB.get(), RisingGrowthRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_HIVE.get(), HiveRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.HIVE_OFFERING.get(), HiveOfferingRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANTZILLA_CARCASS.get(), AntzillaCarcassRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANT_SWARM.get(), AntWaveRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ANT_BRIDGE.get(), NoopRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.PRINCE.get(), RoyalMountRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.PRINCESS.get(), RoyalMountRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING.get(), KingRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN.get(), QueenRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_SHELL.get(), QueenShellRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_TEAR.get(), QueenTearRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_BEAM.get(), QueenBeamRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_JAWS.get(), QueenJawsRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_MARKS.get(), QueenMarksRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_FIREBALL.get(), QueenFireballRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.QUEEN_HEAD.get(), QueenHeadRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_HEAD.get(), KingHeadRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_SPIKE.get(), KingSpikeRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_SHOT.get(), KingShotRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_BEAM.get(), KingBeamRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_HAZARD.get(), KingHazardRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_BANNER.get(), KingBannerRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.KING_CLOUD.get(), KingCloudRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_BOLT.get(), RoyalBoltRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.ROYAL_ICE_SPIKE.get(), RoyalIceSpikeRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.JERRY.get(), context -> withTemporalGeoLayer(new JerryRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPRINGBUG.get(), context -> withTemporalGeoLayer(new SpringbugRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPIT_BUG.get(), context -> withTemporalGeoLayer(new SpitBugRenderer(context)));
        EntityRendererRegistry.register(AntarchyFabricEntities.SPIT_BUG_PROJECTILE.get(), SpitBugProjectileRenderer::new);
        EntityRendererRegistry.register(AntarchyFabricEntities.STINK_BUG.get(), StinkBugRenderer::new);

        EntityModelLayerRegistry.registerModelLayer(OuranwoodBoatRenderer.boatLayer(), BoatModel::createBodyModel);
        EntityModelLayerRegistry.registerModelLayer(OuranwoodBoatRenderer.chestBoatLayer(), ChestBoatModel::createBodyModel);
        EntityModelLayerRegistry.registerModelLayer(PeachBoatRenderer.boatLayer(), BoatModel::createBodyModel);
        EntityModelLayerRegistry.registerModelLayer(PeachBoatRenderer.chestBoatLayer(), ChestBoatModel::createBodyModel);
    }

    private static <T extends Entity & GeoAnimatable, R extends GeoEntityRenderer<T>> R withTemporalGeoLayer(R renderer) {
        renderer.addRenderLayer(new TemporalContractionGeoLayer<>(renderer));
        return renderer;
    }

    private static void registerColors() {
        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 ? bluestoneWireColor(state.getValue(BluestoneWireBlock.POWER)) : -1,
                AntarchyFabricBlocks.BLUESTONE_WIRE.get()
        );
        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> RockiteTint.color(pos, tintIndex),
                RockiteTint.blocks()
        );
        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageFoliageColor(level, pos)
                        : FoliageColor.getDefaultColor(),
                AntarchyFabricBlocks.OURANWOOD_LEAVES.get()
        );
        ColorProviderRegistry.BLOCK.register((state, level, pos, tintIndex) -> 0xFF4A0000, AntarchyFabricBlocks.ANTIWATER_BLOCK.get());
        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos)
                        : GrassColor.getDefaultColor(),
                AntarchyFabricBlocks.SPIDER_LILY.get()
        );
        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos)
                        : GrassColor.getDefaultColor(),
                AntarchyFabricBlocks.POTTED_SPIDER_LILY.get()
        );
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> FoliageColor.getDefaultColor(), AntarchyFabricItems.OURANWOOD_LEAVES_ITEM.get());
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> tintIndex == 0 ? GrassColor.getDefaultColor() : -1,
                AntarchyFabricItems.SPIDER_LILY_ITEM.get()
        );
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> RockiteTint.itemColor(tintIndex),
                RockiteTint.blocks()
        );
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> {
                    if (!(stack.getItem() instanceof CritterCageItem cage)) {
                        return -1;
                    }
                    if (cage.getItemState(stack) != 2) {
                        return -1;
                    }
                    if (tintIndex == 1) {
                        return cage.getPrimaryColor(stack);
                    }
                    if (tintIndex == 2) {
                        return cage.getSecondaryColor(stack);
                    }
                    return -1;
                },
                AntarchyFabricItems.CRITTER_CAGE.get()
        );
    }

    private static void registerFluids() {
        FluidRenderHandlerRegistry.INSTANCE.register(
                AntarchyFabricMisc.BILE.get(),
                AntarchyFabricMisc.FLOWING_BILE.get(),
                new SimpleFluidRenderHandler(
                        Antarchy.id("block/bile/bile_still"),
                        Antarchy.id("block/bile/bile_flowing"),
                        ResourceLocation.withDefaultNamespace("block/water_overlay"),
                        0xFFFFFFFF
                )
        );

        FluidRenderHandlerRegistry.INSTANCE.register(
                AntarchyFabricMisc.ICHOR.get(),
                AntarchyFabricMisc.FLOWING_ICHOR.get(),
                new SimpleFluidRenderHandler(
                        Antarchy.id("block/ichor/ichor_still"),
                        Antarchy.id("block/ichor/ichor_flowing"),
                        ResourceLocation.withDefaultNamespace("block/water_overlay"),
                        0xFFFFFFFF
                )
        );

        FluidRenderHandlerRegistry.INSTANCE.register(
                AntarchyFabricMisc.ANTIWATER.get(),
                AntarchyFabricMisc.FLOWING_ANTIWATER.get(),
                new SimpleFluidRenderHandler(
                        ResourceLocation.withDefaultNamespace("block/water_still"),
                        ResourceLocation.withDefaultNamespace("block/water_flow"),
                        ResourceLocation.withDefaultNamespace("block/water_overlay"),
                        0xFFFF1A1A
                ) {
                    @Override
                    public void renderFluid(BlockPos pos, BlockAndTintGetter world, VertexConsumer vertexConsumer, BlockState blockState, FluidState fluidState) {
                        TextureAtlasSprite[] sprites = this.getFluidSprites(world, pos, fluidState);
                        AntiwaterFluidRenderer.render(
                                world,
                                pos,
                                vertexConsumer,
                                blockState,
                                fluidState,
                                sprites[0],
                                sprites[1],
                                sprites.length > 2 ? sprites[2] : null,
                                this.getFluidColor(world, pos, fluidState)
                        );
                    }
                }
        );

        FluidRenderHandlerRegistry.INSTANCE.register(
                AntarchyFabricMisc.LUMEN.get(),
                AntarchyFabricMisc.FLOWING_LUMEN.get(),
                new SimpleFluidRenderHandler(
                        Antarchy.id("block/lumen_still"),
                        Antarchy.id("block/lumen_flow"),
                        ResourceLocation.withDefaultNamespace("block/water_overlay"),
                        0xFFFFFFFF
                )
        );
    }

    private static void registerParticles() {
        ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
        registry.register(AntarchyFabricMisc.REMEMBRANCE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.REMEMBRANCE_MOTE.get(), RemembranceMoteParticle.Provider::new);
        registry.register(AntarchyFabricMisc.DREAM_FIRE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.NIGHTMARE_FIRE_FLAME.get(), DreamFlameParticle.Provider::new);
        registry.register(AntarchyFabricMisc.STINKY_GAS.get(), HypnoticGasParticle.Provider::new);
        registry.register(AntarchyFabricMisc.SPIRACLE_FOG.get(), HypnoticGasParticle.Provider::new);
        registry.register(AntarchyFabricMisc.STINKY_FLY.get(), FireflyParticle.Provider::new);
        registry.register(AntarchyFabricMisc.PEACH_LEAVES_PARTICLE.get(), PeachLeavesParticle.Provider::new);
        registry.register(AntarchyFabricMisc.BUG_SPRAY_PARTICLE.get(), BugSprayParticle.Provider::new);
        registry.register(AntarchyFabricMisc.LOTUS_POLLEN.get(), LotusPollenParticle.Provider::new);
        registry.register(AntarchyFabricMisc.TEMPORAL_GLINT_SLOW.get(), TemporalGlintParticle::slow);
        registry.register(AntarchyFabricMisc.TEMPORAL_GLINT_FAST.get(), TemporalGlintParticle::fast);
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
        registry.register(AntarchyFabricMisc.WIND_LINE.get(), WindLineParticle.Provider::new);
        registry.register(AntarchyFabricMisc.ORANGE_ASH.get(), OrangeAshParticle.Provider::new);
        registry.register(AntarchyFabricMisc.LUCID_BOLT_IMPACT_SMALL.get(), LucidBoltImpactParticle.SmallProvider::new);
        registry.register(AntarchyFabricMisc.LUCID_BOLT_IMPACT_LARGE.get(), LucidBoltImpactParticle.LargeProvider::new);
        registry.register(AntarchyFabricMisc.UNDERTRIAL_SPAWNER_DETECTION.get(), UndertrialParticle.DetectionProvider::new);
        registry.register(AntarchyFabricMisc.UNDERTRIAL_OMEN.get(), UndertrialParticle.OmenProvider::new);
        registry.register(AntarchyFabricMisc.UNDERVAULT_CONNECTION.get(), UndertrialParticle.OmenProvider::new);
        registry.register(AntarchyFabricMisc.LUMEN_DRIP.get(), LumenDripParticle.Provider::new);
        registry.register(AntarchyFabricMisc.ANTZILLA_ACID_PUFF.get(), AntzillaPuffParticle::acid);
        registry.register(AntarchyFabricMisc.ANTZILLA_HOT_PUFF.get(), AntzillaPuffParticle::hot);
        registry.register(AntarchyFabricMisc.ANTZILLA_SMOKE_PUFF.get(), AntzillaPuffParticle::smoke);
        registry.register(AntarchyFabricMisc.KRAKEN_INK.get(), KrakenInkCloudParticle.Provider::new);
        registry.register(AntarchyFabricMisc.VFX.get(), VfxEmitter.Provider::new);
    }

    private static void registerRenderLayers() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), RockiteTint.overlaidBlocks());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PRIMORDIAL_GRASS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_PRIMORDIAL_GRASS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIMETAL_RAIL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIMETAL_POWERED_RAIL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIMETAL_DETECTOR_RAIL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIMETAL_ACTIVATOR_RAIL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.OURANWOOD_LEAVES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.OURANWOOD_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.OURANWOOD_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.OURANWOOD_ACORN_BLOCK.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_OURANWOOD_ACORN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRANBERRY_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRANBERRY_LEAVES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRANBERRY_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRANBERRY_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PEACH_LEAVES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PEACH_HANGING_PEACH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PEACH_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PEACH_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PEACH_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_PEACH_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_VEIL.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_NADIR_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ROYAL_LEAVES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ROYAL_FLOWERING_LEAVES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ROYAL_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ROYAL_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ROYAL_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_ROYAL_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TRUFFALO_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TRUFFALO_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TRUFFALO_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_TRUFFALO_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DUPLICATOR_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ORANGE_MILKWEED.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.PINK_MILKWEED.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.GLIMMERING_REED.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.AMBER_LICHEN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.MUCUS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CREEPVINE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CAMELLIA.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SPIDER_LILY.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_SPIDER_LILY.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.LOTUS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_LOTUS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.GIANT_LILY_PAD.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.HUSHWEED.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRITTER_CAGE_BLOCK.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CRYSTALLIZED_AMBER.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.VILLI.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SEAL_GLASS.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.POTTED_GLOWCAP_MUSHROOM.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CORNEA_STALK.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CORN_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.WILD_CORN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.FALLEN_KING_CROWN_BLOCK.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIMETAL_SCAFFOLDING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.UMBRAL_MOSS_CARPET.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NYXITE_SPIKE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CHITIN_SPIKE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TYPHONITE_SPIKE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SPIRALING_VINES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.GOREVINE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.WHIRLFLOWER.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_FERN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.LARGE_NADIR_FERN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DUSKBELL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.NADIR_ROOTS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.VERDANT_ROOTS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.STAR_CORAL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.STAR_CORAL_FAN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.STAR_CORAL_WALL_FAN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DEAD_STAR_CORAL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DEAD_STAR_CORAL_FAN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DEAD_STAR_CORAL_WALL_FAN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SMALL_BLOOD_CRYSTAL_BUD.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.MEDIUM_BLOOD_CRYSTAL_BUD.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.LARGE_BLOOD_CRYSTAL_BUD.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BLOOD_CRYSTAL_CRYSTAL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.REMEMBRANCE_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.REMEMBRANCE_WALL_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_WALL_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_CEILING_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BLUESTONE_WIRE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BLUESTONE_REPEATER.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BLUESTONE_COMPARATOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BLUESTONE_TORCH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_LANTERN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_CAMPFIRE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_FIRE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.DREAM_CEILING_FIRE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ANTIWATER_BLOCK.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.LUMEN_BLOCK.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.ELYTHIA_PORTAL.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.THORAXIS_PORTAL.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.FLYTRAP_GOO_BLOCK.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.JELLIED_CRANBERRY_BLOCK.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.VORTEX_LENS.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.URANIUM_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TITANIUM_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.URANIUM_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TITANIUM_TRAPDOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.URANIUM_BARS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TITANIUM_BARS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.URANIUM_GRATE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.TITANIUM_GRATE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.CLOUD_BLOCK.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.LUCID_ANCHOR.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SPRINGBUG_EGG.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.SPIT_BUG_EGG.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.JERRY_EGG.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.BIOWART_TENDRILS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.HANGING_CREEPROOTS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.MOLTING_VINES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.GLOWCAP_MUSHROOM.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.UNDERTRIAL_SPAWNER.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(AntarchyFabricBlocks.UNDERVAULT.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putFluids(
                RenderType.translucent(),
                AntarchyFabricMisc.BILE.get(),
                AntarchyFabricMisc.FLOWING_BILE.get(),
                AntarchyFabricMisc.ICHOR.get(),
                AntarchyFabricMisc.FLOWING_ICHOR.get(),
                AntarchyFabricMisc.LUMEN.get(),
                AntarchyFabricMisc.FLOWING_LUMEN.get(),
                AntarchyFabricMisc.ANTIWATER.get(),
                AntarchyFabricMisc.FLOWING_ANTIWATER.get()
        );
    }

    private static void registerItemProperties() {
        ItemProperties.register(AntarchyFabricItems.FISSION_HEART.get(), FissionHeartPulse.STILL, (stack, level, entity, seed) -> FissionHeartPulse.still());
        ItemProperties.register(AntarchyFabricItems.SNOUT_COMPASS.get(),
                Antarchy.id("angle"),
                SnoutCompassAngle::angle);
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_BOW.get(),
                ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> entity == null || entity.getUseItem() != stack
                        ? 0.0F
                        : (stack.getItem().getUseDuration(stack, entity) - entity.getUseItemRemainingTicks()) / 20.0F
        );
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_BOW.get(),
                ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
        );
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_CROSSBOW.get(),
                ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> {
                    if (entity == null || CrossbowItem.isCharged(stack) || entity.getUseItem() != stack) {
                        return 0.0F;
                    }
                    float adjustedChargeDuration = Math.max(1.0F, stack.getItem().getUseDuration(stack, entity) - 3.0F);
                    return Mth.clamp((stack.getItem().getUseDuration(stack, entity) - entity.getUseItemRemainingTicks()) / adjustedChargeDuration, 0.0F, 1.0F);
                }
        );
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_CROSSBOW.get(),
                ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !CrossbowItem.isCharged(stack) ? 1.0F : 0.0F
        );
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_CROSSBOW.get(),
                ResourceLocation.withDefaultNamespace("charged"),
                (stack, level, entity, seed) -> CrossbowItem.isCharged(stack) ? 1.0F : 0.0F
        );
        ItemProperties.register(
                AntarchyFabricItems.ULTIMATE_CROSSBOW.get(),
                ResourceLocation.withDefaultNamespace("firework"),
                (stack, level, entity, seed) -> CrossbowItem.isCharged(stack) && ChargedProjectiles.of(stack).contains(Items.FIREWORK_ROCKET) ? 1.0F : 0.0F
        );
        ItemProperties.register(
                AntarchyFabricItems.CRITTER_CAGE.get(),
                Antarchy.id("critter_cage_state"),
                (stack, level, entity, seed) -> {
                    if (!(stack.getItem() instanceof CritterCageItem cage)) {
                        return 0.0F;
                    }
                    return cage.getItemState(stack);
                }
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerEntityLayers() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, registrationHelper, context) -> {
            if (entityType == EntityType.PLAYER) {
                if (renderer instanceof PlayerRenderer playerRenderer) {
                    registrationHelper.register(new ParalyzedStonePlayerLayer(playerRenderer));
                    registrationHelper.register(new TigerEyeCamouflagePlayerLayer(playerRenderer));
                    registrationHelper.register(new GoopedLivingLayer(playerRenderer));
                    registrationHelper.register(new GlimmeringLivingLayer(playerRenderer));
                    registrationHelper.register(new LumenSoakedLivingLayer(playerRenderer));
                    registrationHelper.register(new RoyalIndicatorLivingLayer<>(playerRenderer));
                    registrationHelper.register(new BrutalflyElytraLayer(playerRenderer));
                    registrationHelper.register(new ManticoreWingsLayer(playerRenderer));
                    registrationHelper.register(new FallenKingCrownLayer(playerRenderer));
                    registrationHelper.register(AntzillaArmorGlowLayer.humanoid(playerRenderer, context.getModelSet()));
                }
                return;
            }
            if (entityType == EntityType.ARMOR_STAND && renderer instanceof ArmorStandRenderer armorStandRenderer) {
                registrationHelper.register(new FallenKingCrownArmorStandLayer((RenderLayerParent) armorStandRenderer));
                registrationHelper.register(AntzillaArmorGlowLayer.armorStand((RenderLayerParent) armorStandRenderer, context.getModelSet()));
                return;
            }
            if (GeoEntityRenderer.class.isAssignableFrom(renderer.getClass())) {
                GeoEntityRenderer geoRenderer =
                        (GeoEntityRenderer) (Object) renderer;
                geoRenderer.addRenderLayer(new ParalyzedStoneGeoLayer(geoRenderer));
                geoRenderer.addRenderLayer(new GoopedGeoLayer(geoRenderer));
                geoRenderer.addRenderLayer(new LumenSoakedGeoLayer(geoRenderer));
                geoRenderer.addRenderLayer(new RoyalIndicatorGeoLayer<>(geoRenderer));
                return;
            }
            registrationHelper.register(new ParalyzedStoneLivingLayer(renderer));
            registrationHelper.register(new GoopedLivingLayer(renderer));
            registrationHelper.register(new GlimmeringLivingLayer(renderer));
            registrationHelper.register(new LumenSoakedLivingLayer(renderer));
            registrationHelper.register(new RoyalIndicatorLivingLayer<>(renderer));
            if (renderer.getModel() instanceof HumanoidModel) {
                registrationHelper.register(AntzillaArmorGlowLayer.humanoid((RenderLayerParent) renderer, context.getModelSet()));
            }
        });
    }

    private static void registerClientCallbacks() {
        TigerEyeClientHooks.setCamouflageKeyTextSupplier(() -> AntarchyKeyBindings.TIGERS_EYE_CAMOUFLAGE.getTranslatedKeyMessage());
        AntzillaArmorItem.setWaveKeyName(() -> AntarchyKeyBindings.ANT_WAVE.getTranslatedKeyMessage());
        AntzillaArmorItem.setViewer(() -> Minecraft.getInstance().player);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            HerculesBeetleImpactShakeClientState.tick();
            HordeClientState.tick();
            FissionHeartPulse.tick();
            ThrowbackClientState.tick();
            ElythiaEventClient.tick();
            ThoraxisEventClient.tick();
            ElythiaEchoes.tick();
            AntTransitClientState.tick();
            if (client.player != null) {
                ParalyzedClientHandler.clampInput(client.player, client.player.input);
            }
            BrutalflyElytraClientHandler.tick();
            SpringyBootsClientHandler.tick();
            DiamondMinecartClientHandler.tick();
            ParalyzedClientHandler.tick();
            DreadClientHandler.tick();
            TigerEyeCamouflageClientHandler.tick();
            RoyalInversionClientHandler.tick();
            AntSwarmClientHandler.tick();
            RoyalKneelClientHandler.tick();
            BloodCrystalKatanaTrailHandler.tick();
            ScorpionWhipTetherRenderHandler.tick();
            WormHookTetherRenderHandler.tick();
            DorrieJumpClientHandler.tick();
            HerculesBeetleClientHandler.tick();
            BossThemeHandler.tick();
            RoyalMountClientHandler.tick();
            GiantFryingPanClientHandler.tick();
            SizeRaySoundHandler.tick(client);
            PrimordialGrassRenderer.tick(client);
        });

        ClientTickEvents.END_CLIENT_TICK.register(BigBerthaClientHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> QueenCageClient.tick());
        ClientTickEvents.END_CLIENT_TICK.register(GravityGunClientHandler::tick);
        PortalGunClientHandler.register();
        ClientTickEvents.END_CLIENT_TICK.register(EyeOfStormClientHandler::tick);

        ClientTickEvents.END_CLIENT_TICK.register(ElythiaFireflyManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LucidSoundHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TearIdleSoundHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(MantisWingSounds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FrightWingSounds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(MogglesClientRenderer::tick);
        ClientTickEvents.END_CLIENT_TICK.register(StinkySoundHandler::tick);
        ClientTickEvents.END_CLIENT_TICK.register(ReverieTrailHandler::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> ReverieTrailHandler.render(context.camera(), context.matrixStack().last().pose()));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> KrakenMarkRenderer.render(context.camera(), context.matrixStack().last().pose()));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> QueenCageRenderer.render(context.camera(), context.matrixStack().last().pose()));
        HoverboardTrailHandler.register();
        HudRenderCallback.EVENT.register((guiGraphics, partialTick) -> {
            DreadHudRenderer.render(guiGraphics);
            HordeHudRenderer.render(guiGraphics);
            GoopedHudRenderer.render(guiGraphics);
            InkedHudRenderer.render(guiGraphics, partialTick.getGameTimeDeltaPartialTick(false));
            GlimmeringHudRenderer.render(guiGraphics);
            ParalyzedHudRenderer.render(guiGraphics);
            if (!Minecraft.getInstance().options.hideGui) {
                BrutalflyElytraHudRenderer.render(guiGraphics);
            }
            SpringyBootsHudRenderer.render(guiGraphics);
            FlytrapGooHudRenderer.render(guiGraphics);
            DorrieJumpHudRenderer.render(guiGraphics);
            HerculesBeetleChargeHudRenderer.render(guiGraphics);
            AntzillaScreenEffects.render(guiGraphics, partialTick.getGameTimeDeltaPartialTick(false));
            PortalGunCrosshairRenderer.render(guiGraphics);
        });

        WorldRenderEvents.LAST.register(context -> {
            if (context.world() == null || context.matrixStack() == null) {
                return;
            }
            Matrix4f pose = context.matrixStack().last().pose();
            BloodCrystalKatanaTrailHandler.render(context.camera(), pose);
            RoyalStrikeRenderer.render(context.camera(), pose, context.tickCounter());
            ScorpionWhipTetherRenderHandler.render(context.camera(), pose, context.tickCounter());
            WormHookTetherRenderHandler.render(context.camera(), pose, context.tickCounter());
        });
    }

    private static int bluestoneWireColor(int power) {
        float normalized = power / 15.0F;
        int red = (int) (6.0F + normalized * 54.0F);
        int green = (int) (22.0F + normalized * 132.0F);
        int blue = (int) (64.0F + normalized * 191.0F);
        return red << 16 | green << 8 | blue;
    }
}
