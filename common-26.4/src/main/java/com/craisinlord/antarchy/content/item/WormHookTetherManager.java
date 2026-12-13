package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.WormHookProjectileEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.WormHookTetherPayload;
import com.craisinlord.antarchy.content.util.WormHookRope;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class WormHookTetherManager {
    private static final double MIN_LEN = 2.0D;
    private static final double REEL_SPEED = 0.12D;
    private static final double REEL_PULL_STRENGTH = 0.16D;
    private static final double BREAK_RANGE_MULTIPLIER = 1.5D;
    private static final double DEFAULT_BREAK_RANGE = 48.0D;
    private static final double SNAP_BUFFER = 4.0D;
    private static final double PULL_CORRECTION = 0.35D;
    private static final double FLYING_SOUND_MIN_SPEED_SQR = 0.1D * 0.1D;
    private static final int FLYING_SOUND_INTERVAL_TICKS = 24;

    private static final Map<UUID, TetherState> TETHERS = new ConcurrentHashMap<>();

    private WormHookTetherManager() {
    }

    public static boolean hasTether(ServerPlayer player) {
        return TETHERS.containsKey(player.getUUID());
    }

    public static WormHookProjectileEntity getHook(ServerPlayer player) {
        TetherState state = TETHERS.get(player.getUUID());
        if (state == null) {
            return null;
        }
        Entity hook = player.level().getEntity(state.hookEntityId);
        return hook instanceof WormHookProjectileEntity wormHook ? wormHook : null;
    }

    public static void launch(ServerPlayer player, WormHookProjectileEntity hook) {
        clear(player);
        TETHERS.put(player.getUUID(), new TetherState(hook.getId()));
        AntarchyNetwork.sendToTrackingAndSelf(player, new WormHookTetherPayload(player.getId(), hook.getId()));
    }

    public static boolean attach(ServerPlayer player, WormHookProjectileEntity hook) {
        TetherState state = TETHERS.get(player.getUUID());
        if (state == null || state.hookEntityId != hook.getId()) {
            return false;
        }

        double dist = player.getEyePosition().distanceTo(hook.position());
        if (dist < MIN_LEN) {
            clear(player);
            return false;
        }

        state.maxLen = Math.max(MIN_LEN, dist);
        state.rope = new WormHookRope(hook.position(), player.getEyePosition());
        return true;
    }

    public static void detach(ServerPlayer player) {
        WormHookProjectileEntity hook = getHook(player);
        clear(player);
        if (hook != null) {
            hook.removeHook();
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    private static void clear(ServerPlayer player) {
        TetherState removed = TETHERS.remove(player.getUUID());
        if (removed != null) {
            AntarchyNetwork.sendToTrackingAndSelf(player, new WormHookTetherPayload(player.getId(), -1));
        }
    }

    public static void tick(ServerPlayer player) {
        TetherState state = TETHERS.get(player.getUUID());
        if (state == null) {
            return;
        }

        WormHookProjectileEntity hook = getHook(player);
        if (!isValid(player, hook, state)) {
            clear(player);
            if (hook != null) {
                hook.removeHook();
            }
            return;
        }

        if (state.rope == null) {
            return;
        }

        boolean reeling = player.isShiftKeyDown();
        if (reeling) {
            state.maxLen = Math.max(MIN_LEN, state.maxLen - REEL_SPEED);
        }

        Vec3 anchor = hook.position();
        Vec3 playerEye = player.getEyePosition();

        state.rope.update(hook, anchor, playerEye, state.maxLen);
        tickFlyingSound(player, state);

        Vec3 pivot = state.rope.getPivot();
        double consumed = state.rope.getConsumedLength();
        double remaining = Math.max(0.5D, state.maxLen - consumed);

        Vec3 toPlayer = playerEye.subtract(pivot);
        double dist = toPlayer.length();
        if (dist < 0.001D) {
            return;
        }

        Vec3 towardPivot = toPlayer.scale(1.0D / dist);

        if (reeling && dist > MIN_LEN) {
            Vec3 pull = towardPivot.scale(-REEL_PULL_STRENGTH);
            Vec3 reelMotion = getWorldMotion(player).add(pull);
            reelMotion = new Vec3(reelMotion.x, Math.clamp(reelMotion.y, -0.6D, 0.6D), reelMotion.z);
            setWorldMotion(player, reelMotion);
            player.syncVelocity = true;
            player.fallDistance = 0;
        }

        if (dist <= remaining) {
            return;
        }

        double overshoot = dist - remaining;
        if (overshoot > SNAP_BUFFER) {
            clear(player);
            hook.removeHook();
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.8F, 0.9F);
            return;
        }

        Vec3 motion = getWorldMotion(player);
        double outward = motion.dot(towardPivot);
        if (outward > 0) {
            motion = motion.subtract(towardPivot.scale(outward));
        }

        Vec3 correction = towardPivot.scale(-overshoot * PULL_CORRECTION);
        Vec3 newMotion = motion.add(correction);
        newMotion = new Vec3(newMotion.x, Math.clamp(newMotion.y, -1.0D, 1.0D), newMotion.z);
        setWorldMotion(player, newMotion);
        player.syncVelocity = true;
        player.fallDistance = 0;
    }

    private static Vec3 getWorldMotion(ServerPlayer player) {
        return GravityRotationUtil.vecPlayerToWorld(player.getDeltaMovement(), GravityApi.getGravityDirection(player));
    }

    private static void setWorldMotion(ServerPlayer player, Vec3 worldMotion) {
        player.setDeltaMovement(GravityRotationUtil.vecWorldToPlayer(worldMotion, GravityApi.getGravityDirection(player)));
    }

    private static void tickFlyingSound(ServerPlayer player, TetherState state) {
        if (state.flyingSoundCooldown > 0) {
            state.flyingSoundCooldown--;
            return;
        }
        if (player.getDeltaMovement().horizontalDistanceSqr() < FLYING_SOUND_MIN_SPEED_SQR) {
            return;
        }
        state.flyingSoundCooldown = FLYING_SOUND_INTERVAL_TICKS;
        player.level().playSound(null, player.blockPosition(), AntarchySoundEvents.WORM_HOOK_FLYING.get(),
                SoundSource.PLAYERS, 0.6F, 1.0F);
    }

    private static boolean isValid(ServerPlayer player, WormHookProjectileEntity hook, TetherState state) {
        double breakRange = (state.rope == null ? DEFAULT_BREAK_RANGE : state.maxLen) * BREAK_RANGE_MULTIPLIER;
        return player.isAlive()
                && hook != null
                && hook.isAlive()
                && !hook.isRemoved()
                && player.level() == hook.level()
                && isHoldingHook(player)
                && player.distanceToSqr(hook) <= breakRange * breakRange;
    }

    private static boolean isHoldingHook(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof WormHookItem
                || player.getOffhandItem().getItem() instanceof WormHookItem;
    }

    private static final class TetherState {
        private final int hookEntityId;
        private double maxLen;
        private WormHookRope rope;
        private int flyingSoundCooldown;

        private TetherState(int hookEntityId) {
            this.hookEntityId = hookEntityId;
        }
    }
}
