package com.craisinlord.antarchy.neoforge.client;

import com.craisinlord.antarchy.content.client.BrutalflyMusicHandler;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.BigBerthaClientHandler;
import com.craisinlord.antarchy.content.client.BrutalflyElytraClientHandler;
import com.craisinlord.antarchy.content.client.DiamondMinecartClientHandler;
import com.craisinlord.antarchy.content.client.DorrieJumpClientHandler;
import com.craisinlord.antarchy.content.client.DreadClientHandler;
import com.craisinlord.antarchy.content.client.ElythiaEventClient;
import com.craisinlord.antarchy.content.client.ElythiaFireflyManager;
import com.craisinlord.antarchy.content.client.EyeOfStormClientHandler;
import com.craisinlord.antarchy.content.client.GiantFryingPanClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleClientHandler;
import com.craisinlord.antarchy.content.client.HerculesBeetleImpactShakeClientState;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.client.hive.FissionHeartPulse;
import com.craisinlord.antarchy.content.client.KingJudgmentFlashClientState;
import com.craisinlord.antarchy.content.client.LucidSoundHandler;
import com.craisinlord.antarchy.content.client.MogglesClientRenderer;
import com.craisinlord.antarchy.content.client.QueenCageClient;
import com.craisinlord.antarchy.content.client.MantisWingSounds;
import com.craisinlord.antarchy.content.client.AntSwarmClientHandler;
import com.craisinlord.antarchy.content.client.RoyalKneelClientHandler;
import com.craisinlord.antarchy.content.client.RoyalInversionClientHandler;
import com.craisinlord.antarchy.content.client.RoyalMountClientHandler;
import com.craisinlord.antarchy.content.client.SpringyBootsClientHandler;
import com.craisinlord.antarchy.content.client.StinkySoundHandler;
import com.craisinlord.antarchy.content.client.TearIdleSoundHandler;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.content.item.AnvilCannonItem;
import com.craisinlord.antarchy.content.item.BigBerthaItem;
import com.craisinlord.antarchy.content.item.BrutalflyElytraItem;
import com.craisinlord.antarchy.content.item.SpringyBootsItem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

@EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class AntarchyNeoforgeClientHandlers {
    private AntarchyNeoforgeClientHandlers() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        QueenCageClient.tick();
        HerculesBeetleImpactShakeClientState.tick();
        KingJudgmentFlashClientState.tick();
        HordeClientState.tick();
        FissionHeartPulse.tick();
        MantisWingSounds.tick(mc);
        ElythiaEventClient.tick();
        if (mc.player != null) {
            BigBerthaItem.clientTick(mc.player);
            AnvilCannonItem.clientTick(mc.player);
        }
        BrutalflyElytraClientHandler.tick();
        BrutalflyMusicHandler.tick();
        SpringyBootsClientHandler.tick();
        DiamondMinecartClientHandler.tick();
        DreadClientHandler.tick();
        TigerEyeCamouflageClientHandler.tick();
        RoyalInversionClientHandler.tick();
        RoyalKneelClientHandler.tick();
        AntSwarmClientHandler.tick();
        DorrieJumpClientHandler.tick();
        HerculesBeetleClientHandler.tick();
        RoyalMountClientHandler.tick();
        GiantFryingPanClientHandler.tick();
        BigBerthaClientHandler.tick(mc);
        EyeOfStormClientHandler.tick(mc);
        ElythiaFireflyManager.tick(mc);
        LucidSoundHandler.tick(mc);
        TearIdleSoundHandler.tick(mc);
        MogglesClientRenderer.tick(mc);
        StinkySoundHandler.tick(mc);
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderHudLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaHudLayers.CONTEXTUAL_INFO_BAR) && !event.getName().equals(VanillaHudLayers.CONTEXTUAL_INFO_BAR_BACKGROUND) && !event.getName().equals(VanillaHudLayers.EXPERIENCE_LEVEL)) {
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
}
