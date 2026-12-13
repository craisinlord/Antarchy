package com.craisinlord.antarchy.content.client;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.hud.ScreenTint;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class AntzillaScreenEffects {
    private static final double SEARCH = 160.0D;
    private static final double MELTDOWN_SECONDS = 7.0D;
    private static final double MELTDOWN_PULL = 0.14D;
    private static final double BLAST_PUNCH = 0.2D;
    private static final float BLAST_PUNCH_TICKS = 12.0F;
    private static final float FLASH_TICKS = 14.0F;
    private static final double ROAR_PUNCH = 0.09D;
    private static final double ROAR_REACH = 64.0D;
    private static final double TUNNEL = 0.18D;
    private static final int TINT_COLOUR = 0x7ED23A;
    private static final int TINT_BANDS = 16;
    private static final int RESCAN_TICKS = 20;
    private static final int LOST_BOSS_WATCH_TICKS = 10;

    @Nullable
    private static AntzillaEntity boss;
    @Nullable
    private static AntzillaCarcassEntity carcass;
    private static long lookedAt = -1L;
    private static long scannedAt = Long.MIN_VALUE;
    private static long watchUntil = Long.MIN_VALUE;
    private static double tunnel;
    private static long lastFrame = Util.getMillis();

    private AntzillaScreenEffects() {
    }

    private static void look(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            boss = null;
            carcass = null;
            scannedAt = Long.MIN_VALUE;
            watchUntil = Long.MIN_VALUE;
            return;
        }
        long now = mc.level.getGameTime();
        if (now == lookedAt) {
            return;
        }
        lookedAt = now;
        AABB around = mc.player.getBoundingBox().inflate(SEARCH);
        if (boss != null && (boss.isRemoved() || !boss.isAlive() || boss.level() != mc.level || !around.intersects(boss.getBoundingBox()))) {
            boss = null;
            watchUntil = now + LOST_BOSS_WATCH_TICKS;
        }
        if (carcass != null && (carcass.isRemoved() || carcass.level() != mc.level || !blasting(carcass)
                || !around.intersects(carcass.getBoundingBox()))) {
            carcass = null;
        }
        boolean watching = now <= watchUntil && carcass == null;
        if (!watching && scannedAt != Long.MIN_VALUE && now >= scannedAt && now - scannedAt < RESCAN_TICKS) {
            return;
        }
        scannedAt = now;
        List<AntzillaEntity> bosses = mc.level.getEntitiesOfClass(AntzillaEntity.class, around, AntzillaEntity::isAlive);
        boss = bosses.isEmpty() ? null : bosses.getFirst();
        List<AntzillaCarcassEntity> carcasses = mc.level.getEntitiesOfClass(AntzillaCarcassEntity.class, around,
                AntzillaScreenEffects::blasting);
        carcass = carcasses.isEmpty() ? null : carcasses.getFirst();
    }

    private static boolean blasting(AntzillaCarcassEntity found) {
        float since = found.sinceBlast(0.0F);
        return since >= 0.0F && since < AntzillaCarcassEntity.BLAST_TICKS;
    }

    public static double applyFov(double fov, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        look(mc);
        Player player = mc.player;
        long frame = Util.getMillis();
        double seconds = Math.min(0.1D, (frame - lastFrame) / 1000.0D);
        lastFrame = frame;
        double change = 0.0D;
        boolean held = false;
        if (boss != null && player != null) {
            AntzillaAction action = boss.action();
            double time = boss.actionTime(BossClock.renderTime(partialTick));
            double near = nearness(player.distanceTo(boss), ROAR_REACH);
            if (action == AntzillaAction.MELTDOWN) {
                change -= MELTDOWN_PULL * smooth(time / MELTDOWN_SECONDS) * Math.max(0.4D, near);
            } else if (action == AntzillaAction.ROAR) {
                change += ROAR_PUNCH * near * punch(time - 0.4D);
            } else if (action == AntzillaAction.EMERGE) {
                change += ROAR_PUNCH * 1.5D * near * punch(time - 8.0D);
            }
            held = boss.heldId() == player.getId();
        }
        if (carcass != null && player != null) {
            float since = carcass.sinceBlast(partialTick);
            if (since >= 0.0F && since < BLAST_PUNCH_TICKS) {
                change += BLAST_PUNCH * (1.0F - since / BLAST_PUNCH_TICKS) * Math.max(0.35D, nearness(player.distanceTo(carcass), SEARCH));
            }
        }
        tunnel = Mth.lerp(Math.min(1.0D, seconds * (held ? 4.0D : 12.0D)), tunnel, held ? 1.0D : 0.0D);
        change -= TUNNEL * tunnel;
        if (change == 0.0D) {
            return fov;
        }
        return fov * (1.0D + change * mc.options.fovEffectScale().get());
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        look(mc);
        Player player = mc.player;
        if (player == null || mc.options.hideGui && carcass == null) {
            return;
        }
        double scale = mc.options.screenEffectScale().get();
        if (scale <= 0.0D) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (boss != null && boss.aimedId() == player.getId()) {
            double time = boss.actionTime(BossClock.renderTime(partialTick));
            double fires = boss.action() == AntzillaAction.LASER_SLOW ? 5.55D : 4.5D;
            double strength = boss.beam() != null ? 0.75D : smooth(time / fires) * 0.75D;
            if (boss.action() == AntzillaAction.LASER || boss.action() == AntzillaAction.LASER_SLOW) {
                edges(graphics, width, height, strength * scale);
            }
        }
        if (carcass != null) {
            float since = carcass.sinceBlast(partialTick);
            if (since >= 0.0F && since < FLASH_TICKS) {
                double fade = 1.0D - since / FLASH_TICKS;
                double alpha = fade * fade * Math.max(0.35D, nearness(player.distanceTo(carcass), SEARCH)) * scale;
                int a = Mth.clamp((int) (alpha * 255.0D), 0, 255);
                if (a > 0) {
                    ScreenTint.fill(graphics, 0, 0, width, height, a << 24 | 0xFFFFF0);
                }
            }
        }
    }

    private static void edges(GuiGraphics graphics, int width, int height, double strength) {
        if (strength <= 0.01D) {
            return;
        }
        int depth = (int) (Math.min(width, height) * 0.28D);
        int band = Math.max(1, depth / TINT_BANDS);
        graphics.flush();
        for (int i = 0; i < TINT_BANDS; i++) {
            double fall = 1.0D - i / (double) TINT_BANDS;
            int a = Mth.clamp((int) (strength * fall * fall * 150.0D), 0, 255);
            if (a <= 0) {
                continue;
            }
            int colour = a << 24 | TINT_COLOUR;
            int in = i * band;
            graphics.fill(in, in, width - in, in + band, colour);
            graphics.fill(in, height - in - band, width - in, height - in, colour);
            graphics.fill(in, in + band, in + band, height - in - band, colour);
            graphics.fill(width - in - band, in + band, width - in, height - in - band, colour);
        }
        graphics.flush();
    }

    private static double punch(double since) {
        if (since < 0.0D || since > 1.2D) {
            return 0.0D;
        }
        return since < 0.12D ? since / 0.12D : 1.0D - smooth((since - 0.12D) / 1.08D);
    }

    private static double nearness(double distance, double reach) {
        return Mth.clamp(1.0D - distance / reach, 0.0D, 1.0D);
    }

    private static double smooth(double t) {
        double x = Mth.clamp(t, 0.0D, 1.0D);
        return x * x * (3.0D - 2.0D * x);
    }
}
