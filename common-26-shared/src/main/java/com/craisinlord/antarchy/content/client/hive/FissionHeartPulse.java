package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

public final class FissionHeartPulse {
    private static final Identifier BEAT = Antarchy.id("antzilla_heartbeat");
    private static final int REST_TICKS = 22;
    private static int wait;

    private FissionHeartPulse() {
    }

    @Nullable
    static SoundEvent beat() {
        return BuiltInRegistries.SOUND_EVENT.getValue(BEAT);
    }

    public static void tick() {
        HiveCrowd.clientTick();
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused() || --wait > 0 || !CavarynHordeManager.isCavaryn(player.level()) || !player.isHolding(AntarchyObjects.FISSION_HEART.get())) {
            return;
        }
        wait = REST_TICKS;
        SoundEvent beat = beat();
        if (beat != null) {
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), beat, SoundSource.PLAYERS, 0.35F, 1.2F, false);
        }
    }
}
