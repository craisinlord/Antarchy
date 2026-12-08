package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.client.renderer.ElythiaSkyRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class ElythiaFireflyManager {
    private static final long NIGHT_START = 13000L;
    private static final long NIGHT_END = 23000L;
    private static final int SOUND_INTERVAL_MIN = 250;
    private static final int SOUND_INTERVAL_MAX = 450;

    private static int nextSoundTick = SOUND_INTERVAL_MIN;

    private ElythiaFireflyManager() {}

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (!ElythiaSkyRenderer.shouldRender(level)) {
            return;
        }
        ElythiaGroundMist.tick(Minecraft.getInstance(), level, AntarchyObjects.GROUND_MIST.get());
        FungalReserveAtmosphere.tick(level, mc.player);

        long dayTime = level.getOverworldClockTime() % 24000L;
        if (dayTime < NIGHT_START || dayTime > NIGHT_END) {
            return;
        }

        boolean fireflyBiome = level.getBiome(mc.player.blockPosition()).is(AntarchyTags.Biomes.ELYTHIA_FIREFLY_PARTICLE_BIOMES);
        if (AntarchySettings.elythiaFireflyParticlesEnabled() && fireflyBiome) {
            ElythiaFireflies.spawn(level, mc.player, AntarchyObjects.FIREFLY_PARTICLE.get());
        }

        nextSoundTick--;
        if (nextSoundTick <= 0) {
            nextSoundTick = SOUND_INTERVAL_MIN + level.getRandom().nextInt(SOUND_INTERVAL_MAX - SOUND_INTERVAL_MIN + 1);
            Player player = mc.player;
            level.playLocalSound(
                    player.getX(), player.getY(), player.getZ(),
                    AntarchySoundEvents.ELYTHIA_FIREFLY_AMBIENT.get(),
                    SoundSource.AMBIENT,
                    0.6F + level.getRandom().nextFloat() * 0.3F,
                    0.9F + level.getRandom().nextFloat() * 0.2F,
                    false
            );
        }
    }
}
