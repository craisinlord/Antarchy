package com.craisinlord.antarchy.neoforge.client;

import com.craisinlord.antarchy.content.client.renderer.BroodWombRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenHeadRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenFireballRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenMarksRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenJawsRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenBeamRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenTearRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenShellRenderer;
import com.craisinlord.antarchy.content.client.renderer.QueenRenderer;
import com.craisinlord.antarchy.content.client.renderer.RoyalStrikeRenderer;
import com.craisinlord.antarchy.content.client.vfx.VfxEmitter;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import com.craisinlord.antarchy.content.menu.GiantFryingPanMenu;

import com.craisinlord.antarchy.content.menu.DorrieInventoryMenu;

import net.minecraft.client.particle.ParticleResources;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyAnthologyHooks;
import com.craisinlord.antarchy.content.block.BluestoneWireBlock;
import com.craisinlord.antarchy.content.block.RockiteTint;
import com.craisinlord.antarchy.content.client.AntTransitClientState;
import com.craisinlord.antarchy.content.client.AntarchyArchivePreviews;
import com.craisinlord.antarchy.content.client.AntzillaScreenEffects;
import com.craisinlord.antarchy.content.client.BrutalflyElytraHudRenderer;
import com.craisinlord.antarchy.content.client.DorrieJumpHudRenderer;
import com.craisinlord.antarchy.content.client.DreadHudRenderer;
import com.craisinlord.antarchy.content.client.ElythiaEchoes;
import com.craisinlord.antarchy.content.client.FlytrapGooHudRenderer;
import com.craisinlord.antarchy.content.client.GlimmeringHudRenderer;
import com.craisinlord.antarchy.content.client.GoopedHudRenderer;
import com.craisinlord.antarchy.content.client.InkedHudRenderer;
import com.craisinlord.antarchy.content.client.HerculesBeetleChargeHudRenderer;
import com.craisinlord.antarchy.content.client.HordeHudRenderer;
import com.craisinlord.antarchy.content.client.ParalyzedHudRenderer;
import com.craisinlord.antarchy.content.client.PortalGunCrosshairRenderer;
import com.craisinlord.antarchy.content.client.QueenCageSheets;
import com.craisinlord.antarchy.content.client.SpringyBootsHudRenderer;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.client.ThrowbackClientState;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.content.client.TigerEyeClientHooks;
import com.craisinlord.antarchy.content.client.game.AntarchyComputerGames;
import com.craisinlord.antarchy.content.client.hud.BloodglassHudRenderer;
import com.craisinlord.antarchy.content.client.particle.*;
import com.craisinlord.antarchy.content.client.particle.InvertedGeyserEruptionParticle;
import com.craisinlord.antarchy.content.client.renderer.EmptyShellRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingHeadRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingBannerRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingBeamRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingCloudRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingHazardRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingShotRenderer;
import com.craisinlord.antarchy.content.client.renderer.KingSpikeRenderer;
import com.craisinlord.antarchy.content.client.hive.HiveOfferingRenderer;
import com.craisinlord.antarchy.content.client.hive.HiveRenderer;
import com.craisinlord.antarchy.content.client.renderer.*;
import com.craisinlord.antarchy.content.client.renderer.StatueGeckoPoses;
import com.craisinlord.antarchy.content.client.renderer.StatueItemRenderer;
import com.craisinlord.antarchy.content.client.renderer.StatueRenderer;
import com.craisinlord.antarchy.content.client.renderer.UnderVaultRenderer;
import com.craisinlord.antarchy.content.client.renderer.VenomGlobRenderer;
import com.craisinlord.antarchy.content.client.renderer.glimmer.GlimmerRenderer;
import com.craisinlord.antarchy.content.client.screen.DorrieInventoryScreen;
import com.craisinlord.antarchy.content.client.screen.GiantFryingPanScreen;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.neoforge.registry.AntarchyNeoforgeBlocks;
import com.craisinlord.antarchy.neoforge.registry.AntarchyNeoforgeEntities;
import com.craisinlord.antarchy.neoforge.registry.AntarchyNeoforgeItems;
import com.craisinlord.antarchy.neoforge.registry.AntarchyNeoforgeMisc;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.GeoEntityRenderer;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.ARGB;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.CustomFluidRenderer;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class AntarchyNeoForgeClient {
    @SubscribeEvent
    public static void tickThrowbackState(ClientTickEvent.Post event) {
        AntTransitClientState.tick();
        PrimordialGrassRenderer.tick(Minecraft.getInstance());
        ElythiaEchoes.tick();
        ThoraxisEventClient.tick();
        ThrowbackClientState.tick();
    }

    @SubscribeEvent
    public static void renderAntTransitGround(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        AntTransitGroundRenderer.render(event.getSubmitNodeCollector(), event.getPoseStack(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        ElythiaEchoes.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        ThoraxisRainRenderer.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        ThoraxisBubbleSheets.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        QueenCageSheets.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        KrakenMarkSheets.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        RoyalStrikeRenderer.render(event.getPoseStack(), event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState.pos, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
    private static final Identifier DR_TRAYAURUS_TEXTURE = Antarchy.id("textures/entity/dr_trayaurus.png");
    private static final Identifier OURANWOOD_BOAT_TEXTURE = Antarchy.id("textures/entity/boat/ouranwood.png");
    private static final Identifier OURANWOOD_CHEST_BOAT_TEXTURE = Antarchy.id("textures/entity/chest_boat/ouranwood.png");
    private static final Identifier PEACH_BOAT_TEXTURE = Antarchy.id("textures/entity/boat/peach.png");
    private static final Identifier PEACH_CHEST_BOAT_TEXTURE = Antarchy.id("textures/entity/chest_boat/peach.png");
    private static final Identifier NADIR_BOAT_TEXTURE = Antarchy.id("textures/entity/boat/nadir.png");
    private static final Identifier NADIR_CHEST_BOAT_TEXTURE = Antarchy.id("textures/entity/chest_boat/nadir.png");
    private static final Identifier ROYAL_BOAT_TEXTURE = Antarchy.id("textures/entity/boat/royal.png");
    private static final Identifier ROYAL_CHEST_BOAT_TEXTURE = Antarchy.id("textures/entity/chest_boat/royal.png");
    private static final Identifier TRUFFALO_BOAT_TEXTURE = Antarchy.id("textures/entity/boat/truffalo.png");
    private static final Identifier TRUFFALO_CHEST_BOAT_TEXTURE = Antarchy.id("textures/entity/chest_boat/truffalo.png");
    private static final Identifier WATER_STILL = Identifier.withDefaultNamespace("block/water_still");
    private static final Identifier WATER_FLOW = Identifier.withDefaultNamespace("block/water_flow");
    private static final Identifier WATER_OVERLAY = Identifier.withDefaultNamespace("block/water_overlay");
    private static final Identifier UNDERWATER_OVERLAY = Identifier.withDefaultNamespace("textures/misc/underwater.png");
    private static final Identifier LUMEN_STILL = Antarchy.id("block/lumen_still");
    private static final Identifier LUMEN_FLOW = Antarchy.id("block/lumen_flow");
    private static final Identifier ANTIWATER_STILL = Antarchy.id("block/antiwater_still");
    private static final Identifier ANTIWATER_FLOW = Antarchy.id("block/antiwater_flow");
    private static final Identifier BILE_STILL = Antarchy.id("block/bile/bile_still");
    private static final Identifier BILE_FLOW = Antarchy.id("block/bile/bile_flowing");
    private static final Identifier ICHOR_STILL = Antarchy.id("block/ichor/ichor_still");
    private static final Identifier ICHOR_FLOW = Antarchy.id("block/ichor/ichor_flowing");
    private AntarchyNeoForgeClient() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        Antarchy.physicalClient = true;
        AntarchyNetwork.bindClient(ClientPacketDistributor::sendToServer);
        AntarchyAnthologyHooks.registerClient();
        event.enqueueWork(() -> {
            AntarchyArchivePreviews.register();
            AntarchyComputerGames.register();
        });
    }

    @SubscribeEvent
    public static void registerRenderers(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.DREAM_CAMPFIRE_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (CampfireRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.BROOD_WOMB_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (BroodWombRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.SEASHELL_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (SeashellRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.LUCID_ANCHOR_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (LucidAnchorBlockEntityRenderer::new));
        StatueGeckoPoses.bind();
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.STATUE_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (StatueRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.CRITTER_CAGE_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (CritterCageRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.CRYSTALLIZED_AMBER_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (CrystallizedAmberRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.UNDERTRIAL_SPAWNER_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (UndertrialSpawnerRenderer::new));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, AntarchyNeoforgeBlocks.UNDERVAULT_BLOCK_ENTITY.getId(), () -> (BlockEntityRendererProvider) (UnderVaultRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.EASTER_BUNNY.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new EasterBunnyRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.FLYING_SQUIRREL.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new FlyingSquirrelRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.CATERPILLAR.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new CaterpillarRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BUTTERFLY.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ButterflyRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.REVERIE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ReverieRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BRUTALFLY.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new BrutalflyRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.CATERKILLER.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new CaterkillerRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANTZILLA.getId(), () -> (EntityRendererProvider) (AntzillaRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANTZILLA_MISSILE.getId(), () -> (EntityRendererProvider) (AntzillaMissileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.HERCULES_ROCK.getId(), () -> (EntityRendererProvider) (HerculesRockRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ALPHA_MANTIS_PART.getId(), () -> (EntityRendererProvider) (NoopRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WORM_PART.getId(), () -> (EntityRendererProvider) (NoopRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANTZILLA_HIVE.getId(), () -> (EntityRendererProvider) (HiveRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.HIVE_OFFERING.getId(), () -> (EntityRendererProvider) (HiveOfferingRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANTZILLA_RIB.getId(), () -> (EntityRendererProvider) (RisingGrowthRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANTZILLA_CARCASS.getId(), () -> (EntityRendererProvider) (AntzillaCarcassRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANT_SWARM.getId(), () -> (EntityRendererProvider) (AntWaveRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ANT_BRIDGE.getId(), () -> (EntityRendererProvider) (NoopRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.RED_ANT.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AntRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BROWN_ANT.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AntRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.RAINBOW_ANT.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AntRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.MOLEWORM.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new MolewormRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WORM.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new BurrowingWormRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.MANTIS.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new MantisRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ALPHA_MANTIS.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AlphaMantisRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.HOVERBOARD.getId(), () -> (EntityRendererProvider) (HoverboardRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.MOLEVORE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new MolevoreRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.FLYTRAP.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new FlytrapRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.OURANWOOD_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new OuranwoodBoatRenderer<>(context, OURANWOOD_BOAT_TEXTURE, false)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.OURANWOOD_CHEST_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new OuranwoodBoatRenderer<>(context, OURANWOOD_CHEST_BOAT_TEXTURE, true)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PEACH_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, PEACH_BOAT_TEXTURE, false)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PEACH_CHEST_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, PEACH_CHEST_BOAT_TEXTURE, true)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.NADIR_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, NADIR_BOAT_TEXTURE, false)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.NADIR_CHEST_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, NADIR_CHEST_BOAT_TEXTURE, true)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, ROYAL_BOAT_TEXTURE, false)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_CHEST_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, ROYAL_CHEST_BOAT_TEXTURE, true)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.TRUFFALO_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, TRUFFALO_BOAT_TEXTURE, false)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.TRUFFALO_CHEST_BOAT_ENTITY.getId(), () -> (EntityRendererProvider) (context -> new PeachBoatRenderer<>(context, TRUFFALO_CHEST_BOAT_TEXTURE, true)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.APPLE_COW.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AppleCowRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.GOLDEN_APPLE_COW.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AppleCowRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ENCHANTED_GOLDEN_APPLE_COW.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new AppleCowRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.DIAMOND_MINECART.getId(), () -> (EntityRendererProvider) (DiamondMinecartRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.DR_TRAYAURUS.getId(), () -> (EntityRendererProvider) (context -> new DrTrayaurusRenderer(context, DR_TRAYAURUS_TEXTURE)));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.STRATOSHARK.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new StratosharkRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKEN.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new KrakenRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.TENTACLE.getId(), () -> (EntityRendererProvider) (TentacleRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKENS_GRASP_TRIDENT.getId(), () -> (EntityRendererProvider) (KrakensGraspThrownTridentRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.MISSILE_SQUID.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new MissileSquidRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKEN_LIMB.getId(), () -> (EntityRendererProvider) (KrakenLimbRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKEN_MISSILE.getId(), () -> (EntityRendererProvider) (KrakenMissileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKEN_BOMB.getId(), () -> (EntityRendererProvider) (KrakenBombRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KRAKEN_CONDUIT.getId(), () -> (EntityRendererProvider) (KrakenConduitRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.OCTOPUS_BOMB.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new OctopusBombRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.NIGHTMARE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new NightmareRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.NIGHTMARE_PORTAL.getId(), () -> (EntityRendererProvider) (NightmarePortalRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.DIMENSIONAL_TEAR.getId(), () -> (EntityRendererProvider) (DimensionalTearRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PORTAL_GUN_PORTAL.getId(), () -> (EntityRendererProvider) (PortalGunPortalRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PORTAL_GUN_PROJECTILE.getId(), () -> (EntityRendererProvider) (PortalGunProjectileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.LUCID.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new LucidRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.VORTEX.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new VortexRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BED_BUG.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new BedBugRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WASP.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new WaspRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BOMBER.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new BomberRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BASILISK.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new BasiliskRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SHRINK_RAY_PROJECTILE.getId(), () -> (EntityRendererProvider) (SizeRayProjectileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.GROWTH_RAY_PROJECTILE.getId(), () -> (EntityRendererProvider) (SizeRayProjectileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.LUCID_BOLT.getId(), () -> (EntityRendererProvider) (LucidBoltRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.LUCID_PEARL_PROJECTILE.getId(), () -> (EntityRendererProvider) (ThrownItemRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.VORTEX_CHARGE_PROJECTILE.getId(), () -> (EntityRendererProvider) (ThrownItemRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WIND_VORTEX.getId(), () -> (EntityRendererProvider) (WindVortexRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_BLACK_HOLE.getId(), () -> (EntityRendererProvider) (RoyalBlackHoleRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_ASSAILANT_BLACK_HOLE.getId(), () -> (EntityRendererProvider) (RoyalAssailantBlackHoleRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.CRITTER_CAGE_PROJECTILE.getId(), () -> (EntityRendererProvider) (ThrownItemRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.LAUNCHED_ANVIL.getId(), () -> (EntityRendererProvider) (LaunchedAnvilRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WORM_HOOK_PROJECTILE.getId(), () -> (EntityRendererProvider) (ThrownItemRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.HUSH_PROJECTILE.getId(), () -> (EntityRendererProvider) (HushProjectileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.BRUTALFLY_ORB.getId(), () -> (EntityRendererProvider) (BrutalflyOrbRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.UPWARD_FALLING_BLOCK.getId(), () -> (EntityRendererProvider) (UpwardFallingBlockRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SCORPION.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ScorpionRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.EMPEROR_SCORPION.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new EmperorScorpionRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.TORETERROR.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ToreterrorRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.WATER_BOMB.getId(), () -> (EntityRendererProvider) (WaterBombRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.CHEEP.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new CheepRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.DORRIE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new DorrieRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.OURANWOOD_DEER.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new OuranwoodDeerRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.GLIMMER.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new GlimmerRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ELKA.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ElkaRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROLLY_POLLY.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new RollyPollyRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.TERMITE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new TermiteRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.CRAWLING_BLIGHT.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new CrawlingBlightRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SKULKING_FRIGHT.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new SkulkingFrightRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.MANTICORE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new ManticoreRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.HERCULES_BEETLE.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new HerculesBeetleRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PRINCE.getId(), () -> (EntityRendererProvider) (RoyalMountRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.PRINCESS.getId(), () -> (EntityRendererProvider) (RoyalMountRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING.getId(), () -> (EntityRendererProvider) (KingRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.EMPEROR_SCORPION_CLAW.getId(), () -> (EntityRendererProvider) (NoopRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.EMPEROR_SCORPION_VENOM.getId(), () -> (EntityRendererProvider) (VenomGlobRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.EMPEROR_SCORPION_SHELL.getId(), () -> (EntityRendererProvider) (EmptyShellRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_HEAD.getId(), () -> (EntityRendererProvider) (KingHeadRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_SPIKE.getId(), () -> (EntityRendererProvider) (KingSpikeRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_SHOT.getId(), () -> (EntityRendererProvider) (KingShotRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_BEAM.getId(), () -> (EntityRendererProvider) (KingBeamRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_HAZARD.getId(), () -> (EntityRendererProvider) (KingHazardRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_BANNER.getId(), () -> (EntityRendererProvider) (KingBannerRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.KING_CLOUD.getId(), () -> (EntityRendererProvider) (KingCloudRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN.getId(), () -> (EntityRendererProvider) (QueenRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_SHELL.getId(), () -> (EntityRendererProvider) (QueenShellRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_TEAR.getId(), () -> (EntityRendererProvider) (QueenTearRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_BEAM.getId(), () -> (EntityRendererProvider) (QueenBeamRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_JAWS.getId(), () -> (EntityRendererProvider) (QueenJawsRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_MARKS.getId(), () -> (EntityRendererProvider) (QueenMarksRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_FIREBALL.getId(), () -> (EntityRendererProvider) (QueenFireballRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.QUEEN_HEAD.getId(), () -> (EntityRendererProvider) (QueenHeadRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_BOLT.getId(), () -> (EntityRendererProvider) (RoyalBoltRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.ROYAL_ICE_SPIKE.getId(), () -> (EntityRendererProvider) (RoyalIceSpikeRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.JERRY.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new JerryRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SPRINGBUG.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new SpringbugRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SPIT_BUG.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new SpitBugRenderer(context))));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.SPIT_BUG_PROJECTILE.getId(), () -> (EntityRendererProvider) (SpitBugProjectileRenderer::new));
        event.register(ClientRegistries.ENTITY_RENDERER, AntarchyNeoforgeEntities.STINK_BUG.getId(), () -> (EntityRendererProvider) (context -> withParalyzedGeoLayer(new StinkBugRenderer(context))));
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addRenderLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) {
                renderer.addLayer(new ParalyzedStonePlayerLayer(renderer));
                renderer.addLayer(new TigerEyeCamouflagePlayerLayer(renderer));
                renderer.addLayer(new GoopedLivingLayer<>(renderer));
                renderer.addLayer(new LumenSoakedLivingLayer<>(renderer));
                renderer.addLayer(new GlimmeringLivingLayer<>(renderer));
                renderer.addLayer(new RoyalIndicatorLivingLayer<>(renderer));
                renderer.addLayer(new TemporalContractionAvatarLayer(renderer));
                renderer.addLayer(new BrutalflyElytraLayer(renderer));
                renderer.addLayer(new ManticoreWingsLayer(renderer));
                renderer.addLayer(new FallenKingCrownLayer(renderer));
                renderer.addLayer(AntzillaArmorGlowLayer.humanoid(renderer, event.getEntityModels()));
            }
        }
        ArmorStandRenderer armorStandRenderer = event.getRenderer(EntityTypes.ARMOR_STAND);
        if (armorStandRenderer != null) {
            armorStandRenderer.addLayer(new FallenKingCrownArmorStandLayer(armorStandRenderer));
            armorStandRenderer.addLayer(AntzillaArmorGlowLayer.armorStand(armorStandRenderer, event.getEntityModels()));
        }
        BuiltInRegistries.ENTITY_TYPE.forEach(entityType -> addStatusLayersToEntity(event, entityType));
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(OuranwoodBoatRenderer.boatLayer(), BoatModel::createBoatModel);
        event.registerLayerDefinition(OuranwoodBoatRenderer.chestBoatLayer(), BoatModel::createChestBoatModel);
        event.registerLayerDefinition(PeachBoatRenderer.boatLayer(), BoatModel::createBoatModel);
        event.registerLayerDefinition(PeachBoatRenderer.chestBoatLayer(), BoatModel::createChestBoatModel);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static <E extends Entity> void addStatusLayersToEntity(EntityRenderersEvent.AddLayers event, EntityType<E> entityType) {
        if (entityType == EntityTypes.PLAYER) {
            return;
        }
        var renderer = event.getRenderer(entityType);
        if (renderer == null) {
            return;
        }
        if (!(renderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) {
            return;
        }
        if (renderer instanceof GeoEntityRenderer<?, ?>) {
            return;
        }
        ((LivingEntityRenderer) livingRenderer).addLayer(new ParalyzedStoneLivingLayer<>(livingRenderer));
        ((LivingEntityRenderer) livingRenderer).addLayer(new GoopedLivingLayer<>(livingRenderer));
        ((LivingEntityRenderer) livingRenderer).addLayer(new LumenSoakedLivingLayer<>(livingRenderer));
        ((LivingEntityRenderer) livingRenderer).addLayer(new GlimmeringLivingLayer<>(livingRenderer));
        ((LivingEntityRenderer) livingRenderer).addLayer(new RoyalIndicatorLivingLayer<>(livingRenderer));
        ((LivingEntityRenderer) livingRenderer).addLayer(new TemporalContractionAfterimageLayer<>(livingRenderer));
        if (livingRenderer.getModel() instanceof HumanoidModel) {
            ((LivingEntityRenderer) livingRenderer).addLayer(AntzillaArmorGlowLayer.humanoid((LivingEntityRenderer) livingRenderer, event.getEntityModels()));
        }
    }

    private static <T extends Entity & GeoAnimatable, S extends EntityRenderState, R extends GeoEntityRenderer<T, S>> R withParalyzedGeoLayer(R renderer) {
        renderer.withRenderLayer(new ParalyzedStoneGeoLayer<>(renderer));
        renderer.withRenderLayer(new LumenSoakedGeoLayer<>(renderer));
        renderer.withRenderLayer(new GoopedGeoLayer<>(renderer));
        renderer.withRenderLayer(new RoyalIndicatorGeoLayer<>(renderer));
        renderer.withRenderLayer(new TemporalContractionGeoLayer<>(renderer));
        return renderer;
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(
                List.of(new BlockTintSource() {
                    @Override
                    public int color(BlockState state) {
                        return ARGB.opaque(bluestoneWireColor(state.getValue(BluestoneWireBlock.POWER)));
                    }

                    @Override
                    public Set<Property<?>> relevantProperties() {
                        return Set.of(BluestoneWireBlock.POWER);
                    }
                }),
                AntarchyNeoforgeBlocks.BLUESTONE_WIRE.get()
        );
        event.register(
                List.of(BlockTintSources.foliage()),
                AntarchyNeoforgeBlocks.OURANWOOD_LEAVES.get()
        );
        event.register(
                List.of(BlockTintSources.constant(0xFF4A0000)),
                AntarchyNeoforgeBlocks.ANTIWATER_BLOCK.get()
        );
        event.register(
                List.of(BlockTintSources.grass()),
                AntarchyNeoforgeBlocks.SPIDER_LILY.get()
        );
        event.register(
                List.of(BlockTintSources.grass()),
                AntarchyNeoforgeBlocks.POTTED_SPIDER_LILY.get()
        );
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return RockiteTint.DEFAULT_COLOR;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return RockiteTint.color(pos.getY());
            }
        }), RockiteTint.blocks());
    }

    @SubscribeEvent
    public static void registerSpecialModelRenderers(RegisterEvent event) {
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, StatueItemRenderer.Unbaked.ID, () -> StatueItemRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerItemTintSources(RegisterEvent event) {
        event.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, Antarchy.id("critter_cage"), () -> CritterCageTintSource.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerRangeSelectItemModelProperties(RegisterEvent event) {
        event.register(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Antarchy.id("critter_cage_state"), () -> CritterCageStateProperty.MAP_CODEC);
        event.register(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Antarchy.id("snout_compass_angle"), () -> SnoutCompassAngleProperty.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterEvent event) {
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.DREAM_FIRE_FLAME.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.DREAM_FIRE_FLAME.get(), DreamFlameParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.WIND_LINE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.WIND_LINE.get(), WindLineParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.REMEMBRANCE_FLAME.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.REMEMBRANCE_FLAME.get(), DreamFlameParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.REMEMBRANCE_MOTE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.REMEMBRANCE_MOTE.get(), RemembranceMoteParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.LUMEN_DRIP.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.LUMEN_DRIP.get(), LumenDripParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.NIGHTMARE_FIRE_FLAME.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.NIGHTMARE_FIRE_FLAME.get(), DreamFlameParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.STINKY_GAS.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.STINKY_GAS.get(), HypnoticGasParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.STINKY_FLY.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.STINKY_FLY.get(), FireflyParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.PEACH_LEAVES_PARTICLE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.PEACH_LEAVES_PARTICLE.get(), PeachLeavesParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.BUG_SPRAY_PARTICLE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.BUG_SPRAY_PARTICLE.get(), BugSprayParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.LOTUS_POLLEN.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.LOTUS_POLLEN.get(), LotusPollenParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.KRAKEN_INK.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.KRAKEN_INK.get(), KrakenInkCloudParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.ANTZILLA_ACID_PUFF.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.ANTZILLA_ACID_PUFF.get(), AntzillaPuffParticle::acid));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.ANTZILLA_HOT_PUFF.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.ANTZILLA_HOT_PUFF.get(), AntzillaPuffParticle::hot));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.ANTZILLA_SMOKE_PUFF.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.ANTZILLA_SMOKE_PUFF.get(), AntzillaPuffParticle::smoke));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.SPIRACLE_FOG.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.SPIRACLE_FOG.get(), HypnoticGasParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.HYPNOTIC_GAS.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.HYPNOTIC_GAS.get(), HypnoticGasParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.HYPNOTIC_GAS_DOWN.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.HYPNOTIC_GAS_DOWN.get(), sprites -> new HypnoticGasParticle.Provider(sprites, true)));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.HYPNOTIC_GAS_CLOUD.getId(), () -> new HypnoticGasCloudParticle.Provider());
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.HYPNOTIC_GAS_CLOUD_DOWN.getId(), () -> new HypnoticGasCloudParticle.Provider(true));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.INVERTED_GEYSER_BASE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.INVERTED_GEYSER_BASE.get(), InvertedGeyserBaseParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.INVERTED_GEYSER_PLUME.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.INVERTED_GEYSER_PLUME.get(), InvertedGeyserPlumeParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.INVERTED_GEYSER_POOF.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.INVERTED_GEYSER_POOF.get(), InvertedGeyserBaseParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.INVERTED_GEYSER_ERUPTION.getId(), () -> new InvertedGeyserEruptionParticle.Provider());
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.FIREFLY.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.FIREFLY.get(), FireflyParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.GROUND_MIST.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.GROUND_MIST.get(), GroundMistParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.TEMPORAL_GLINT_SLOW.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.TEMPORAL_GLINT_SLOW.get(), TemporalGlintParticle::slow));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.TEMPORAL_GLINT_FAST.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.TEMPORAL_GLINT_FAST.get(), TemporalGlintParticle::fast));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.ORANGE_ASH.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.ORANGE_ASH.get(), OrangeAshParticle.Provider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.LUCID_BOLT_IMPACT_SMALL.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.LUCID_BOLT_IMPACT_SMALL.get(), LucidBoltImpactParticle.SmallProvider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.LUCID_BOLT_IMPACT_LARGE.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.LUCID_BOLT_IMPACT_LARGE.get(), LucidBoltImpactParticle.LargeProvider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.UNDERTRIAL_SPAWNER_DETECTION.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.UNDERTRIAL_SPAWNER_DETECTION.get(), UndertrialParticle.DetectionProvider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.UNDERTRIAL_OMEN.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.UNDERTRIAL_OMEN.get(), UndertrialParticle.OmenProvider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.UNDERVAULT_CONNECTION.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.UNDERVAULT_CONNECTION.get(), UndertrialParticle.OmenProvider::new));
        event.register(ClientRegistries.PARTICLE_PROVIDER, AntarchyNeoforgeMisc.VFX.getId(), () -> ParticleResources.instantiateSpriteParticleRegistration(AntarchyNeoforgeMisc.VFX.get(), VfxEmitter.Provider::new));
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterEvent event) {
        event.register(ClientRegistries.MENU_SCREEN, AntarchyNeoforgeMisc.DORRIE_INVENTORY_MENU.getId(), () -> (MenuScreens.ScreenConstructor<DorrieInventoryMenu, DorrieInventoryScreen>) DorrieInventoryScreen::new);
        event.register(ClientRegistries.MENU_SCREEN, AntarchyNeoforgeMisc.GIANT_FRYING_PAN_MENU.getId(), () -> (MenuScreens.ScreenConstructor<GiantFryingPanMenu, GiantFryingPanScreen>) GiantFryingPanScreen::new);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterHudLayersEvent event) {
        event.registerAbove(
                VanillaHudLayers.CROSSHAIR,
                Antarchy.id("portal_gun_crosshair"),
                guiGraphics -> PortalGunCrosshairRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("dread_darkness"),
                guiGraphics -> DreadHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("horde_intensity"),
                guiGraphics -> HordeHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("paralyzed_stone"),
                guiGraphics -> ParalyzedHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("gooped_tint"),
                guiGraphics -> GoopedHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("inked"),
                guiGraphics -> InkedHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("glimmering_tint"),
                guiGraphics -> GlimmeringHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("brutalfly_elytra"),
                guiGraphics -> BrutalflyElytraHudRenderer.render(guiGraphics)
        );
        event.registerBelow(
                VanillaHudLayers.CHAT,
                Antarchy.id("bloodglass_hearts"),
                guiGraphics -> BloodglassHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("flytrap_goo"),
                guiGraphics -> FlytrapGooHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("springy_boots"),
                guiGraphics -> SpringyBootsHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("dorrie_jump"),
                guiGraphics -> DorrieJumpHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("hercules_beetle_charge"),
                guiGraphics -> HerculesBeetleChargeHudRenderer.render(guiGraphics)
        );
        event.registerAboveAll(
                Antarchy.id("antzilla_screen"),
                guiGraphics -> AntzillaScreenEffects.render(guiGraphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false))
        );
    }

    @SubscribeEvent
    public static void registerFluidModels(RegisterFluidModelsEvent event) {
        Antarchy.LOGGER.info("[Antiwater] Registering antiwater client fluid textures still={} flow={}", ANTIWATER_STILL, ANTIWATER_FLOW);
        FluidModel.Unbaked lumen = new FluidModel.Unbaked(
                new Material(LUMEN_STILL, true),
                new Material(LUMEN_FLOW, true),
                new Material(WATER_OVERLAY),
                FluidTintSources.constant(0xFFFFFFFF)
        );
        event.register(AntarchyNeoforgeMisc.LUMEN, lumen);
        event.register(AntarchyNeoforgeMisc.FLOWING_LUMEN, lumen);
        FluidModel.Unbaked ichor = new FluidModel.Unbaked(
                new Material(ICHOR_STILL),
                new Material(ICHOR_FLOW),
                new Material(WATER_OVERLAY),
                FluidTintSources.constant(0xFFFFFFFF)
        );
        event.register(AntarchyNeoforgeMisc.ICHOR, ichor);
        event.register(AntarchyNeoforgeMisc.FLOWING_ICHOR, ichor);
        FluidModel.Unbaked bile = new FluidModel.Unbaked(
                new Material(BILE_STILL),
                new Material(BILE_FLOW),
                new Material(WATER_OVERLAY),
                FluidTintSources.constant(0xFFFFFFFF)
        );
        event.register(AntarchyNeoforgeMisc.BILE, bile);
        event.register(AntarchyNeoforgeMisc.FLOWING_BILE, bile);
        FluidModel.Unbaked antiwater = new FluidModel.Unbaked(
                new Material(WATER_STILL, true),
                new Material(WATER_FLOW, true),
                new Material(WATER_OVERLAY),
                FluidTintSources.constant(0xFFFF1A1A, 0xFF4A0000),
                ANTIWATER_RENDERER
        );
        event.register(AntarchyNeoforgeMisc.ANTIWATER, antiwater);
        event.register(AntarchyNeoforgeMisc.FLOWING_ANTIWATER, antiwater);
    }

    private static final CustomFluidRenderer ANTIWATER_RENDERER = (fluidRenderer, fluidState, getter, pos, output, blockState) -> {
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
        int tint = model.fluidTintSource() != null ? model.fluidTintSource().colorInWorld(fluidState, blockState, getter, pos) : -1;
        AntiwaterFluidRenderer.render(
                getter,
                pos,
                output,
                model.layer(),
                blockState,
                fluidState,
                model.stillMaterial().sprite(),
                model.flowingMaterial().sprite(),
                model.overlayMaterial() != null ? model.overlayMaterial().sprite() : model.flowingMaterial().sprite(),
                tint
        );
        return true;
    };

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public Identifier getRenderOverlayTexture(Minecraft mc) {
                return UNDERWATER_OVERLAY;
            }

            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.58F, 0.84F, 0.88F, fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                applyFluidFog(fogData, 0.4F, 12.0F);
            }
        }, AntarchyNeoforgeMisc.LUMEN, AntarchyNeoforgeMisc.FLOWING_LUMEN);

        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public Identifier getRenderOverlayTexture(Minecraft mc) {
                return UNDERWATER_OVERLAY;
            }

            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.16F, 0.02F, 0.03F, fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                applyFluidFog(fogData, 0.5F, 10.0F);
            }
        }, AntarchyNeoforgeMisc.ICHOR, AntarchyNeoforgeMisc.FLOWING_ICHOR);

        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public Identifier getRenderOverlayTexture(Minecraft mc) {
                return UNDERWATER_OVERLAY;
            }

            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.38F, 0.42F, 0.10F, fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                applyFluidFog(fogData, 0.25F, 4.0F);
            }
        }, AntarchyNeoforgeMisc.BILE, AntarchyNeoforgeMisc.FLOWING_BILE);

        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public Identifier getRenderOverlayTexture(Minecraft mc) {
                return UNDERWATER_OVERLAY;
            }

            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.52F, 0.06F, 0.06F, fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                applyFluidFog(fogData, 0.5F, 12.0F);
            }
        }, AntarchyNeoforgeMisc.ANTIWATER, AntarchyNeoforgeMisc.FLOWING_ANTIWATER);

        registerGeoItemExtensionSizeRay(event, AntarchyNeoforgeItems.SHRINK_RAY.get());
        registerGeoItemExtensionSizeRay(event, AntarchyNeoforgeItems.GROWTH_RAY.get());
        registerGeoItemExtension(event, AntarchyNeoforgeItems.GRAVITY_GUN.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.PORTAL_GUN.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.PORTAL_GUN_ATLAS.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.PORTAL_GUN_P_BODY.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.PORTAL_GUN_CRAISIN.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.PORTAL_GUN_LAYNCE.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.SQUIDZOOKA.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.RPO_LAUNCHER.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.ANVIL_CANNON.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.WATER_CANNON.get(), HumanoidModel.ArmPose.CROSSBOW_HOLD);
        registerGeoItemExtension(event, AntarchyNeoforgeItems.BATTLE_AXE.get());
        registerGeoItemExtension(event, AntarchyNeoforgeItems.BIG_BERTHA.get());
        registerGeoItemExtension(event, AntarchyNeoforgeItems.BIG_BETSY.get());
        registerGeoItemExtension(event, AntarchyNeoforgeItems.ROYAL_GUARDIAN_SWORD.get());
        registerGeoItemExtension(event, AntarchyNeoforgeItems.GIANT_FRYING_PAN.get());
    }

    private static void applyFluidFog(FogData fogData, float start, float end) {
        fogData.environmentalStart = start;
        fogData.environmentalEnd = Math.min(fogData.renderDistanceEnd, end);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            TigerEyeClientHooks.setCamouflageKeyTextSupplier(() -> AntarchyKeyBindings.TIGERS_EYE_CAMOUFLAGE.getTranslatedKeyMessage());
            AntzillaArmorItem.setWaveKeyName(() -> AntarchyKeyBindings.ANT_WAVE.getTranslatedKeyMessage());
            AntzillaArmorItem.setViewer(() -> Minecraft.getInstance().player);
        });
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(Antarchy.id("tiger_eye_camouflage_caches"), new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void object, ResourceManager resourceManager, ProfilerFiller profiler) {
                TigerEyeCamouflageClientHandler.clearClientCaches();
                VfxEmitter.clearClientCaches();
            }
        });
    }

    private static void registerGeoItemExtension(RegisterClientExtensionsEvent event, Item item) {
        registerGeoItemExtension(event, item, null);
    }

    private static void registerGeoItemExtension(RegisterClientExtensionsEvent event, Item item, HumanoidModel.@Nullable ArmPose armPose) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                return armPose;
            }
        }, item);
    }

    private static void registerGeoItemExtensionSizeRay(RegisterClientExtensionsEvent event, Item item) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                if (entityLiving.isUsingItem() && entityLiving.getUsedItemHand() == hand) {
                    return HumanoidModel.ArmPose.CROSSBOW_HOLD;
                }
                return null;
            }
        }, item);
    }

    private static int bluestoneWireColor(int power) {
        float normalized = power / 15.0F;
        int red = (int) (6.0F + normalized * 54.0F);
        int green = (int) (22.0F + normalized * 132.0F);
        int blue = (int) (64.0F + normalized * 191.0F);
        return red << 16 | green << 8 | blue;
    }
}
