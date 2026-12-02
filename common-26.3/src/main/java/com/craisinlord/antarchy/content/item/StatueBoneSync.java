package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.network.StatueBonePosePayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class StatueBoneSync {
    private static final long MAX_AGE_TICKS = 40L;
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Made> MADE = new HashMap<>();

    private static Consumer<Mob> clientCapture = mob -> {
    };

    private StatueBoneSync() {
    }

    public static void bindClientCapture(Consumer<Mob> capture) {
        clientCapture = capture;
    }

    static void captureOnClient(Mob mob) {
        clientCapture.accept(mob);
    }

    public static void handlePayload(ServerPlayer player, StatueBonePosePayload payload) {
        CompoundTag bones = StatueBones.sanitize(payload.bones());
        if (bones == null) {
            return;
        }
        long now = player.level().getGameTime();
        Made made = MADE.get(player.getUUID());
        if (made != null && made.entityId == payload.entityId() && now - made.time <= MAX_AGE_TICKS) {
            MADE.remove(player.getUUID());
            ServerLevel level = player.level().getServer().getLevel(made.dimension);
            if (level != null && level.isLoaded(made.pos) && level.getBlockEntity(made.pos) instanceof StatueBlockEntity statue) {
                statue.setBones(bones);
            }
            return;
        }
        PENDING.put(player.getUUID(), new Pending(payload.entityId(), bones, now));
    }

    @Nullable
    static CompoundTag consumePending(Player player, int entityId) {
        Pending pending = PENDING.remove(player.getUUID());
        if (pending == null || pending.entityId != entityId || player.level().getGameTime() - pending.time > MAX_AGE_TICKS) {
            return null;
        }
        return pending.bones;
    }

    static void recordStatue(Player player, int entityId, Level level, BlockPos pos) {
        MADE.put(player.getUUID(), new Made(entityId, level.dimension(), pos.immutable(), level.getGameTime()));
    }

    private record Pending(int entityId, CompoundTag bones, long time) {
    }

    private record Made(int entityId, ResourceKey<Level> dimension, BlockPos pos, long time) {
    }
}
