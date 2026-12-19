package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class BossThemeHandler {
    private static final double FULL_RADIUS = 64.0D;
    private static final double SILENT_RADIUS = 96.0D;
    private static final float VOLUME = 0.7F;
    private static final float FADE_PER_TICK = 1.0F / 40.0F;
    private static final int SEARCH_TICKS = 10;
    @Nullable
    private static ThemeSound playing;
    @Nullable
    private static Mob boss;
    @Nullable
    private static Theme theme;
    private static int searchIn;
    private static float gain;

    private BossThemeHandler() {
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
        if (boss != null && (boss.isRemoved() || boss.level() != minecraft.level || themeOf(boss) != theme)) {
            boss = null;
            searchIn = 0;
        }
        if (--searchIn <= 0) {
            boss = nearest(minecraft);
            if (boss != null) {
                theme = themeOf(boss);
            }
            searchIn = SEARCH_TICKS;
        }
        float reach = boss == null ? 0.0F : reach(Math.sqrt(boss.distanceToSqr(minecraft.player)));
        if (playing == null) {
            if (reach <= 0.0F) {
                return;
            }
            gain = reach;
            if (!start(minecraft, theme.intro, false)) {
                return;
            }
        } else if (!minecraft.getSoundManager().isActive(playing)) {
            if (reach <= 0.0F) {
                stop(minecraft);
                return;
            }
            if (!start(minecraft, theme.loop, true)) {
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
    private static Theme themeOf(Entity entity) {
        if (entity instanceof AntzillaEntity antzilla && antzilla.playsTheme()) {
            return Theme.ANTZILLA;
        }
        if (entity instanceof BrutalflyEntity brutalfly && brutalfly.playsTheme()) {
            return Theme.BRUTALFLY;
        }
        return null;
    }

    private static boolean canPlay(Mob mob) {
        Theme wanted = themeOf(mob);
        return wanted != null && (playing == null || wanted == theme);
    }

    @Nullable
    private static Mob nearest(Minecraft minecraft) {
        Mob best = null;
        double closest = SILENT_RADIUS * SILENT_RADIUS;
        for (Mob boss : minecraft.level.getEntitiesOfClass(Mob.class,
                minecraft.player.getBoundingBox().inflate(SILENT_RADIUS), BossThemeHandler::canPlay)) {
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

    private enum Theme {
        ANTZILLA(AntarchySoundEvents.ANTZILLA_THEME_INTRO, AntarchySoundEvents.ANTZILLA_THEME_LOOP),
        BRUTALFLY(AntarchySoundEvents.BRUTALFLY_THEME_INTRO, AntarchySoundEvents.BRUTALFLY_THEME_LOOP);

        private final Supplier<SoundEvent> intro;
        private final Supplier<SoundEvent> loop;

        Theme(Supplier<SoundEvent> intro, Supplier<SoundEvent> loop) {
            this.intro = intro;
            this.loop = loop;
        }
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
