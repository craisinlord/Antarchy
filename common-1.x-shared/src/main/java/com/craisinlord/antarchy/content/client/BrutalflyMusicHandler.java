package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

public final class BrutalflyMusicHandler {
    private static final double FULL_RADIUS = 64.0D;
    private static final double SILENT_RADIUS = 96.0D;
    private static final float VOLUME = 0.7F;
    private static final float FADE_PER_TICK = 1.0F / 40.0F;
    private static final int SEARCH_TICKS = 10;
    @Nullable
    private static ThemeSound playing;
    @Nullable
    private static BrutalflyEntity boss;
    private static int searchIn;
    private static float gain;

    private BrutalflyMusicHandler() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.player.isDeadOrDying() || minecraft.screen instanceof DeathScreen) {
            stop(minecraft);
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        if (QueenMusicHandler.isPlaying()) {
            stop(minecraft);
            return;
        }
        if (boss != null && (boss.isRemoved() || boss.level() != minecraft.level || !boss.playsTheme())) {
            boss = null;
            searchIn = 0;
        }
        if (--searchIn <= 0) {
            boss = nearest(minecraft);
            searchIn = SEARCH_TICKS;
        }
        float reach = boss == null ? 0.0F : reach(Math.sqrt(boss.distanceToSqr(minecraft.player)));
        if (playing == null) {
            if (reach <= 0.0F) {
                return;
            }
            gain = reach;
            if (!start(minecraft, AntarchySoundEvents.BRUTALFLY_THEME_INTRO, false)) {
                return;
            }
        } else if (!minecraft.getSoundManager().isActive(playing)) {
            if (reach <= 0.0F) {
                stop(minecraft);
                return;
            }
            if (!start(minecraft, AntarchySoundEvents.BRUTALFLY_THEME_LOOP, true)) {
                stop(minecraft);
                return;
            }
        }
        gain = reach > 0.0F ? reach : Math.max(0.0F, gain - FADE_PER_TICK);
        if (gain <= 0.0F) {
            stop(minecraft);
            return;
        }
        playing.setVolume(VOLUME * gain);
    }

    @Nullable
    private static BrutalflyEntity nearest(Minecraft minecraft) {
        BrutalflyEntity best = null;
        double closest = SILENT_RADIUS * SILENT_RADIUS;
        for (BrutalflyEntity boss : minecraft.level.getEntitiesOfClass(BrutalflyEntity.class,
                minecraft.player.getBoundingBox().inflate(SILENT_RADIUS), BrutalflyEntity::playsTheme)) {
            double distance = boss.distanceToSqr(minecraft.player);
            if (distance < closest) {
                closest = distance;
                best = boss;
            }
        }
        return best;
    }

    private static float reach(double distance) {
        return (float) Mth.clamp(1.0D - (distance - FULL_RADIUS) / (SILENT_RADIUS - FULL_RADIUS), 0.0D, 1.0D);
    }

    private static boolean start(Minecraft minecraft, Supplier<SoundEvent> sound, boolean loop) {
        SoundEvent event = sound.get();
        if (event == null) {
            return false;
        }
        minecraft.getMusicManager().stopPlaying();
        playing = new ThemeSound(event, loop);
        playing.setVolume(VOLUME * gain);
        minecraft.getSoundManager().play(playing);
        BossMusicGate.hold(true);
        return true;
    }

    private static void stop(Minecraft minecraft) {
        boss = null;
        if (playing != null) {
            minecraft.getSoundManager().stop(playing);
            playing = null;
        }
        BossMusicGate.hold(false);
    }

    private static final class ThemeSound extends AbstractTickableSoundInstance {
        private ThemeSound(SoundEvent event, boolean loop) {
            super(event, SoundSource.MUSIC, RandomSource.create());
            this.looping = loop;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = VOLUME;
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
