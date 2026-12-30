package com.craisinlord.antarchy.content.client.vfx;

import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.arcs;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.bolts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.chunks;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.clamp;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.cloud;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.embers;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.floorWave;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.gusts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.star;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntzillaBursts implements VfxPainting {
    private static final double BIG = 2.5D;
    private static final double DIG_SECONDS = 2.0D;
    private static final double FALLS = 12.0D;
    private static final double PULSE_GROWS = 0.25D;

    private final Kind kind;
    private final Vec3 at;
    private final double size;
    private final double seed;
    private int age;

    private AntzillaBursts(Kind kind, Vec3 at, double size) {
        this.kind = kind;
        this.at = at;
        this.size = size;
        this.seed = Math.abs(at.x * 3.1D + at.z * 7.3D) % 1000.0D + 50.0D;
    }

    @Nullable
    static VfxPainting create(String name, Vec3 at, double size) {
        for (Kind kind : Kind.values()) {
            if (kind.name.equals(name)) {
                return new AntzillaBursts(kind, at, size);
            }
        }
        Antarchy.LOGGER.warn("Missing VFX painting {}", name);
        return null;
    }

    @Override
    public Vec3 center() {
        return this.at;
    }

    @Override
    public void tick() {
        this.age++;
    }

    @Override
    public boolean over() {
        return this.age / 20.0D > this.kind.seconds;
    }

    @Override
    public void paint(VfxPen pen, float partialTick) {
        double s = (this.age + partialTick) / 20.0D;
        Vec3 p = this.at;
        switch (this.kind) {
            case IMPACT -> this.impact(pen, s, false);
            case HOT_IMPACT -> this.impact(pen, s, true);
            case BROKEN -> {
                star(pen, p, 4.2D, s, 0.45D);
                if (s < 0.5D) {
                    bolts(pen, p, 0.5D, 1.5D, 4, s, this.seed, false, 1.0D);
                }
                embers(pen, p, p.y - FALLS, 12, 15.0D, s, 1.2D, this.seed, 0.34D);
                chunks(pen, p, p.y - FALLS, 5, 9.0D, s, 1.3D, this.seed + 4.0D, 0.38D);
                cloud(pen, "green", p, 5, 1.8D, s, 0.7D, this.seed);
            }
            case CRACK -> {
                star(pen, p, 1.8D * this.size, s, 0.25D);
                embers(pen, p, p.y - FALLS, 4, 8.0D, s, 0.6D, this.seed, 0.2D);
            }
            case SPARK -> embers(pen, p, p.y - FALLS, 4, 7.0D * this.size, s, 0.4D, this.seed, 0.18D);
            case STAR -> star(pen, p, this.size, s, 0.3D);
            case PULSE -> this.pulse(pen, s);
            case FEED -> {
                star(pen, p.add(0.0D, 0.6D, 0.0D), 1.4D * this.size, s, 0.45D);
                embers(pen, p.add(0.0D, 0.6D, 0.0D), p.y, 6, 4.0D, s, 0.7D, this.seed, 0.14D);
            }
            case HEART -> {
                double grown = Math.min(1.0D, s / DIG_SECONDS);
                for (int i = 0; i < 3; i++) {
                    Vec3 around = p.add(Math.cos(i * 2.1D) * 6.0D * grown, 0.8D, Math.sin(i * 2.1D) * 6.0D * grown);
                    arcs(pen, around, 2.0D + grown * 1.6D, s + i * 0.2D, i + 3.0D);
                }
                bolts(pen, p.add(0.0D, 0.6D, 0.0D), 0.2D, 0.7D, 2, s, 12.0D, true, 1.0D);
                pen.at("glow", p.add(0.0D, 0.4D, 0.0D)).size(14.0D * grown).flat().alpha(grown).draw();
            }
        }
    }

    private void pulse(VfxPen pen, double s) {
        Vec3 p = this.at.add(0.0D, 0.3D, 0.0D);
        double grown = clamp(s / PULSE_GROWS);
        double front = this.size * (1.0D - (1.0D - grown) * (1.0D - grown));
        double fade = clamp((this.kind.seconds - s) / (this.kind.seconds - PULSE_GROWS));
        if (front < 0.5D) {
            return;
        }
        pen.at("glow", p).size(front).alpha(0.35D * fade).draw();
        pen.at("wave_128", p).size(front * 1.07D).alpha(fade).draw();
        pen.at("wave_128", p).size(front * 1.07D).flat().alpha(fade).draw();
        for (int i = 0; i < 3; i++) {
            double turn = i * Math.PI / 3.0D;
            pen.at("ring_128", p).size(front).facing(new Vec3(Math.cos(turn), 0.0D, Math.sin(turn))).alpha(0.6D * fade).draw();
        }
        bolts(pen, p, front - 2.0D, 2.0D + this.size * 0.08D, pen.count(18), s, this.seed, true, fade);
        gusts(pen, this.at, 14, this.size * 4.0D, s, 0.9D, this.seed + 30.0D);
    }

    private void impact(VfxPen pen, double s, boolean hot) {
        Vec3 p = this.at;
        boolean big = this.size >= BIG;
        if (hot) {
            star(pen, p.add(0.0D, this.size * 0.7D, 0.0D), this.size * 1.5D, s, 0.4D);
            cloud(pen, "green", p, 6, this.size * 1.1D, s, 0.9D, this.seed);
            embers(pen, p, p.y, 7, 9.0D + this.size * 2.0D, s, 1.1D, this.seed, 0.22D + this.size * 0.05D);
        }
        if (this.size >= 1.0D) {
            cloud(pen, "ash", p, big ? 10 : 5, this.size * 1.25D, s - (hot ? 0.12D : 0.0D), 1.1D, this.seed + 3.0D);
            chunks(pen, p, p.y, big ? 10 : 4, 5.0D + this.size * 1.4D, s, 1.4D, this.seed + 9.0D, 0.28D + this.size * 0.09D);
            floorWave(pen, hot ? "wave_128" : "dust_ring_128", p.add(0.0D, 0.18D, 0.0D), this.size * 3.0D, s, 0.55D, 0.9D);
        }
        if (big) {
            gusts(pen, p, 10, 22.0D + this.size * 3.0D, s, 0.9D, this.seed + 20.0D);
        }
    }

    private enum Kind {
        IMPACT("antzilla_impact", 1.5D),
        HOT_IMPACT("antzilla_hot_impact", 1.5D),
        BROKEN("antzilla_broken", 1.4D),
        CRACK("antzilla_crack", 0.7D),
        SPARK("antzilla_spark", 0.5D),
        STAR("antzilla_star", 0.35D),
        PULSE("antzilla_pulse", 1.1D),
        FEED("antzilla_feed", 0.8D),
        HEART("antzilla_heart", DIG_SECONDS);

        private final String name;
        private final double seconds;

        Kind(String name, double seconds) {
            this.name = name;
            this.seconds = seconds;
        }
    }
}
