package com.craisinlord.antarchy.content.client.vfx;

import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.arcs;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.bolts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.clamp;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.rnd;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.star;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.unit;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.wrap;

import com.craisinlord.antarchy.content.client.renderer.QueenRenderer;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class QueenChargePainting implements VfxPainting {
    private static final double SIZE = 0.75D;
    private static final double DRAWS_IN = 0.35D;
    private static final double FLASH = 0.45D;
    private static final double[] BEATS = {0.25D, 0.5D, 0.7D};

    private final QueenBeamEntity beam;
    private final String folder;

    private QueenChargePainting(QueenBeamEntity beam) {
        this.beam = beam;
        this.folder = "queen_charge/" + (beam.isGlimmerEcho() ? "glimmer" : switch (beam.head()) {
            case RIGHT -> "red";
            case LEFT -> "purple";
            case CENTER -> "black";
        }) + "/";
    }

    public static void open(QueenBeamEntity beam) {
        if (Minecraft.getInstance().level != null) {
            VfxCanvas canvas = VfxCanvas.follow(Minecraft.getInstance().level, beam, () -> new QueenChargePainting(beam));
            if (canvas != null) {
                Minecraft.getInstance().particleEngine.add(canvas);
            }
        }
    }

    @Override
    public Vec3 center() {
        return this.beam.position().add(this.beam.start(1.0F));
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean over() {
        return this.beam.isRemoved();
    }

    @Override
    public void paint(VfxPen pen, float partialTick) {
        double now = BossClock.renderTime(partialTick);
        double left = (this.beam.fires() - now) / 20.0D;
        double clock = (now % 24000.0D) / 20.0D;
        Vec3 near = this.beam.getPosition(partialTick).add(this.beam.start(partialTick));
        Vec3 throat = QueenRenderer.throat(this.beam.head(), near, now);
        Vec3 mouth = throat == null ? near : throat;
        pen.from(this.folder);
        if (left <= 0.0D) {
            star(pen, mouth, 5.0D * SIZE, -left, FLASH);
            return;
        }
        double length = Math.max(0.1D, (this.beam.fires() - this.beam.began()) / 20.0D);
        double part = clamp(1.0D - left / length);
        pen.at("glow", mouth).size((1.2D + part * 3.2D) * SIZE).alpha(0.5D + part * 0.5D).draw();
        if (left < DRAWS_IN) {
            double shut = left / DRAWS_IN;
            pen.at("wave", mouth).size(shut * 8.0D * SIZE).alpha(0.9D).draw();
            pen.at("pulse", mouth).size(2.6D * SIZE).frame(0.25D + (1.0D - shut) * 0.2D).draw();
            return;
        }
        int pulled = pen.count(6 + (int) Math.round(part * 8.0D));
        for (int i = 0; i < pulled; i++) {
            double cycle = clock * 1.4D + rnd(i + 11);
            double flown = wrap(cycle);
            Vec3 way = unit(i * 3.7D + Math.floor(cycle) * 5.0D);
            pen.at("ember", mouth.add(way.scale((7.0D * (1.0D - flown * flown) + 0.4D) * SIZE))).size(0.17D, 0.42D + flown * 0.3D).upright(way)
                    .alpha(clamp(flown * 4.0D)).draw();
        }
        if (part > 0.2D) {
            bolts(pen, mouth, (0.6D + part) * SIZE, (1.0D + part * 1.5D) * SIZE, 1 + (int) Math.round(part * 3.0D), clock, 70.0D, false, 1.0D);
        }
        if (part > 0.5D) {
            arcs(pen, mouth, (2.0D + part * 2.0D) * SIZE, clock, 5.0D);
        }
        for (int i = 0; i < BEATS.length; i++) {
            star(pen, mouth, (2.0D + i * 0.8D) * SIZE, (part - BEATS[i]) * length, 0.34D);
        }
    }
}
