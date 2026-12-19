package com.craisinlord.antarchy.neoforge.client;

import com.craisinlord.antarchy.content.client.QueenCageRenderer;
import com.craisinlord.antarchy.content.client.renderer.KrakenMarkRenderer;
import com.craisinlord.antarchy.content.client.QueenCageClient;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.AntTransitClientState;
import com.craisinlord.antarchy.content.client.BigBerthaClientHandler;
import com.craisinlord.antarchy.content.client.BloodCrystalKatanaTrailHandler;
import com.craisinlord.antarchy.content.client.renderer.RoyalStrikeRenderer;
import com.craisinlord.antarchy.content.client.BrutalflyElytraClientHandler;
import com.craisinlord.antarchy.content.client.DiamondMinecartClientHandler;
import com.craisinlord.antarchy.content.client.DorrieJumpClientHandler;
import com.craisinlord.antarchy.content.client.DreadClientHandler;
import com.craisinlord.antarchy.content.client.ElythiaEchoes;
import com.craisinlord.antarchy.content.client.ElythiaEventClient;
import com.craisinlord.antarchy.content.client.ElythiaFireflyManager;
import com.craisinlord.antarchy.content.client.EyeOfStormClientHandler;
import com.craisinlord.antarchy.content.client.GiantFryingPanClientHandler;
import com.craisinlord.antarchy.content.client.GravityGunClientHandler;
import com.craisinlord.antarchy.content.client.BossThemeHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleImpactShakeClientState;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.client.hive.FissionHeartPulse;
import com.craisinlord.antarchy.content.client.LucidSoundHandler;
import com.craisinlord.antarchy.content.client.MogglesClientRenderer;
import com.craisinlord.antarchy.content.client.ParalyzedClientHandler;
import com.craisinlord.antarchy.content.client.ReverieTrailHandler;
import com.craisinlord.antarchy.content.client.AntSwarmClientHandler;
import com.craisinlord.antarchy.content.client.RoyalKneelClientHandler;
import com.craisinlord.antarchy.content.client.RoyalInversionClientHandler;
import com.craisinlord.antarchy.content.client.RoyalMountClientHandler;
import com.craisinlord.antarchy.content.client.ScorpionWhipTetherRenderHandler;
import com.craisinlord.antarchy.content.client.SpringyBootsClientHandler;
import com.craisinlord.antarchy.content.client.StinkySoundHandler;
import com.craisinlord.antarchy.content.client.FrightWingSounds;
import com.craisinlord.antarchy.content.client.MantisWingSounds;
import com.craisinlord.antarchy.content.client.TearIdleSoundHandler;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.client.ThrowbackClientState;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.content.client.WormHookTetherRenderHandler;
import com.craisinlord.antarchy.content.item.BrutalflyElytraItem;
import com.craisinlord.antarchy.content.item.SpringyBootsItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class AntarchyNeoforgeClientHandlers {
    private AntarchyNeoforgeClientHandlers() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        HerculesBeetleImpactShakeClientState.tick();
        HordeClientState.tick();
        FissionHeartPulse.tick();
        ThrowbackClientState.tick();
        ElythiaEventClient.tick();
        ThoraxisEventClient.tick();
        ElythiaEchoes.tick();
        AntTransitClientState.tick();
        BrutalflyElytraClientHandler.tick();
        SpringyBootsClientHandler.tick();
        DiamondMinecartClientHandler.tick();
        ParalyzedClientHandler.tick();
        DreadClientHandler.tick();
        TigerEyeCamouflageClientHandler.tick();
        RoyalInversionClientHandler.tick();
        QueenCageClient.tick();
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
        BigBerthaClientHandler.tick(mc);
        GravityGunClientHandler.tick(mc);
        EyeOfStormClientHandler.tick(mc);
        ElythiaFireflyManager.tick(mc);
        LucidSoundHandler.tick(mc);
        TearIdleSoundHandler.tick(mc);
        MantisWingSounds.tick(mc);
        FrightWingSounds.tick(mc);
        MogglesClientRenderer.tick(mc);
        StinkySoundHandler.tick(mc);
        ReverieTrailHandler.tick(mc);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Camera camera = event.getCamera();
        Matrix4f pose = event.getPoseStack().last().pose();
        BloodCrystalKatanaTrailHandler.render(camera, pose);
        RoyalStrikeRenderer.render(camera, pose, event.getPartialTick());
        ScorpionWhipTetherRenderHandler.render(camera, pose, event.getPartialTick());
        WormHookTetherRenderHandler.render(camera, pose, event.getPartialTick());
        ReverieTrailHandler.render(camera, pose);
        KrakenMarkRenderer.render(camera, pose);
        QueenCageRenderer.render(camera, pose);
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.EXPERIENCE_BAR) && !event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (BrutalflyElytraItem.isWearingBrutalflyElytra(mc.player) && mc.player.isFallFlying()) {
            event.setCanceled(true);
        } else if (SpringyBootsItem.isWearingSpringyBoots(mc.player) && SpringyBootsClientHandler.isCharging()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (GravityGunClientHandler.onScroll(event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        ParalyzedClientHandler.clampInput(event.getEntity(), event.getInput());
    }
}
