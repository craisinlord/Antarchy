package com.craisinlord.antarchy.forge.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.client.hud.ScreenTexture;
import com.craisinlord.antarchy.forge.registry.AntarchyForgeMisc;
import com.craisinlord.antarchy.forge.registry.AntarchyForgeSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class DreadClientHandler {
    private static final int FOOTSTEP_MIN_INTERVAL_TICKS = 10;
    private static final int FOOTSTEP_MAX_INTERVAL_TICKS = 22;
    private static final int APPARITION_MIN_DURATION_TICKS = 16;
    private static final int APPARITION_MAX_DURATION_TICKS = 34;
    private static final int LUNGE_MIN_DURATION_TICKS = 10;
    private static final int LUNGE_MAX_DURATION_TICKS = 16;
    private static final ResourceLocation STANDING_SILHOUETTE = Antarchy.id("textures/gui/dread/standing_silhouette.png");
    private static final ResourceLocation CROSSING_SHADOW = Antarchy.id("textures/gui/dread/crossing_shadow.png");
    private static final ResourceLocation LUNGING_FACE = Antarchy.id("textures/gui/dread/lunging_face.png");

    private static int nextSoundTick = 0;
    private static int nextApparitionTick = 0;
    private static int nextFootstepTick = 0;
    private static final List<ApparitionEntry> ACTIVE_APPARITIONS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private DreadClientHandler() {
    }

    private enum ApparitionType {
        PERIPHERAL_SILHOUETTE,
        CROSSING_SHADOW,
        LUNGE_FLASH
    }

    private static final class ApparitionEntry {
        private final ApparitionType type;
        private final float scale;
        private final int lifetime;
        private float xNorm;
        private float yNorm;
        private float xVelocity;
        private float yVelocity;
        private int age;

        private ApparitionEntry(ApparitionType type, float xNorm, float yNorm, float xVelocity, float yVelocity, float scale, int lifetime) {
            this.type = type;
            this.xNorm = xNorm;
            this.yNorm = yNorm;
            this.xVelocity = xVelocity;
            this.yVelocity = yVelocity;
            this.scale = scale;
            this.lifetime = lifetime;
        }

        private void tick() {
            this.age++;
            this.xNorm += this.xVelocity;
            this.yNorm += this.yVelocity;
        }

        private boolean expired() {
            return this.age >= this.lifetime;
        }

        private float alpha() {
            float progress = this.lifetime <= 0 ? 1.0F : (float) this.age / (float) this.lifetime;
            return Mth.clamp(Mth.sin(progress * (float) Math.PI), 0.0F, 1.0F);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            resetState();
            return;
        }
        if (mc.isPaused()) {
            return;
        }

        Player player = mc.player;
        if (!player.isAlive() || player.isRemoved() || player.deathTime > 0 || player.isDeadOrDying() || mc.screen instanceof DeathScreen) {
            resetState();
            return;
        }

        tickApparitions();

        if (!player.hasEffect(AntarchyForgeMisc.DREAD.get())) {
            resetState();
            return;
        }

        if (AntarchySettings.dreadHallucinationSoundsEnabled()) {
            nextSoundTick--;
            if (nextSoundTick <= 0) {
                playHallucinationSound(mc, player);
                nextSoundTick = randomIntervalTicks(
                        AntarchySettings.dreadHallucinationSoundMinInterval(),
                        AntarchySettings.dreadHallucinationSoundMaxInterval()
                );
            }
        } else {
            nextSoundTick = 0;
        }

        nextFootstepTick--;
        if (nextFootstepTick <= 0) {
            if (player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 0.0025D) {
                playFootstepSound(mc, player);
                nextFootstepTick = randomTickInterval(FOOTSTEP_MIN_INTERVAL_TICKS, FOOTSTEP_MAX_INTERVAL_TICKS);
            } else {
                nextFootstepTick = 4;
            }
        }

        if (AntarchySettings.dreadHallucinationMobsEnabled()) {
            nextApparitionTick--;
            if (nextApparitionTick <= 0) {
                spawnApparition(mc, player);
                nextApparitionTick = randomIntervalTicks(
                        AntarchySettings.dreadHallucinationMobMinInterval(),
                        AntarchySettings.dreadHallucinationMobMaxInterval()
                );
            }
        } else {
            nextApparitionTick = 0;
            ACTIVE_APPARITIONS.clear();
        }
    }

    public static void render(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || !player.hasEffect(AntarchyForgeMisc.DREAD.get()) || ACTIVE_APPARITIONS.isEmpty()) {
            return;
        }

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        for (ApparitionEntry entry : ACTIVE_APPARITIONS) {
            float alpha = entry.alpha();
            if (alpha <= 0.01F) {
                continue;
            }

            switch (entry.type) {
                case PERIPHERAL_SILHOUETTE -> renderPeripheralSilhouette(guiGraphics, width, height, entry, alpha);
                case CROSSING_SHADOW -> renderCrossingShadow(guiGraphics, width, height, entry, alpha);
                case LUNGE_FLASH -> renderLungeFlash(guiGraphics, width, height, entry, alpha);
            }
        }
    }

    private static void tickApparitions() {
        Iterator<ApparitionEntry> iterator = ACTIVE_APPARITIONS.iterator();
        while (iterator.hasNext()) {
            ApparitionEntry entry = iterator.next();
            entry.tick();
            if (entry.expired()) {
                iterator.remove();
            }
        }
    }

    private static void playHallucinationSound(Minecraft mc, Player player) {
        Optional<HolderSet.Named<SoundEvent>> tagOpt =
                BuiltInRegistries.SOUND_EVENT.getTag(AntarchyTags.SoundEvents.DREAD_HALLUCINATION_SOUNDS);
        if (tagOpt.isEmpty()) {
            return;
        }

        List<Holder<SoundEvent>> sounds = tagOpt.get().stream().toList();
        if (sounds.isEmpty()) {
            return;
        }

        SoundEvent soundEvent = sounds.get(RANDOM.nextInt(sounds.size())).value();

        Vec3 look = player.getLookAngle();
        double baseAngle = Math.atan2(-look.x, -look.z);
        double spread = (RANDOM.nextDouble() - 0.5D) * Math.PI;
        double angle = baseAngle + spread;
        double distance = 10.0D + RANDOM.nextDouble() * 15.0D;

        double soundX = player.getX() + Math.sin(angle) * distance;
        double soundY = player.getY() + RANDOM.nextDouble() * 4.0D - 1.0D;
        double soundZ = player.getZ() + Math.cos(angle) * distance;

        mc.level.playLocalSound(
                soundX,
                soundY,
                soundZ,
                soundEvent,
                SoundSource.HOSTILE,
                1.0F,
                0.85F + RANDOM.nextFloat() * 0.3F,
                false
        );
    }

    private static void spawnApparition(Minecraft mc, Player player) {
        double roll = RANDOM.nextDouble();
        if (roll < 0.5D) {
            spawnPeripheralSilhouette();
            return;
        }
        if (roll < 0.82D) {
            spawnCrossingShadow();
            return;
        }
        spawnLungeFlash(mc, player);
    }

    private static void spawnPeripheralSilhouette() {
        boolean leftSide = RANDOM.nextBoolean();
        float xNorm = leftSide ? 0.08F + RANDOM.nextFloat() * 0.08F : 0.84F + RANDOM.nextFloat() * 0.08F;
        float yNorm = 0.48F + (RANDOM.nextFloat() - 0.5F) * 0.26F;
        float scale = 0.85F + RANDOM.nextFloat() * 0.4F;
        int lifetime = randomTickInterval(APPARITION_MIN_DURATION_TICKS, APPARITION_MAX_DURATION_TICKS);
        ACTIVE_APPARITIONS.add(new ApparitionEntry(
                ApparitionType.PERIPHERAL_SILHOUETTE,
                xNorm,
                yNorm,
                leftSide ? -0.0015F : 0.0015F,
                0.0F,
                scale,
                lifetime
        ));
    }

    private static void spawnCrossingShadow() {
        boolean leftToRight = RANDOM.nextBoolean();
        float xNorm = leftToRight ? -0.18F : 1.18F;
        float yNorm = 0.38F + RANDOM.nextFloat() * 0.36F;
        float velocity = leftToRight ? 0.04F + RANDOM.nextFloat() * 0.015F : -(0.04F + RANDOM.nextFloat() * 0.015F);
        float scale = 0.9F + RANDOM.nextFloat() * 0.45F;
        int lifetime = randomTickInterval(APPARITION_MIN_DURATION_TICKS, APPARITION_MAX_DURATION_TICKS);
        ACTIVE_APPARITIONS.add(new ApparitionEntry(
                ApparitionType.CROSSING_SHADOW,
                xNorm,
                yNorm,
                velocity,
                0.0F,
                scale,
                lifetime
        ));
    }

    private static void spawnLungeFlash(Minecraft mc, Player player) {
        float xNorm = 0.5F + (RANDOM.nextBoolean() ? -1.0F : 1.0F) * (0.12F + RANDOM.nextFloat() * 0.12F);
        float yNorm = 0.58F + (RANDOM.nextFloat() - 0.5F) * 0.12F;
        float scale = 0.95F + RANDOM.nextFloat() * 0.35F;
        int lifetime = randomTickInterval(LUNGE_MIN_DURATION_TICKS, LUNGE_MAX_DURATION_TICKS);
        ACTIVE_APPARITIONS.add(new ApparitionEntry(
                ApparitionType.LUNGE_FLASH,
                xNorm,
                yNorm,
                0.0F,
                -0.002F,
                scale,
                lifetime
        ));
        mc.level.playLocalSound(
                player.getX(),
                player.getY() + 1.0D,
                player.getZ(),
                AntarchyForgeSounds.NIGHTMARE_BITE.get(),
                SoundSource.HOSTILE,
                0.4F,
                0.88F + RANDOM.nextFloat() * 0.12F,
                false
        );
    }

    private static void playFootstepSound(Minecraft mc, Player player) {
        double soundX = player.getX() + (RANDOM.nextDouble() - 0.5D) * 1.2D;
        double soundY = player.getY() - 0.95D;
        double soundZ = player.getZ() + (RANDOM.nextDouble() - 0.5D) * 1.2D;

        mc.level.playLocalSound(
                soundX,
                soundY,
                soundZ,
                SoundEvents.SILVERFISH_STEP,
                SoundSource.HOSTILE,
                0.45F,
                0.85F + RANDOM.nextFloat() * 0.25F,
                false
        );
    }

    private static void renderPeripheralSilhouette(GuiGraphics guiGraphics, int width, int height, ApparitionEntry entry, float alpha) {
        int bodyWidth = Math.round(width * 0.045F * entry.scale);
        int bodyHeight = Math.round(height * 0.24F * entry.scale);
        int headRise = Math.round(bodyWidth * 0.39F);
        int left = Math.round(entry.xNorm * width) - bodyWidth / 2;
        int top = Math.round(entry.yNorm * height) - bodyHeight / 2 - headRise;
        ScreenTexture.draw(guiGraphics, STANDING_SILHOUETTE, left, top, bodyWidth, bodyHeight + headRise, alpha);
    }

    private static void renderCrossingShadow(GuiGraphics guiGraphics, int width, int height, ApparitionEntry entry, float alpha) {
        int shadowWidth = Math.round(width * 0.22F * entry.scale);
        int shadowHeight = Math.round(height * 0.07F * entry.scale);
        int left = Math.round(entry.xNorm * width) - shadowWidth / 2;
        int top = Math.round(entry.yNorm * height) - shadowHeight / 2;
        ScreenTexture.draw(guiGraphics, CROSSING_SHADOW, left, top, shadowWidth, shadowHeight, alpha);
    }

    private static void renderLungeFlash(GuiGraphics guiGraphics, int width, int height, ApparitionEntry entry, float alpha) {
        int faceWidth = Math.round(width * 0.11F * entry.scale);
        int faceHeight = Math.round(height * 0.12F * entry.scale);
        int left = Math.round(entry.xNorm * width) - faceWidth;
        int top = Math.round(entry.yNorm * height) - faceHeight / 2;
        ScreenTexture.draw(guiGraphics, LUNGING_FACE, left, top, faceWidth * 2, faceHeight / 2 + faceHeight, alpha);
    }

    private static void resetState() {
        ACTIVE_APPARITIONS.clear();
        nextSoundTick = 0;
        nextApparitionTick = 0;
        nextFootstepTick = 0;
    }

    private static int randomIntervalTicks(double minSeconds, double maxSeconds) {
        double seconds = minSeconds + RANDOM.nextDouble() * Math.max(0.0D, maxSeconds - minSeconds);
        return Math.max(1, (int) (seconds * 20.0D));
    }

    private static int randomTickInterval(int minTicks, int maxTicks) {
        return minTicks + RANDOM.nextInt(Math.max(1, maxTicks - minTicks + 1));
    }
}
