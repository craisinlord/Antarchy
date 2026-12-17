package com.craisinlord.antarchy.content.client.vfx;

import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.arcs;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.bolts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.clamp;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.rnd;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.star;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.unit;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.wrap;

import com.craisinlord.antarchy.content.client.renderer.KingRenderer;
import com.craisinlord.antarchy.content.entity.king.KingBeamEntity;
import com.craisinlord.anthology.boss.BossClock;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** What gathers in one of his mouths before its beam, and the flash when it fires. */
public final class KingChargePainting implements VfxPainting {
    private static final double SIZE = 0.75D;
    private static final double BIGGER = 0.18D;
    private static final double DRAWS_IN = 0.35D;
    private static final double FLASH = 0.45D;

    private final KingBeamEntity beam;
    private final String folder;
    private final double size;

    private KingChargePainting(KingBeamEntity beam) {
        this.beam = beam;
        this.folder = beam.glimmer() ? "queen_charge/glimmer/" : "king_charge/" + beam.head().name().toLowerCase(Locale.ROOT) + "/";
        this.size = SIZE + beam.half() * BIGGER;
    }

    public static void open(KingBeamEntity beam) {
        if (Minecraft.getInstance().level != null) {
            VfxCanvas canvas = VfxCanvas.follow(Minecraft.getInstance().level, beam, () -> new KingChargePainting(beam));
            if (canvas != null) {
                Minecraft.getInstance().particleEngine.add(canvas);
            }
        }
    }

    @Override
    public Vec3 center() {
        return this.beam.from(1.0F);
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
        Vec3 throat = KingRenderer.throat(this.beam.king(), this.beam.head(), now);
        Vec3 mouth = throat == null ? this.beam.from(partialTick) : throat;
        pen.from(this.folder);
        if (left <= 0.0D) {
            star(pen, mouth, 5.0D * this.size, -left, FLASH);
            return;
        }
        if (this.beam.over(now)) {
            return;
        }
        double length = Math.max(0.1D, (this.beam.fires() - this.beam.began()) / 20.0D);
        double part = clamp(1.0D - left / length);
        pen.at("glow", mouth).size((1.2D + part * 3.2D) * this.size).alpha(0.5D + part * 0.5D).draw();
        if (left < DRAWS_IN) {
            double shut = left / DRAWS_IN;
            pen.at("wave", mouth).size(shut * 8.0D * this.size).alpha(0.9D).draw();
            pen.at("pulse", mouth).size(2.6D * this.size).frame(0.25D + (1.0D - shut) * 0.2D).draw();
            return;
        }
        int pulled = pen.count(5 + (int) Math.round(part * 6.0D));
        for (int i = 0; i < pulled; i++) {
            double cycle = clock * 1.4D + rnd(i + 11);
            double flown = wrap(cycle);
            Vec3 way = unit(i * 3.7D + Math.floor(cycle) * 5.0D);
            pen.at("ember", mouth.add(way.scale((7.0D * (1.0D - flown * flown) + 0.4D) * this.size))).size(0.17D, 0.42D + flown * 0.3D).upright(way)
                    .alpha(clamp(flown * 4.0D)).draw();
        }
        if (part > 0.2D) {
            bolts(pen, mouth, (0.6D + part) * this.size, (1.0D + part * 1.5D) * this.size, 1 + (int) Math.round(part * 2.0D), clock, 70.0D, false, 1.0D);
        }
        if (part > 0.5D) {
            arcs(pen, mouth, (2.0D + part * 2.0D) * this.size, clock, 5.0D);
        }
    }
}
