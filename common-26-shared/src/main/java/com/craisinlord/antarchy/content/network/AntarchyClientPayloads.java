package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.content.client.AntTransitClientState;
import com.craisinlord.antarchy.content.client.AntarchyGameClientState;
import com.craisinlord.antarchy.content.client.BloodCrystalKatanaTrailClientState;
import com.craisinlord.antarchy.content.client.BloodglassClientState;
import com.craisinlord.antarchy.content.client.BrutalflyElytraClientState;
import com.craisinlord.antarchy.content.client.ElythiaEchoes;
import com.craisinlord.antarchy.content.client.ElythiaEventClient;
import com.craisinlord.antarchy.content.client.HerculesBeetleImpactShakeClientState;
import com.craisinlord.antarchy.content.client.BileDigestionClientState;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.client.KingJudgmentFlashClientState;
import com.craisinlord.antarchy.content.client.PortalGunIndicatorClientState;
import com.craisinlord.antarchy.content.client.QueenCageClient;
import com.craisinlord.antarchy.content.client.QueenCagePlatesClient;
import com.craisinlord.antarchy.content.client.ScorpionWhipTetherClientState;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.client.ThrowbackClientState;
import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientState;
import com.craisinlord.antarchy.content.client.WormHookTetherClientState;
import com.craisinlord.antarchy.content.worldgen.thoraxis.UltimateDungeonZones;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

public final class AntarchyClientPayloads {
    private static final Map<CustomPacketPayload.Type<?>, BiConsumer<Player, ?>> HANDLERS = new HashMap<>();

    static {
        on(AntarchyGameResultPayload.TYPE, (player, payload) -> AntarchyGameClientState.update(payload));
        on(PortalGunIndicatorPayload.TYPE, (player, payload) -> PortalGunIndicatorClientState.update(payload));
        on(BloodglassStatePayload.TYPE, (player, payload) -> BloodglassClientState.update(payload.shieldsActive(), payload.shieldsMax()));
        on(UltimateDungeonZonesPayload.TYPE, (player, payload) -> UltimateDungeonZones.receive(player.level(), payload.bounds()));
        on(TigerEyeCamouflageStatePayload.TYPE,
                (player, payload) -> TigerEyeCamouflageClientState.update(payload.entityId(), payload.active(), payload.blockStateId()));
        on(BloodCrystalKatanaTrailPayload.TYPE,
                (player, payload) -> BloodCrystalKatanaTrailClientState.trigger(payload.entityId(), payload.durationTicks()));
        on(ScorpionWhipTetherPayload.TYPE, (player, payload) -> ScorpionWhipTetherClientState.update(payload.playerId(), payload.targetId()));
        on(WormHookTetherPayload.TYPE, (player, payload) -> WormHookTetherClientState.update(payload.playerId(), payload.hookId()));
        on(BrutalflyElytraAnimationPayload.TYPE,
                (player, payload) -> BrutalflyElytraClientState.trigger(payload.entityId(), payload.durationTicks(), payload.strength()));
        on(HerculesBeetleImpactShakePayload.TYPE, (player, payload) -> HerculesBeetleImpactShakeClientState.trigger(payload.durationTicks()));
        on(KingJudgmentFlashPayload.TYPE, (player, payload) -> KingJudgmentFlashClientState.trigger(payload.durationTicks()));
        on(HordeIntensityPayload.TYPE, (player, payload) -> HordeClientState.update(payload.intensity()));
        on(BileDigestionRecipesPayload.TYPE, (player, payload) -> BileDigestionClientState.update(payload.recipes()));
        on(ThrowbackZonePayload.TYPE, (player, payload) -> ThrowbackClientState.update(payload.strength()));
        on(DriftPayload.TYPE, (player, payload) -> payload.apply(player));
        on(AntTransitPayload.TYPE, (player, payload) -> AntTransitClientState.handle(payload));
        on(ElythiaEchoTestPayload.TYPE, (player, payload) -> ElythiaEchoes.handleTest(payload.immediate()));
        on(ElythiaEventPayload.TYPE, (player, payload) -> ElythiaEventClient.handle(payload));
        on(ThoraxisEventPayload.TYPE, (player, payload) -> ThoraxisEventClient.handle(payload));
        on(ThoraxisBubbleUpdatePayload.TYPE, (player, payload) -> ThoraxisEventClient.handleUpdate(payload));
        on(QueenCagesPayload.TYPE, (player, payload) -> QueenCageClient.receive(player.level(), payload.cages()));
        on(QueenPlatesPayload.TYPE, (player, payload) -> QueenCagePlatesClient.receive(player.level(), payload));
    }

    private AntarchyClientPayloads() {
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void handle(Player player, T payload) {
        BiConsumer<Player, T> handler = (BiConsumer<Player, T>) HANDLERS.get(payload.type());
        if (handler != null) {
            handler.accept(player, payload);
        }
    }

    private static <T extends CustomPacketPayload> void on(CustomPacketPayload.Type<T> type, BiConsumer<Player, T> handler) {
        HANDLERS.put(type, handler);
    }
}
