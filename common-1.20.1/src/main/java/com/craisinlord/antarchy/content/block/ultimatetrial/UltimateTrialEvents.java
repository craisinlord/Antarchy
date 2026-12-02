package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.UltimateTrialEventPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class UltimateTrialEvents {
    public static final int TRIAL_SPAWNER_SPAWN_PARTICLES = 3011;
    public static final int TRIAL_SPAWNER_SPAWN_MOB_AT = 3012;
    public static final int TRIAL_SPAWNER_DETECT_PLAYER = 3013;
    public static final int TRIAL_SPAWNER_EJECT_ITEM = 3014;
    public static final int VAULT_ACTIVATE = 3015;
    public static final int VAULT_DEACTIVATE = 3016;
    public static final int VAULT_EJECT_ITEM = 3017;
    public static final int TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS = 3019;
    public static final int TRIAL_SPAWNER_BECOME_OMINOUS = 3020;
    public static final int TRIAL_SPAWNER_SPAWN_ITEM = 3021;
    private static final double BROADCAST_RANGE_SQR = 64.0D * 64.0D;

    private UltimateTrialEvents() {
    }

    public static void send(ServerLevel level, int event, BlockPos pos, int data) {
        UltimateTrialEventPayload payload = new UltimateTrialEventPayload(event, pos, data);
        double x = pos.getX();
        double y = pos.getY();
        double z = pos.getZ();
        for (ServerPlayer player : level.players()) {
            double dx = x - player.getX();
            double dy = y - player.getY();
            double dz = z - player.getZ();
            if (dx * dx + dy * dy + dz * dz < BROADCAST_RANGE_SQR) {
                AntarchyNetwork.sendToPlayer(player, payload);
            }
        }
    }
}
