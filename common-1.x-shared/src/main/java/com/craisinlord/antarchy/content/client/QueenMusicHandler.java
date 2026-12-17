package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

public final class QueenMusicHandler {
    private static final double START_RADIUS = 256.0D;
    private static final double STOP_RADIUS = 320.0D;
    private static final float MUSIC_VOLUME_SCALE = 0.7F;
    private static final float RISE_PER_TICK = 1.0F / 8.0F;
    private static final float FADE_PER_TICK = 1.0F / 60.0F;
    private static final int LINGER_TICKS = 200;
    private static final int SEARCH_TICKS = 10;
    private static QueenMusicSound music;
    private static ClientLevel heardIn;
    private static int quietFor;
    private static float gain;
    private static List<QueenEntity> near = List.of();
    private static int nextSearch;

    private QueenMusicHandler() {
    }

    public static boolean isPlaying() {
        return music != null;
    }

    public static void tick(Minecraft minecraft, Supplier<SoundEvent> soundEventSupplier) {
        if (minecraft.level == null || minecraft.player == null || minecraft.level != heardIn
                || !minecraft.player.isAlive() || minecraft.player.isRemoved()
                || minecraft.player.isDeadOrDying() || minecraft.screen instanceof DeathScreen) {
            stop(minecraft);
            heardIn = minecraft.level;
            near = List.of();
            nextSearch = 0;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        AABB earshot = minecraft.player.getBoundingBox().inflate(STOP_RADIUS);
        if (--nextSearch <= 0) {
            nextSearch = SEARCH_TICKS;
            near = minecraft.level.getEntitiesOfClass(QueenEntity.class, earshot);
        }
        List<QueenEntity> queens = near.stream().filter(entity -> !entity.isRemoved() && entity.getBoundingBox().intersects(earshot)).toList();
        QueenEntity queen = queens.stream()
                .filter(entity -> entity.isQueenMusicActive() || entity.shouldPlayQueenMusic())
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(minecraft.player)))
                .orElse(null);
        if (music == null && queen == null) {
            return;
        }

        float wanted = gain;
        if (queen != null) {
            quietFor = 0;
            wanted = reach(Math.sqrt(queen.distanceToSqr(minecraft.player)));
        } else if (++quietFor > LINGER_TICKS || queens.stream().anyMatch(QueenEntity::isDeadOrDying)) {
            quietFor = LINGER_TICKS;
            wanted = 0.0F;
        }
        gain = wanted > gain ? Math.min(wanted, gain + RISE_PER_TICK) : Math.max(wanted, gain - FADE_PER_TICK);
        if (gain <= 0.0F) {
            stop(minecraft);
            return;
        }

        if (music == null || !minecraft.getSoundManager().isActive(music)) {
            SoundEvent soundEvent;
            try {
                soundEvent = soundEventSupplier.get();
            } catch (RuntimeException exception) {
                return;
            }
            if (soundEvent == null) {
                return;
            }
            minecraft.getMusicManager().stopPlaying();
            music = new QueenMusicSound(soundEvent);
            music.setVolume(gain * MUSIC_VOLUME_SCALE);
            minecraft.getSoundManager().play(music);
        }
        music.setVolume(gain * MUSIC_VOLUME_SCALE);
    }

    private static float reach(double distance) {
        return (float) Mth.clamp(1.0D - (distance - START_RADIUS) / (STOP_RADIUS - START_RADIUS), 0.0D, 1.0D);
    }

    private static void stop(Minecraft minecraft) {
        if (music != null) {
            minecraft.getSoundManager().stop(music);
            music = null;
        }
        quietFor = 0;
        gain = 0.0F;
    }

    private static final class QueenMusicSound extends AbstractTickableSoundInstance {
        private QueenMusicSound(SoundEvent soundEvent) {
            super(soundEvent, SoundSource.MUSIC, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 1.0F;
            this.pitch = 1.0F;
        }

        private void setVolume(float volume) {
            this.volume = volume;
        }

        @Override
        public void tick() {
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
