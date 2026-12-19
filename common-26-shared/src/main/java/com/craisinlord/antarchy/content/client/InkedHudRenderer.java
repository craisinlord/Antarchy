package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.client.hud.ScreenSprite;
import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

public final class InkedHudRenderer {
    private static final double SECONDS = InkedMobEffect.DURATION_TICKS / 20.0D;
    private static final int FRAMES = 6;
    private static final int SPRITE = 16;
    private static final int INK = 0xFF33405F;
    // x, y, size, start, end
    private static final double[][] BLOTS = {
            {0.33D, 0.36D, 0.62D, 0.0D, 6.2D}, {0.72D, 0.26D, 0.5D, 0.04D, 5.9D}, {0.63D, 0.72D, 0.46D, 0.09D, 5.2D}, {0.13D, 0.62D, 0.4D, 0.06D, 4.6D},
            {0.9D, 0.66D, 0.42D, 0.12D, 4.0D}, {0.46D, 0.08D, 0.36D, 0.1D, 3.4D}, {0.1D, 0.14D, 0.34D, 0.15D, 6.1D}, {0.5D, 0.55D, 0.2D, 0.18D, 2.6D}};

    private InkedHudRenderer() {
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        Holder<MobEffect> inked = InkedMobEffect.holder();
        if (player == null || player.isDeadOrDying() || inked == null || !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        MobEffectInstance effect = player.getEffect(inked);
        if (effect == null) {
            return;
        }
        double left = effect.isInfiniteDuration() ? SECONDS : (effect.getDuration() - minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0D;
        double time = left >= SECONDS && effect.getDuration() > InkedMobEffect.DURATION_TICKS || effect.isInfiniteDuration() ? 1.0D : Math.max(0.0D, SECONDS - left);
        TextureAtlas atlas = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        TextureAtlasSprite[] frames = new TextureAtlasSprite[FRAMES];
        for (int i = 0; i < FRAMES; i++) {
            frames[i] = atlas.getSprite(Identifier.withDefaultNamespace("big_smoke_" + i));
        }
        for (int i = 0; i < BLOTS.length; i++) {
            blot(guiGraphics, frames, i, time, guiGraphics.guiWidth(), guiGraphics.guiHeight());
        }
    }

    private static void blot(GuiGraphicsExtractor guiGraphics, TextureAtlasSprite[] frames, int index, double time, int width, int height) {
        double[] blot = BLOTS[index];
        double since = time - blot[3];
        if (since < 0.0D || time > blot[4] + 0.7D) {
            return;
        }
        double pixel = height / 100.0D;
        double radius = blot[2] * height * 0.39D;
        int puffs = Math.max(5, (int) Math.round(Mth.square(radius / pixel / 5.2D) * 1.5D) + 3);
        double slip = height * (0.012D * since + 0.0035D * since * since);
        for (int i = 0; i < puffs; i++) {
            int seed = index * 50 + i;
            double out = Math.sqrt((i + 0.3D) / puffs);
            double age = since - out * 0.12D;
            double wearing = time - blot[4] - (1.0D - out) * 0.35D;
            int frame = wearing > 0.0D ? 3 - Mth.floor(wearing * 12.0D) : Math.min(2 + seed * 7 % 4, Mth.floor(age * 24.0D));
            if (age < 0.0D || frame < 0) {
                continue;
            }
            double angle = i * 2.4D + index;
            double thrown = radius * out * (1.0D - Math.exp(-age * 14.0D));
            double runs = i % 4 == 1 ? height * 0.02D * age * (1.0D + Mth.frac(Math.sin(seed * 12.9898D) * 43758.5453D)) : 0.0D;
            puff(guiGraphics, frames[frame], seed % 4, blot[0] * width + Math.cos(angle) * thrown * 1.1D,
                    blot[1] * height + Math.sin(angle) * thrown * 0.9D + slip + runs, 8.0D * pixel);
        }
    }

    private static void puff(GuiGraphicsExtractor guiGraphics, TextureAtlasSprite sprite, int turns, double x, double y, double half) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float) x, (float) y);
        guiGraphics.pose().rotate(turns * Mth.HALF_PI);
        guiGraphics.pose().scale((float) (half * 2.0D / SPRITE));
        ScreenSprite.draw(guiGraphics, sprite, -SPRITE / 2, -SPRITE / 2, SPRITE, SPRITE, INK);
        guiGraphics.pose().popMatrix();
    }
}
