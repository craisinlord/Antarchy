package com.craisinlord.antarchy.content.client.vfx;

import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.airWave;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.arcs;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.bolt;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.bolts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.chunks;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.clamp;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.embers;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.gusts;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.rnd;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.star;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.unit;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.wrap;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCharge;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaPart;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import com.craisinlord.antarchy.content.entity.antzilla.HiveOfferingEntity;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class AntzillaPainting<T extends Entity> implements VfxPainting {
    protected final T entity;

    private AntzillaPainting(T entity) {
        this.entity = entity;
    }

    @Nullable
    static VfxPainting follow(Entity entity) {
        if (entity instanceof AntzillaEntity boss) {
            return new Boss(boss);
        }
        if (entity instanceof AntzillaMissileEntity missile) {
            return new Missile(missile);
        }
        if (entity instanceof HiveOfferingEntity food) {
            return new Food(food);
        }
        return entity instanceof AntzillaCarcassEntity carcass ? new Carcass(carcass) : null;
    }

    @Override
    public Vec3 center() {
        return this.entity.position();
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean over() {
        return this.entity.isRemoved();
    }

    protected final double clock(float partialTick) {
        return (this.entity.level().getGameTime() % 24000L + partialTick) / 20.0D;
    }

    private static final class Boss extends AntzillaPainting<AntzillaEntity> {
        private static final double FIRES = 4.5D;
        private static final double FIRES_SLOW = 5.55D;
        private static final double CHARGES_FROM = 0.5D;
        private static final double FAST = 12.0D;
        private static final double BIG_SHOT_RADIUS = 5.0D;
        private static final int PULSES = 3;
        private static final double PULSE_FIRST = 2.6D;
        private static final double PULSE_GAP = 1.6D;
        private static final double PULSE_GATHERS = 0.7D;
        private static final double TRANCE_ENDS = 14.6D;
        private static final double SWAT_REACH = 9.5D;
        private static final double SWAT_SWINGS = 1.65D;
        private static final double SWING_SECONDS = 0.32D;
        private static final double[] BEATS = {0.9D, 1.7D, 2.4D, 2.9D, 3.3D};

        private Vec3 pos = Vec3.ZERO;
        private Vec3 ahead = new Vec3(0.0D, 0.0D, 1.0D);
        private Vec3 side = new Vec3(-1.0D, 0.0D, 0.0D);

        private Boss(AntzillaEntity boss) {
            super(boss);
        }

        private Vec3 point(double right, double up, double ahead) {
            return this.pos.add(this.way(right, up, ahead));
        }

        private Vec3 way(double right, double up, double ahead) {
            return this.side.scale(right).add(this.ahead.scale(ahead)).add(0.0D, up, 0.0D);
        }

        private Vec3 mouth() {
            Vec3 seen = this.entity.mouthOffset();
            return seen != null ? this.pos.add(seen) : this.point(0.0D, AntzillaEntity.LASER_MOUTH_UP, AntzillaEntity.LASER_MOUTH_AHEAD);
        }

        @Override
        public void paint(VfxPen pen, float partialTick) {
            AntzillaEntity boss = this.entity;
            AntzillaAction action = boss.action();
            if (action == AntzillaAction.BURIED) {
                return;
            }
            double now = BossClock.renderTime(partialTick);
            double time = boss.actionTime(now);
            double clock = this.clock(partialTick);
            double facing = boss.facingAngle();
            this.pos = boss.getPosition(partialTick);
            this.ahead = new Vec3(Math.sin(facing), 0.0D, Math.cos(facing));
            this.side = new Vec3(-Math.cos(facing), 0.0D, Math.sin(facing));
            this.rushing(pen, clock);
            this.rings(pen, now, clock);
            this.opening(pen, boss.openingAt(now), clock);
            this.charges(pen, clock);
            switch (action) {
                case EMERGE -> this.roar(pen, time - 8.0D, 1.6D, false);
                case ROAR -> this.roar(pen, time - 0.4D, 1.2D, false);
                case SWAT -> this.swat(pen, time, 1.0D);
                case SWAT_LEFT -> this.swat(pen, time, -1.0D);
                case CHARGE -> this.crouch(pen, time);
                case CHARGE_LOOKBACK -> {
                    this.crouch(pen, time);
                    this.swat(pen, time - 4.6D, 1.0D);
                }
                case CHARGE_LOOKBACK_LEFT -> {
                    this.crouch(pen, time);
                    this.swat(pen, time - 4.6D, -1.0D);
                }
                case GRAB -> this.grab(pen, time);
                case GRAB_CAUGHT -> star(pen, this.point(1.2D, 1.8D, 12.0D), 2.4D, time - 1.75D, 0.4D);
                case VOLLEY -> this.bigShot(pen, time, clock);
                case PULSE -> this.pulse(pen, time, clock);
                case LASER -> this.laser(pen, time, FIRES, clock, partialTick);
                case LASER_SLOW -> this.laser(pen, time, FIRES_SLOW, clock, partialTick);
                case MISFIRE -> this.down(pen, time, clock);
                case SCREAM -> {
                    this.roar(pen, time - 1.6D, 1.4D, true);
                    this.trance(pen, time, clock);
                }
                default -> {
                }
            }
        }

        private void rushing(VfxPen pen, double clock) {
            AntzillaEntity boss = this.entity;
            double vx = (boss.getX() - boss.xo) * 20.0D;
            double vz = (boss.getZ() - boss.zo) * 20.0D;
            double speed = Math.hypot(vx, vz);
            if (speed < FAST || boss.action() == AntzillaAction.EMERGE) {
                return;
            }
            Vec3 back = new Vec3(-vx / speed, 0.0D, -vz / speed);
            Vec3 beside = new Vec3(-back.z, 0.0D, back.x);
            double k = clamp((speed - FAST) / 14.0D);
            int streaks = pen.count(14);
            for (int i = 0; i < streaks; i++) {
                double u = wrap(clock * 2.6D + rnd(i + 3));
                double w = (i % 2 == 0 ? -1.0D : 1.0D) * (5.0D + rnd(i) * 5.0D);
                pen.at("wind", this.pos.add(beside.scale(w)).add(back.scale(-12.0D + u * 26.0D)).add(0.0D, 1.0D + rnd(i + 9) * 9.0D, 0.0D))
                        .size(4.4D, 0.8D).along(back).alpha(k * Math.sin(u * Math.PI)).draw();
            }
            int puffs = pen.count(12);
            for (int i = 0; i < puffs; i++) {
                double u = wrap(clock * 1.5D + rnd(i + 21));
                double w = (i % 2 == 0 ? -1.0D : 1.0D) * (6.0D + rnd(i + 4) * 4.0D);
                pen.at("ash", this.pos.add(beside.scale(w)).add(back.scale(2.0D + u * 14.0D)).add(0.0D, 0.8D + u * 1.6D, 0.0D))
                        .size(1.0D + u * 1.4D).frame(u).alpha(k).draw();
            }
        }

        private void rings(VfxPen pen, double now, double clock) {
            for (GroundMark ring : this.entity.groundMarks()) {
                if (ring.shape() != GroundMark.Shape.RING || now < ring.strike()) {
                    continue;
                }
                double front = ring.front(now);
                double most = ring.reach();
                if (front <= 0.0D || front >= most) {
                    continue;
                }
                double fade = 1.0D - front / most * 0.55D;
                Vec3 at = ring.center();
                pen.at("wave_128", at.x, at.y + 0.3D, at.z).size(front * 1.07D).flat().alpha(fade).draw();
                int puffs = pen.count(12);
                for (int i = 0; i < puffs; i++) {
                    double a = i * Mth.TWO_PI / puffs + ring.strike() % 100L;
                    double u = wrap(clock * 2.0D + rnd(i));
                    pen.at("ash", at.x + Math.cos(a) * (front - 0.9D), at.y + 0.5D + u * 0.5D, at.z + Math.sin(a) * (front - 0.9D))
                            .size(0.9D).frame(0.15D + u * 0.6D).alpha(fade).draw();
                }
            }
        }

        private void opening(VfxPen pen, AntzillaAction.Opening opening, double clock) {
            List<AntzillaPart> parts = switch (opening) {
                case CLAWS -> List.of(AntzillaPart.RIGHT_CLAW, AntzillaPart.LEFT_CLAW);
                case RIGHT_CLAW -> List.of(AntzillaPart.RIGHT_CLAW);
                case SPIKES -> List.of(AntzillaPart.SPIKES);
                case HEAD, ALL -> List.of(AntzillaPart.HEAD);
                case NONE, CHEST -> List.of();
            };
            for (AntzillaPart part : parts) {
                Vec3 c = this.entity.partPosition(part).subtract(this.entity.position()).add(this.pos).add(0.0D, 1.3D, 0.0D);
                int sparks = pen.count(5);
                for (int i = 0; i < sparks; i++) {
                    double u = wrap(clock * 0.9D + i / (double) sparks);
                    pen.at("ember", c.x + (rnd(i + 2) - 0.5D) * 3.0D, c.y + 0.5D + u * 3.6D, c.z + (rnd(i + 7) - 0.5D) * 3.0D).size(0.2D, 0.45D)
                            .alpha(1.0D - u).draw();
                }
                pen.at("pulse", c).size(2.2D).frame(wrap(clock * 1.27D)).draw();
            }
        }

        private void charges(VfxPen pen, double clock) {
            if (this.entity.charged(AntzillaCharge.CLAWS)) {
                this.crackle(pen, this.partPoint(AntzillaPart.RIGHT_CLAW), clock, 11.0D);
                this.crackle(pen, this.partPoint(AntzillaPart.LEFT_CLAW), clock, 31.0D);
            }
            if (this.entity.charged(AntzillaCharge.FEET)) {
                this.crackle(pen, this.partPoint(AntzillaPart.RIGHT_LEG), clock, 53.0D);
                this.crackle(pen, this.partPoint(AntzillaPart.LEFT_LEG), clock, 71.0D);
            }
            if (this.entity.charged(AntzillaCharge.JAWS)) {
                this.crackle(pen, this.mouth(), clock, 97.0D);
            }
        }

        private Vec3 partPoint(AntzillaPart part) {
            return this.entity.partPosition(part).subtract(this.entity.position()).add(this.pos).add(0.0D, 1.3D, 0.0D);
        }

        private void crackle(VfxPen pen, Vec3 at, double clock, double seed) {
            pen.at("glow", at).size(2.4D + Math.sin(clock * 5.0D + seed) * 0.3D).alpha(0.45D).draw();
            bolts(pen, at, 0.8D, 1.6D, 3, clock, seed, false, 1.0D);
            arcs(pen, at, 1.9D, clock, seed);
        }

        private void roar(VfxPen pen, double s, double length, boolean upward) {
            if (s < 0.0D || s > length + 0.8D) {
                return;
            }
            Vec3 mouth = this.mouth();
            Vec3 out = this.way(0.0D, upward ? 1.0D : 0.12D, 1.0D).normalize();
            for (int i = 0; i < 4; i++) {
                double q = s - i * length / 4.0D;
                airWave(pen, "ring_128", mouth.add(out.scale(2.0D + q * 12.0D)), out, 11.0D, q, 0.9D, 0.6D);
            }
            for (int i = 0; i < 2; i++) {
                gusts(pen, this.point(0.0D, 0.4D, 0.0D), 9, 46.0D, s - i * length / 2.0D, 0.9D, 60.0D + i * 9.0D);
            }
        }

        private void swat(VfxPen pen, double time, double side) {
            this.slice(pen, time - SWAT_SWINGS, 0.8D * side, -0.7D * side, SWAT_REACH, 2.5D, -1.0D);
        }

        private void slice(VfxPen pen, double s, double from, double to, double reach, double low, double forward) {
            if (s < 0.0D || s > 0.6D) {
                return;
            }
            double lead = clamp(s / SWING_SECONDS);
            double turn = Math.signum(to - from);
            int streaks = pen.count(14);
            for (int k = 0; k < streaks; k++) {
                double f = lead - k * 0.045D;
                if (f < 0.0D) {
                    break;
                }
                double a = Mth.lerp(f, from, to);
                double q = reach + (rnd(k + 2) - 0.6D) * 5.0D;
                pen.at("wind", this.point(Math.sin(a) * q, low + rnd(k + 6) * 3.5D, Math.cos(a) * q * forward)).size(3.4D, 0.85D)
                        .along(this.way(Math.cos(a) * turn, 0.0D, -Math.sin(a) * turn * forward))
                        .alpha((1.0D - k / 16.0D) * clamp((0.6D - s) * 5.0D)).draw();
            }
        }

        private void crouch(VfxPen pen, double time) {
            if (time < 1.2D || time > 2.9D) {
                return;
            }
            int puffs = pen.count(8);
            for (int i = 0; i < puffs; i++) {
                double q = wrap(time * 1.6D + rnd(i));
                double a = i * Mth.TWO_PI / puffs;
                pen.at("ash", this.point(Math.cos(a) * 9.0D, 0.6D + q, Math.sin(a) * 8.0D)).size(0.7D + q * 0.7D).frame(q).draw();
            }
        }

        private void grab(VfxPen pen, double time) {
            Vec3 claw = this.point(2.2D, 7.6D, 12.0D);
            for (int i = 1; i <= 2; i++) {
                star(pen, claw, 2.4D, time - i * 0.25D, 0.2D);
                embers(pen, claw, this.pos.y, 4, 7.0D, time - i * 0.25D, 0.4D, i * 23.0D, 0.18D);
            }
            double s = time - 1.5D;
            if (s <= 0.0D || s >= 0.5D) {
                return;
            }
            int streaks = pen.count(8);
            for (int i = 0; i < streaks; i++) {
                pen.at("wind", this.point((rnd(i) - 0.5D) * 5.0D, 1.0D + rnd(i + 4) * 3.4D, 3.0D + s * 22.0D + rnd(i + 8) * 6.0D)).size(3.0D, 0.7D)
                        .along(this.ahead).alpha(1.0D - s * 2.0D).draw();
            }
        }

        private void pulse(VfxPen pen, double time, double clock) {
            Vec3 heart = this.point(0.0D, 7.0D, 0.0D);
            this.charge(pen, heart, time, 0.2D, PULSE_FIRST, 2.2D, clock);
            for (int i = 1; i < PULSES; i++) {
                double bursts = PULSE_FIRST + PULSE_GAP * i;
                this.charge(pen, heart, time, bursts - PULSE_GATHERS, bursts, 2.2D, clock);
            }
        }

        private void bigShot(VfxPen pen, double time, double clock) {
            if (time < 4.5D || time > 5.2D) {
                return;
            }
            for (GroundMark mark : this.entity.groundMarks()) {
                if (mark.shape() == GroundMark.Shape.CIRCLE && mark.reach() > BIG_SHOT_RADIUS) {
                    this.charge(pen, this.point(0.0D, 9.5D, 5.0D), (time - 4.5D) / 0.7D * 4.0D, 0.0D, 4.0D, 0.7D, clock);
                    return;
                }
            }
        }

        private void charge(VfxPen pen, Vec3 m, double time, double from, double fire, double size, double clock) {
            if (time < from || time > fire) {
                return;
            }
            double ch = clamp((time - from) / (fire - from - 0.5D));
            pen.at("glow", m).size((1.4D + ch * 3.2D) * size).alpha(0.5D + ch * 0.5D).draw();
            if (time > fire - 0.45D) {
                double q = clamp((fire - time) / 0.45D);
                pen.at("wave", m).size(q * 8.0D * size).alpha(0.9D).draw();
                pen.at("pulse", m).size(2.6D * size).frame(0.25D + (1.0D - q) * 0.2D).draw();
                return;
            }
            double rate = 1.1D;
            int pulled = pen.count(6 + (int) Math.round(ch * 8.0D));
            for (int i = 0; i < pulled; i++) {
                double c = time * rate + rnd(i + 11);
                double u = wrap(c);
                Vec3 d = unit(i * 3.7D + Math.floor(c) * 5.0D);
                Vec3 at = m.add(d.scale((9.0D * (1.0D - u * u) + 0.4D) * size));
                pen.at("ember", at.x, Math.max(this.pos.y + 0.3D, at.y), at.z).size(0.17D, 0.42D + u * 0.3D).upright(d).alpha(clamp(u * 4.0D)).draw();
            }
            if (ch > 0.25D) {
                bolts(pen, m, (0.6D + ch) * size, (1.0D + ch * 1.5D) * size, 1 + (int) Math.round(ch * 4.0D), clock, 70.0D, false, 1.0D);
            }
            if (ch > 0.5D) {
                arcs(pen, m, (2.2D + ch * 2.2D) * size, clock, 5.0D);
            }
            for (int i = 0; i < BEATS.length; i++) {
                star(pen, m, (1.8D + i * 0.5D) * size, time - from - BEATS[i] * (fire - from) / 4.0D, 0.34D);
            }
            if (ch > 0.7D) {
                for (int i = 0; i < 3; i++) {
                    double a = i * 2.1D + 0.5D;
                    Vec3 d = new Vec3(Math.cos(a) * 0.8D, 0.35D + i * 0.2D, Math.sin(a) * 0.6D).normalize();
                    double length = 4.0D * size * clamp((ch - 0.7D - i * 0.07D) * 8.0D);
                    pen.at("ray", m.add(d.scale(length))).size(length, 0.45D * size).along(d).alpha(0.8D).draw();
                }
            }
        }

        private void laser(VfxPen pen, double time, double fires, double clock, float partialTick) {
            Vec3 m = this.mouth();
            if (this.entity.beam() == null) {
                this.charge(pen, m, time, CHARGES_FROM, fires, 1.5D, clock);
                return;
            }
            Vec3 end = this.pos.add(this.entity.beamEnd(partialTick));
            double length = end.distanceTo(m);
            if (length < 1.0D) {
                return;
            }
            Vec3 dir = end.subtract(m).scale(1.0D / length);
            double s = Math.max(0.0D, time - fires);
            star(pen, m, 6.0D, s, 0.5D);
            pen.at("glow", m).size(5.0D).alpha(0.9D).draw();
            bolts(pen, m, 1.0D, 2.4D, 3, clock, 90.0D, false, 1.0D);
            for (int i = 0; i < 3; i++) {
                double u = wrap(s * 1.3D + i / 3.0D);
                pen.at("wave_128", m.add(dir.scale(u * length))).size(1.6D + Math.sin(u * Math.PI) * 2.2D).facing(dir).alpha(0.9D * (1.0D - u * 0.5D)).draw();
            }
            int crackles = pen.count(5);
            for (int i = 0; i < crackles; i++) {
                double k = Math.floor(clock * 9.0D + i * 0.3D);
                Vec3 at = m.add(dir.scale(rnd(k + i * 31.0D) * length * 0.92D)).add(0.0D, (rnd(k + i) - 0.5D) * 2.4D, 0.0D);
                pen.at(bolt((int) k + i), at).size(1.1D, 2.2D).upright(dir).alpha(0.9D).draw();
            }
            pen.at("burst", end).size(4.4D).frame(0.12D + wrap(clock * 8.0D) * 0.3D).turn(Math.floor(clock * 8.0D) * 40.0D).draw();
            int puffs = pen.count(7);
            for (int i = 0; i < puffs; i++) {
                double u = wrap(clock * 1.9D + rnd(i));
                double a = rnd(i + 5) * Mth.TWO_PI;
                pen.at(i % 3 == 0 ? "ash" : "green", end.x + Math.cos(a) * u * 4.0D, end.y + u * 3.4D, end.z + Math.sin(a) * u * 4.0D)
                        .size(1.2D + u).frame(u).draw();
            }
            for (int i = 0; i < 3; i++) {
                double c = clock * 2.6D + i / 3.0D;
                double k = Math.floor(c) % 1000.0D;
                chunks(pen, end, end.y, 2, 8.0D, wrap(c) * 0.9D, 0.9D, k * 13.0D + i * 50.0D, 0.4D);
                embers(pen, end, end.y, 2, 12.0D, wrap(c) * 0.7D, 0.7D, k * 17.0D + i * 30.0D, 0.28D);
            }
        }

        private void down(VfxPen pen, double time, double clock) {
            if (time < 1.3D || time > 5.2D) {
                return;
            }
            Vec3 neck = this.point(0.0D, 4.0D, 6.5D);
            int puffs = pen.count(4);
            for (int i = 0; i < puffs; i++) {
                double q = wrap(clock * 0.5D + i / (double) puffs);
                pen.at("smoke", neck.x + (rnd(i) - 0.5D) * 2.0D, neck.y + 1.0D + q * 5.0D, neck.z + (rnd(i + 3) - 0.5D) * 2.0D)
                        .size(0.8D + q * 0.9D).frame(q).draw();
            }
            if (wrap(clock * 0.8D) < 0.5D) {
                arcs(pen, neck, 2.0D, clock, 8.0D);
            }
        }

        private void trance(VfxPen pen, double time, double clock) {
            double k = clamp((time - 1.0D) / 2.0D) * clamp((TRANCE_ENDS - time) / 0.6D);
            if (k > 0.05D) {
                bolts(pen, this.point(0.0D, 12.0D, 1.0D), 4.0D, 2.2D, 2, clock, 130.0D, true, k);
                arcs(pen, this.point(0.0D, 6.5D, -6.0D), 4.0D * k, clock, 11.0D);
                double cloud = AntzillaStorm.CLOUD_LIFT - 2.5D;
                for (int i = 0; i < 3; i++) {
                    double c = clock * 0.55D + i / 3.0D;
                    double n = Math.floor(c);
                    double f = (c - n) / 0.16D;
                    if (f < 1.0D) {
                        double a = rnd(n * 5.0D + i) * Mth.TWO_PI;
                        double q = 10.0D + rnd(n * 3.0D + i) * 26.0D;
                        pen.at(bolt((int) n), this.pos.add(Math.cos(a) * q, cloud, Math.sin(a) * q)).size(3.6D, 7.2D)
                                .turn((rnd(n) - 0.5D) * 50.0D).alpha(k * (1.0D - f * 0.5D)).draw();
                    }
                }
            }
            double s = time - 1.7D;
            if (s > 0.0D && s < 1.3D) {
                Vec3 m = this.mouth();
                double length = AntzillaStorm.CLOUD_LIFT * 0.4D * clamp(s * 6.0D);
                pen.at("pillar", m.add(0.0D, length, 0.0D)).size(length, 2.0D * clamp((1.3D - s) * 4.0D)).along(new Vec3(0.0D, 1.0D, 0.0D))
                        .alpha(0.9D).draw();
                star(pen, m, 5.0D, s, 0.5D);
            }
        }
    }

    private static final class Missile extends AntzillaPainting<AntzillaMissileEntity> {
        private static final double RADIUS = 1.7D;
        private static final double STILL = 1.0E-3D;

        private boolean hung;
        private int freed = -1;

        private Missile(AntzillaMissileEntity missile) {
            super(missile);
        }

        @Override
        public void tick() {
            boolean hangs = this.entity.hanging(0.0F) >= 0.0F;
            if (this.hung && !hangs && this.freed < 0) {
                this.freed = this.entity.tickCount;
            }
            this.hung |= hangs;
        }

        @Override
        public void paint(VfxPen pen, float partialTick) {
            AntzillaMissileEntity missile = this.entity;
            AntzillaMissileEntity.Kind kind = missile.kind();
            double clock = this.clock(partialTick);
            Vec3 at = missile.getPosition(partialTick).add(0.0D, AntzillaMissileEntity.ROCK_UP, 0.0D);
            if (kind == AntzillaMissileEntity.Kind.BIG_SHOT) {
                bolts(pen, at, 0.8D, 1.1D, 2, clock, 60.0D, false, 1.0D);
                return;
            }
            if (!kind.rock()) {
                return;
            }
            if (this.freed >= 0) {
                star(pen, at, 5.0D, (missile.tickCount - this.freed + partialTick) / 20.0D, 0.3D);
            }
            boolean dud = kind == AntzillaMissileEntity.Kind.DUD;
            if (dud) {
                bolts(pen, at, 1.1D, 0.9D, 2, clock, 20.0D, false, 1.0D);
            }
            if (dud && missile.waiting()) {
                pen.at("pulse", at).size(3.0D).frame(wrap(clock * 1.1D)).draw();
            }
            Vec3 moved = new Vec3(missile.getX() - missile.xo, missile.getY() - missile.yo, missile.getZ() - missile.zo);
            if (moved.lengthSqr() < STILL || dud && !missile.sentBack()) {
                return;
            }
            this.tail(pen, at, moved.normalize().scale(-1.0D), clock, missile.getId() % 97);
        }

        private void tail(VfxPen pen, Vec3 at, Vec3 back, double clock, double seed) {
            pen.at("glow", at).size(RADIUS * 2.2D).alpha(0.14D).draw();
            pen.at("ray", at.add(back.scale(RADIUS * 4.5D))).size(RADIUS * 4.0D, RADIUS * 0.9D).along(back).alpha(0.7D).draw();
            int puffs = pen.count(5);
            for (int i = 0; i < puffs; i++) {
                double u = wrap(clock * 2.6D + i / (double) puffs);
                pen.at("green", at.add(back.scale(RADIUS * (1.0D + u * 5.0D)))
                                .add((rnd(i + seed) - 0.5D) * RADIUS * 0.8D, 0.0D, (rnd(i * 2 + seed) - 0.5D) * RADIUS * 0.8D))
                        .size(RADIUS * (0.75D - u * 0.35D)).frame(0.1D + u * 0.85D).draw();
            }
            int sparks = pen.count(3);
            for (int i = 0; i < sparks; i++) {
                double u = wrap(clock * 1.9D + i / (double) sparks);
                pen.at("ember", at.add(back.scale(RADIUS * (2.0D + u * 8.0D)))
                                .add((rnd(i + seed) - 0.5D) * RADIUS * 2.4D, 0.0D, (rnd(i * 5 + seed) - 0.5D) * RADIUS * 2.4D))
                        .size(0.25D, 0.5D).alpha(1.0D - u).draw();
            }
        }
    }

    private static final class Food extends AntzillaPainting<HiveOfferingEntity> {
        private static final double UP = 0.8D;

        private Food(HiveOfferingEntity food) {
            super(food);
        }

        @Override
        public void paint(VfxPen pen, float partialTick) {
            HiveOfferingEntity food = this.entity;
            if (food.team()) {
                return;
            }
            double clock = this.clock(partialTick);
            double size = food.lump() ? 2.0D : 1.0D;
            Vec3 at = food.getPosition(partialTick).add(0.0D, UP * size, 0.0D);
            bolts(pen, at, 1.0D * size, 0.9D * size, 2, clock, food.getId() % 97, false, 1.0D);
            if (food.form() == HiveOfferingEntity.Form.LOOSE) {
                pen.at("pulse", at).size(2.4D * size).frame(wrap(clock * 1.1D)).draw();
            } else {
                pen.at("glow", at).size(2.0D * size).alpha(0.5D).draw();
            }
        }
    }

    private static final class Carcass extends AntzillaPainting<AntzillaCarcassEntity> {
        private static final double FROM = 8.0D;
        private static final double UNTIL = 75.0D;

        private Carcass(AntzillaCarcassEntity carcass) {
            super(carcass);
        }

        @Override
        public void paint(VfxPen pen, float partialTick) {
            double since = this.entity.sinceBlast(partialTick) / 20.0D;
            double k = clamp((since - FROM) / 3.0D) * clamp((UNTIL - since) / 10.0D);
            if (k <= 0.0D) {
                return;
            }
            double clock = this.clock(partialTick);
            Vec3 p = this.entity.position();
            int flecks = pen.count(26);
            for (int i = 0; i < flecks; i++) {
                double u = wrap(clock * (0.05D + rnd(i) * 0.04D) + rnd(i + 8));
                double a = i * 2.4D;
                double q = 4.0D + rnd(i + 2) * 22.0D;
                pen.at("ash_fleck", p.x + Math.sin(a) * q + Math.sin(clock + i) * 0.8D, p.y + 20.0D * (1.0D - u), p.z + Math.cos(a) * q).size(0.22D)
                        .turn(clock * 60.0D + i * 50.0D).alpha(k * clamp(u * 6.0D) * clamp((1.0D - u) * 6.0D)).draw();
            }
            int sparks = pen.count(8);
            for (int i = 0; i < sparks; i++) {
                double u = wrap(clock * 0.22D + rnd(i));
                double a = i * 2.1D + 1.0D;
                double q = 5.0D + rnd(i + 6) * 12.0D;
                pen.at("ember", p.x + Math.sin(a) * q, p.y - 1.0D + u * 6.0D, p.z + Math.cos(a) * q).size(0.12D, 0.26D)
                        .alpha(k * Math.sin(u * Math.PI)).draw();
            }
            if (wrap(clock * 0.45D) < 0.3D) {
                arcs(pen, p.add(0.0D, 3.0D, 0.0D), 3.0D * k, clock, 40.0D);
            }
        }
    }
}
