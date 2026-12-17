package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.content.effect.RoyalKneelManager;
import com.craisinlord.antarchy.content.entity.DiamondMinecartEntity;
import com.craisinlord.antarchy.content.entity.DorrieEntity;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalMountEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.item.BigBerthaItem;
import com.craisinlord.antarchy.content.item.BrutalflyElytraFlightHelper;
import com.craisinlord.antarchy.content.item.BrutalflyElytraItem;
import com.craisinlord.antarchy.content.item.EyeOfTheStormItem;
import com.craisinlord.antarchy.content.item.GiantFryingPanItem;
import com.craisinlord.antarchy.content.item.GravityGunItem;
import com.craisinlord.antarchy.content.item.PortalGunItem;
import com.craisinlord.antarchy.content.item.RoyalAssailantArmorItem;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordItem;
import com.craisinlord.antarchy.content.item.SpringyBootsHelper;
import com.craisinlord.antarchy.content.item.SpringyBootsItem;
import com.craisinlord.antarchy.content.item.StatueBoneSync;
import com.craisinlord.antarchy.content.item.TemporalTunerItem;
import com.craisinlord.antarchy.content.item.TigerEyeArmorUtil;
import com.craisinlord.antarchy.content.portalgun.PortalGunIndicatorSync;
import com.craisinlord.antarchy.content.portalgun.PortalGunMoonAimSync;
import com.craisinlord.antarchy.content.portalgun.PortalGunResetManager;
import com.craisinlord.antarchy.content.tigereye.TigerEyeCamouflageController;
import com.craisinlord.antarchy.content.tigereye.TigerEyeCamouflageSync;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class AntarchyPayloads {
    public record Clientbound<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec
    ) {
    }

    public record Serverbound<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            BiConsumer<ServerPlayer, T> handler
    ) {
    }

    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();

    static {
        toClient(AntarchyGameResultPayload.TYPE, AntarchyGameResultPayload.STREAM_CODEC);
        toClient(PortalGunIndicatorPayload.TYPE, PortalGunIndicatorPayload.STREAM_CODEC);
        toClient(BloodglassStatePayload.TYPE, BloodglassStatePayload.STREAM_CODEC);
        toClient(UltimateDungeonZonesPayload.TYPE, UltimateDungeonZonesPayload.STREAM_CODEC);
        toClient(TigerEyeCamouflageStatePayload.TYPE, TigerEyeCamouflageStatePayload.STREAM_CODEC);
        toClient(BloodCrystalKatanaTrailPayload.TYPE, BloodCrystalKatanaTrailPayload.STREAM_CODEC);
        toClient(ScorpionWhipTetherPayload.TYPE, ScorpionWhipTetherPayload.STREAM_CODEC);
        toClient(WormHookTetherPayload.TYPE, WormHookTetherPayload.STREAM_CODEC);
        toClient(BrutalflyElytraAnimationPayload.TYPE, BrutalflyElytraAnimationPayload.STREAM_CODEC);
        toClient(HerculesBeetleImpactShakePayload.TYPE, HerculesBeetleImpactShakePayload.STREAM_CODEC);
        toClient(KingJudgmentFlashPayload.TYPE, KingJudgmentFlashPayload.STREAM_CODEC);
        toClient(HordeIntensityPayload.TYPE, HordeIntensityPayload.STREAM_CODEC);
        toClient(BileDigestionRecipesPayload.TYPE, BileDigestionRecipesPayload.STREAM_CODEC);
        toClient(ThrowbackZonePayload.TYPE, ThrowbackZonePayload.STREAM_CODEC);
        toClient(DriftPayload.TYPE, DriftPayload.STREAM_CODEC);
        toClient(AntTransitPayload.TYPE, AntTransitPayload.STREAM_CODEC);
        toClient(ElythiaEchoTestPayload.TYPE, ElythiaEchoTestPayload.STREAM_CODEC);
        toClient(ElythiaEventPayload.TYPE, ElythiaEventPayload.STREAM_CODEC);
        toClient(ThoraxisEventPayload.TYPE, ThoraxisEventPayload.STREAM_CODEC);
        toClient(ThoraxisBubbleUpdatePayload.TYPE, ThoraxisBubbleUpdatePayload.STREAM_CODEC);
        toClient(QueenCagesPayload.TYPE, QueenCagesPayload.STREAM_CODEC);
        toClient(QueenPlatesPayload.TYPE, QueenPlatesPayload.STREAM_CODEC);

        toServer(GravityGunPrimaryPayload.TYPE, GravityGunPrimaryPayload.STREAM_CODEC, AntarchyPayloads::handleGravityGunPrimary);
        toServer(PortalGunPrimaryPayload.TYPE, PortalGunPrimaryPayload.STREAM_CODEC, AntarchyPayloads::handlePortalGunPrimary);
        toServer(PortalGunIndicatorRequestPayload.TYPE, PortalGunIndicatorRequestPayload.STREAM_CODEC, PortalGunIndicatorSync::handleRequest);
        toServer(PortalGunResetPayload.TYPE, PortalGunResetPayload.STREAM_CODEC,
                (player, payload) -> PortalGunResetManager.handleInput(player, payload.action()));
        toServer(PortalGunMoonAimPayload.TYPE, PortalGunMoonAimPayload.STREAM_CODEC, PortalGunMoonAimSync::handle);
        toServer(EyeOfStormPrimaryPayload.TYPE, EyeOfStormPrimaryPayload.STREAM_CODEC, AntarchyPayloads::handleEyeOfStormPrimary);
        toServer(OpenGiantFryingPanPayload.TYPE, OpenGiantFryingPanPayload.STREAM_CODEC,
                (player, payload) -> GiantFryingPanItem.openHeldMenu(player));
        toServer(RoyalMountActionPayload.TYPE, RoyalMountActionPayload.STREAM_CODEC, AntarchyPayloads::handleRoyalMountAction);
        toServer(RoyalMountVerticalPayload.TYPE, RoyalMountVerticalPayload.STREAM_CODEC, AntarchyPayloads::handleRoyalMountVertical);
        toServer(GravityGunScrollPayload.TYPE, GravityGunScrollPayload.STREAM_CODEC, AntarchyPayloads::handleGravityGunScroll);
        toServer(StatueBonePosePayload.TYPE, StatueBonePosePayload.STREAM_CODEC, StatueBoneSync::handlePayload);
        toServer(TemporalTunerScrollPayload.TYPE, TemporalTunerScrollPayload.STREAM_CODEC, AntarchyPayloads::handleTemporalTunerScroll);
        toServer(BigBerthaModeCyclePayload.TYPE, BigBerthaModeCyclePayload.STREAM_CODEC, AntarchyPayloads::handleBigBerthaModeCycle);
        toServer(RoyalGuardianSwordModeCyclePayload.TYPE, RoyalGuardianSwordModeCyclePayload.STREAM_CODEC,
                (player, payload) -> handleRoyalGuardianSwordModeCycle(player));
        toServer(ToggleTigerEyeCamouflagePayload.TYPE, ToggleTigerEyeCamouflagePayload.STREAM_CODEC,
                (player, payload) -> handleTigerEyeCamouflageToggle(player));
        toServer(ToggleRoyalInversionPayload.TYPE, ToggleRoyalInversionPayload.STREAM_CODEC,
                (player, payload) -> RoyalAssailantArmorItem.toggleInversion(player));
        toServer(ActivateRoyalKneelPayload.TYPE, ActivateRoyalKneelPayload.STREAM_CODEC,
                (player, payload) -> RoyalKneelManager.activate(player));
        toServer(CommandAntSwarmPayload.TYPE, CommandAntSwarmPayload.STREAM_CODEC,
                (player, payload) -> {
                    if (payload.rideWave()) {
                        AntSwarms.rideWave(player);
                    } else {
                        AntSwarms.command(player);
                    }
                });
        toServer(DiamondMinecartInputPayload.TYPE, DiamondMinecartInputPayload.STREAM_CODEC, AntarchyPayloads::handleDiamondMinecartInput);
        toServer(BrutalflyElytraFlapPayload.TYPE, BrutalflyElytraFlapPayload.STREAM_CODEC, AntarchyPayloads::handleBrutalflyFlap);
        toServer(SpringyBootsLaunchPayload.TYPE, SpringyBootsLaunchPayload.STREAM_CODEC, AntarchyPayloads::handleSpringyBootsLaunch);
        toServer(DorrieJumpInputPayload.TYPE, DorrieJumpInputPayload.STREAM_CODEC, AntarchyPayloads::handleDorrieJumpInput);
        toServer(DorrieChargeJumpPayload.TYPE, DorrieChargeJumpPayload.STREAM_CODEC, AntarchyPayloads::handleDorrieChargeJumpInput);
        toServer(HerculesBeetleJumpInputPayload.TYPE, HerculesBeetleJumpInputPayload.STREAM_CODEC, AntarchyPayloads::handleHerculesBeetleJumpInput);
        toServer(HerculesBeetleFlightTogglePayload.TYPE, HerculesBeetleFlightTogglePayload.STREAM_CODEC,
                AntarchyPayloads::handleHerculesBeetleFlightToggle);
        toServer(HerculesBeetleMountedAttackPayload.TYPE, HerculesBeetleMountedAttackPayload.STREAM_CODEC,
                AntarchyPayloads::handleHerculesBeetleMountedAttack);
        toServer(HerculesBeetleMountedChargePayload.TYPE, HerculesBeetleMountedChargePayload.STREAM_CODEC,
                AntarchyPayloads::handleHerculesBeetleMountedCharge);
        toServer(AntarchyGamePayload.TYPE, AntarchyGamePayload.STREAM_CODEC, AntarchyGameNetworkHandler::handle);
    }

    private AntarchyPayloads() {
    }

    public static List<Clientbound<?>> clientbound() {
        return CLIENTBOUND;
    }

    public static List<Serverbound<?>> serverbound() {
        return SERVERBOUND;
    }

    private static <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type,
                                                                 StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        CLIENTBOUND.add(new Clientbound<>(type, codec));
    }

    private static <T extends CustomPacketPayload> void toServer(CustomPacketPayload.Type<T> type,
                                                                 StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                 BiConsumer<ServerPlayer, T> handler) {
        SERVERBOUND.add(new Serverbound<>(type, codec, handler));
    }

    private static void handleGravityGunPrimary(ServerPlayer player, GravityGunPrimaryPayload payload) {
        if (!(player.getMainHandItem().getItem() instanceof GravityGunItem gravityGunItem)) {
            return;
        }
        gravityGunItem.firePrimary(player.level(), player, player.getMainHandItem());
    }

    private static void handlePortalGunPrimary(ServerPlayer player, PortalGunPrimaryPayload payload) {
        ItemStack stack = payload.offhand() ? player.getOffhandItem() : player.getMainHandItem();
        if (!(stack.getItem() instanceof PortalGunItem portalGunItem)) {
            return;
        }
        portalGunItem.firePrimary(player.level(), player, stack, payload.offhand());
    }

    private static void handleRoyalMountAction(ServerPlayer player, RoyalMountActionPayload payload) {
        if (payload.action() == RoyalMountActionPayload.MOUNT) {
            RoyalMountEntity.tryAssistedMount(player);
            return;
        }
        if (!(player.getVehicle() instanceof RoyalMountEntity mount)) {
            return;
        }
        switch (payload.action()) {
            case RoyalMountActionPayload.FLIGHT_TOGGLE -> mount.toggleMountedFlight(player);
            case RoyalMountActionPayload.BITE -> mount.handleMountedBite(player);
            case RoyalMountActionPayload.SPIT -> mount.handleMountedSpit(player);
            case RoyalMountActionPayload.BEAM -> mount.handleMountedBeam(player);
            case RoyalMountActionPayload.SIGNATURE -> mount.handleMountedSignature(player);
            default -> {
            }
        }
    }

    private static void handleRoyalMountVertical(ServerPlayer player, RoyalMountVerticalPayload payload) {
        if (player.getVehicle() instanceof RoyalMountEntity mount) {
            mount.setRiderAscend(payload.ascend());
            mount.setRiderDescend(payload.descend());
        }
    }

    private static void handleEyeOfStormPrimary(ServerPlayer player, EyeOfStormPrimaryPayload payload) {
        if (!(player.getMainHandItem().getItem() instanceof EyeOfTheStormItem eyeOfTheStormItem)) {
            return;
        }
        eyeOfTheStormItem.firePrimary(player.level(), player, player.getMainHandItem());
    }

    private static void handleGravityGunScroll(ServerPlayer player, GravityGunScrollPayload payload) {
        if (!(player.getMainHandItem().getItem() instanceof GravityGunItem)) {
            return;
        }
        GravityGunItem.adjustHeldDistance(player.getMainHandItem(), payload.distanceDelta());
    }

    private static void handleBigBerthaModeCycle(ServerPlayer player, BigBerthaModeCyclePayload payload) {
        if (!(player.getMainHandItem().getItem() instanceof BigBerthaItem bigBerthaItem)) {
            return;
        }
        bigBerthaItem.tryCycleModeFromInput(player.level(), player, player.getMainHandItem());
    }

    private static void handleTemporalTunerScroll(ServerPlayer player, TemporalTunerScrollPayload payload) {
        if (TemporalTunerItem.isAvailable(player)) {
            TemporalTunerItem.adjust(player, payload.delta());
        }
    }

    private static void handleRoyalGuardianSwordModeCycle(ServerPlayer player) {
        if (!(player.getMainHandItem().getItem() instanceof RoyalGuardianSwordItem sword)) {
            return;
        }
        sword.tryCycleModeFromInput(player.level(), player, player.getMainHandItem());
    }

    private static void handleDiamondMinecartInput(ServerPlayer player, DiamondMinecartInputPayload payload) {
        if (player.getVehicle() instanceof DiamondMinecartEntity cart) {
            cart.onInputReceived(payload.inputFlags());
        }
    }

    private static void handleBrutalflyFlap(ServerPlayer player, BrutalflyElytraFlapPayload payload) {
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestStack.getItem() instanceof BrutalflyElytraItem)) {
            return;
        }
        if (player.isSpectator() || !player.isFallFlying() || player.isPassenger()) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(chestStack)) {
            return;
        }

        BrutalflyElytraFlightHelper.FlapTier tier = BrutalflyElytraFlightHelper.resolveFlapTier(payload.chargeTicks());
        if (tier == BrutalflyElytraFlightHelper.FlapTier.FAIL) {
            return;
        }

        float lift = BrutalflyElytraFlightHelper.liftFor(tier);
        float forwardBoost = BrutalflyElytraFlightHelper.forwardBoostFor(tier);
        Vec3 look = player.getLookAngle();
        Vec3 boost = new Vec3(look.x * forwardBoost, lift, look.z * forwardBoost);
        player.setDeltaMovement(player.getDeltaMovement().add(boost));
        player.needsSync = true;
        PlayerMotionSync.mark(player);
        player.resetFallDistance();
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        chestStack.hurtAndBreak(1, player, EquipmentSlot.CHEST);
        player.getCooldowns().addCooldown(chestStack, BrutalflyElytraFlightHelper.FLAP_COOLDOWN_TICKS);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.9F,
                tier == BrutalflyElytraFlightHelper.FlapTier.PERFECT ? 0.8F : tier == BrutalflyElytraFlightHelper.FlapTier.GOOD ? 0.95F : 1.1F);

        AntarchyNetwork.sendToTrackingAndSelf(player, new BrutalflyElytraAnimationPayload(
                player.getId(),
                BrutalflyElytraFlightHelper.animationTicksFor(tier),
                lift
        ));
    }

    private static void handleSpringyBootsLaunch(ServerPlayer player, SpringyBootsLaunchPayload payload) {
        if (!SpringyBootsItem.isWearingSpringyBoots(player)) {
            return;
        }
        if (player.isSpectator() || player.isPassenger()) {
            return;
        }

        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (player.getCooldowns().isOnCooldown(boots)) {
            return;
        }

        int clampedCharge = Math.min(payload.chargeTicks(), SpringyBootsHelper.CHARGE_TICKS_MAX);
        if (clampedCharge <= 0) {
            return;
        }

        float verticalBoost = SpringyBootsHelper.verticalBoostFor(clampedCharge);
        Vec3 current = player.getDeltaMovement();
        double newX = current.x;
        double newZ = current.z;

        if (payload.sprinting()) {
            Vec3 look = player.getLookAngle();
            newX += look.x * SpringyBootsHelper.SPRINT_FORWARD_BOOST;
            newZ += look.z * SpringyBootsHelper.SPRINT_FORWARD_BOOST;
        }

        player.setDeltaMovement(newX, verticalBoost, newZ);
        player.setPos(player.getX(), player.getY() + 0.001D, player.getZ());
        player.needsSync = true;
        PlayerMotionSync.mark(player);
        player.resetFallDistance();
        player.connection.send(new ClientboundSetEntityMotionPacket(player));

        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS,
                1.0F, 0.6F + (clampedCharge / (float) SpringyBootsHelper.CHARGE_TICKS_MAX) * 0.6F);

        SpringyBootsHelper.protectUntil(player, player.level().getGameTime() + SpringyBootsHelper.FALL_PROTECTION_TICKS);

        player.getCooldowns().addCooldown(boots, SpringyBootsHelper.COOLDOWN_TICKS);
    }

    private static void handleDorrieJumpInput(ServerPlayer player, DorrieJumpInputPayload payload) {
        if (!(player.getVehicle() instanceof DorrieEntity dorrie)) {
            return;
        }
        dorrie.setPressingJump(payload.pressing());
    }

    private static void handleDorrieChargeJumpInput(ServerPlayer player, DorrieChargeJumpPayload payload) {
        if (!(player.getVehicle() instanceof DorrieEntity dorrie)) {
            return;
        }
        if (payload.pressing()) {
            dorrie.startJumpCharge();
        } else {
            dorrie.releaseJump();
        }
    }

    private static void handleHerculesBeetleJumpInput(ServerPlayer player, HerculesBeetleJumpInputPayload payload) {
        if (player.getVehicle() instanceof HerculesBeetleEntity beetle) {
            beetle.setRiderJumpPressed(payload.pressing());
        }
    }

    private static void handleHerculesBeetleMountedAttack(ServerPlayer player, HerculesBeetleMountedAttackPayload payload) {
        if (player.getVehicle() instanceof HerculesBeetleEntity beetle) {
            beetle.handleMountedRegularAttack(player);
        }
    }

    private static void handleHerculesBeetleFlightToggle(ServerPlayer player, HerculesBeetleFlightTogglePayload payload) {
        if (player.getVehicle() instanceof HerculesBeetleEntity beetle) {
            beetle.toggleMountedFlight(player);
        }
    }

    private static void handleHerculesBeetleMountedCharge(ServerPlayer player, HerculesBeetleMountedChargePayload payload) {
        if (player.getVehicle() instanceof HerculesBeetleEntity beetle) {
            if (payload.cancelled()) {
                beetle.cancelMountedCharge(player);
            } else if (payload.pressing()) {
                beetle.startMountedCharge(player);
            } else {
                beetle.releaseMountedCharge(player);
            }
        }
    }

    private static void handleTigerEyeCamouflageToggle(ServerPlayer player) {
        TigerEyeCamouflageController.ToggleResult result = TigerEyeCamouflageController.toggle(player);
        if (result != TigerEyeCamouflageController.ToggleResult.NO_CHANGE) {
            TigerEyeCamouflageSync.sync(player);
        }

        String messageKey = switch (result) {
            case ACTIVATED -> "message.antarchy.tiger_eye_camouflage.activated";
            case DEACTIVATED -> "message.antarchy.tiger_eye_camouflage.disabled";
            case FULL_SET_REQUIRED -> TigerEyeArmorUtil.countEquippedPieces(player) > 0
                    ? "message.antarchy.tiger_eye_camouflage.full_set_required"
                    : null;
            case INVALID_BLOCK -> "message.antarchy.tiger_eye_camouflage.invalid_block";
            case NO_CHANGE -> null;
        };
        if (messageKey != null) {
            player.sendOverlayMessage(Component.translatable(messageKey));
        }
    }
}
