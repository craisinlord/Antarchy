package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingGaze {
    /** How far a head turns to fire to the side. */
    static final double MOST_AIM = 70.0D;
    private static final double AIM_SECONDS = 0.16D;
    private static final double[] AIM_SHARE = {0.35D, 0.0D, 0.3D, 0.4D};
    private static final double MOST_YAW = 50.0D;
    private static final double MOST_CROWN_YAW = 24.0D;
    private static final double MOST_UP = 30.0D;
    private static final double MOST_DOWN = 42.0D;
    private static final double MOST_INWARD = 22.0D;
    private static final double FASTEST_TURN = 200.0D;
    private static final double BEHIND = 110.0D;
    private static final double LOST_SLOWER = 3.0D;
    private static final double FADE_SECONDS = 0.15D;
    private static final double DART_SECONDS = 0.45D;
    private static final double AHEAD_SECONDS = 0.7D;
    private static final double TRAIL_SECONDS = 0.6D;
    private static final double CONFER_EVERY = 6.0D;
    private static final double CONFER_FROM = 5.0D;
    private static final double CONFER_UNTIL = 5.6D;
    private static final double CONFER_DROP = 1.5D;
    private static final double QUIET_SECONDS = 1.4D;
    private static final double[] SHARE = {0.15D, 0.2D, 0.25D, 0.4D};

    private final Map<KingHead, Head> heads = new EnumMap<>(KingHead.class);
    private double last = Double.NaN;
    private double busyUntil;

    public KingGaze() {
        for (KingHead head : KingHead.values()) {
            this.heads.put(head, new Head(head));
        }
    }

    /** This head points along its beam until the beam is over. */
    void fires(KingBeamEntity beam) {
        this.heads.get(beam.head()).beam = beam;
    }

    private static boolean driven(KingEntity king, KingHead head, double clock) {
        for (KingTrack track : KingTrack.ALL) {
            KingMove move = king.move(track);
            if (move.drives(head) && move.playing(king.moveTime(track, clock))) {
                return true;
            }
        }
        return false;
    }

    public void update(KingEntity king, float partialTick, Map<KingHead, Sight> sights) {
        double now = (king.tickCount + partialTick) / 20.0D;
        double dt = Double.isNaN(this.last) ? 0.0D : Mth.clamp(now - this.last, 0.0D, 0.1D);
        this.last = now;
        double clock = BossClock.renderTime(partialTick);
        boolean dying = king.isDeadOrDying();
        boolean anyBusy = dying;
        for (Head head : this.heads.values()) {
            head.busy = dying || king.broken(head.head) || driven(king, head.head, clock);
            anyBusy |= head.busy && !king.broken(head.head);
        }
        if (anyBusy) {
            this.busyUntil = now + QUIET_SECONDS;
        }
        boolean confer = now > this.busyUntil && now % CONFER_EVERY >= CONFER_FROM && now % CONFER_EVERY <= CONFER_UNTIL;
        Frame frame = Frame.of(king, partialTick);
        for (Head head : this.heads.values()) {
            head.follow(frame, partialTick, clock, dt);
        }
        for (Head head : this.heads.values()) {
            Sight sight = sights.get(head.head);
            if (sight == null) {
                continue;
            }
            head.faces = sight.yaw();
            Entity foe = king.gazeTarget(head.head);
            if (foe == null) {
                head.forget();
                head.relax(dt);
                continue;
            }
            Vec3 eye = foe.getPosition(partialTick).add(0.0D, foe.getBbHeight() * 0.7D, 0.0D);
            head.remember(foe.getId(), now, eye);
            Vec3 want = frame.local(eye);
            if (head.head == KingHead.FIRE) {
                long beat = (long) Math.floor(now / DART_SECONDS);
                if (beat != head.beat) {
                    head.beat = beat;
                    double lead = AHEAD_SECONDS * (0.5D + 0.5D * Math.sin(beat * 2.3D));
                    head.spot = frame.local(eye.add(head.run(now).scale(lead)));
                }
                want = head.spot;
            }
            if (confer && head.head != KingHead.CROWN && !king.broken(KingHead.CROWN) && sights.containsKey(KingHead.CROWN)) {
                want = sights.get(KingHead.CROWN).mouth().add(0.0D, -CONFER_DROP, 0.0D);
            } else if (confer && head.head == KingHead.CROWN) {
                want = want.add(0.0D, -2.0D * CONFER_DROP, 0.0D);
            }
            head.aim(want, sight, Math.max(0.0D, this.heads.get(KingHead.CROWN).yaw * head.head.sign()), dt);
        }
    }

    public double now() {
        return this.last;
    }

    public Iterable<Head> heads() {
        return this.heads.values();
    }

    public record Sight(Vec3 mouth, double yaw, double pitch) {
        public static Sight of(Vec3 mouth, Vec3 facing) {
            return new Sight(mouth, yaw(facing), pitch(facing));
        }

        private static double yaw(Vec3 way) {
            return Math.toDegrees(Math.atan2(way.x, way.z));
        }

        private static double pitch(Vec3 way) {
            return Math.toDegrees(Math.atan2(-way.y, way.horizontalDistance()));
        }
    }

    private record Frame(Vec3 at, Vec3 forward, Vec3 right) {
        static Frame of(KingEntity king, float partialTick) {
            double radians = Math.toRadians(Mth.rotLerp(partialTick, king.yBodyRotO, king.yBodyRot));
            Vec3 forward = new Vec3(-Math.sin(radians), 0.0D, Math.cos(radians));
            return new Frame(king.getPosition(partialTick), forward, new Vec3(-forward.z, 0.0D, forward.x));
        }

        Vec3 local(Vec3 world) {
            Vec3 d = world.subtract(this.at);
            return new Vec3(d.dot(this.right), d.y, d.dot(this.forward));
        }
    }

    public static final class Head {
        private static final Map<KingHead, Temper> TEMPERS = Map.of(
                KingHead.FIRE, new Temper(0.07D, 0.0D, 3.0D, 7.0D),
                KingHead.CROWN, new Temper(0.35D, -6.0D, 0.0D, 0.0D),
                KingHead.ICE, new Temper(0.75D, 4.0D, 0.0D, 0.0D));

        private final KingHead head;
        private final Temper temper;
        private final String[] bones;
        private final Deque<double[]> trail = new ArrayDeque<>();
        private int target = -1;
        private double faces;
        private double yaw;
        private double pitch;
        private double weight;
        private boolean busy;
        @Nullable
        private KingBeamEntity beam;
        private double aimed;
        private long beat = Long.MIN_VALUE;
        private Vec3 spot = Vec3.ZERO;

        private Head(KingHead head) {
            this.head = head;
            this.temper = TEMPERS.get(head);
            this.bones = switch (head) {
                case CROWN -> new String[]{"neck", "neck3", "neck4", "head", "jaw"};
                case ICE -> new String[]{"R_neck", "R_neck2", "R_neck3", "R_head", "R_jaw"};
                case FIRE -> new String[]{"L_neck", "L_neck2", "L_neck3", "L_head", "L_jaw"};
            };
        }

        private void remember(int id, double now, Vec3 eye) {
            if (id != this.target) {
                this.trail.clear();
                this.target = id;
            }
            this.trail.addLast(new double[]{now, eye.x, eye.y, eye.z});
            while (this.trail.size() > 2 && this.trail.peekFirst()[0] < now - TRAIL_SECONDS) {
                this.trail.removeFirst();
            }
        }

        private void forget() {
            this.trail.clear();
            this.target = -1;
        }

        private Vec3 run(double now) {
            double[] end = this.trail.peekLast();
            double[] start = null;
            for (double[] point : this.trail) {
                if (point[0] <= now - 0.2D) {
                    start = point;
                }
            }
            if (end == null || start == null || end[0] - start[0] < 1.0E-3D) {
                return Vec3.ZERO;
            }
            double span = end[0] - start[0];
            return new Vec3((end[1] - start[1]) / span, 0.0D, (end[3] - start[3]) / span);
        }

        private void aim(Vec3 want, Sight sight, double crowded, double dt) {
            this.fade(dt);
            if (this.busy && this.weight <= 0.0D) {
                this.yaw = 0.0D;
                this.pitch = 0.0D;
                return;
            }
            Vec3 way = want.subtract(sight.mouth());
            double turn = Mth.wrapDegrees(Sight.yaw(way) - sight.yaw());
            double most = this.head == KingHead.CROWN ? MOST_CROWN_YAW : MOST_YAW;
            double errYaw = Math.abs(turn) > BEHIND ? this.yaw : Mth.clamp(turn, -most, most);
            double inward = -this.head.sign();
            double room = MOST_INWARD - crowded;
            if (inward != 0.0D && errYaw * inward > room) {
                errYaw = room * inward;
            }
            double errPitch = Mth.clamp(Sight.pitch(way) - sight.pitch() + this.temper.pitch, -MOST_UP, MOST_DOWN);
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / this.temper.tau);
            double step = FASTEST_TURN * dt;
            this.yaw += Mth.clamp((errYaw - this.yaw) * k, -step, step);
            this.pitch += Mth.clamp((errPitch - this.pitch) * k, -step, step);
        }

        private void follow(Frame frame, float partialTick, double clock, double dt) {
            if (this.beam != null && (this.beam.isRemoved() || this.beam.over(clock))) {
                this.beam = null;
            }
            double want = 0.0D;
            if (this.beam != null) {
                Vec3 way = this.beam.to(partialTick).subtract(this.beam.from(partialTick));
                want = Mth.clamp(Math.toDegrees(Math.atan2(way.dot(frame.right), way.dot(frame.forward))), -MOST_AIM, MOST_AIM);
            }
            this.aimed += (want - this.aimed) * (dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / AIM_SECONDS));
        }

        /** How far this joint turns to the right to point along the beam. */
        public double aimDegrees(int part) {
            return AIM_SHARE[part] * this.aimed;
        }

        private void relax(double dt) {
            this.fade(dt);
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / (this.temper.tau * LOST_SLOWER));
            this.yaw -= this.yaw * k;
            this.pitch -= this.pitch * k;
        }

        private void fade(double dt) {
            double step = dt / FADE_SECONDS;
            this.weight = Mth.clamp(this.weight + (this.busy ? -step : step), 0.0D, 1.0D);
        }

        public KingHead head() {
            return this.head;
        }

        public String bone(int part) {
            return this.bones[part];
        }

        public double weight() {
            return this.weight * this.weight * (3.0D - 2.0D * this.weight);
        }

        public double yawDegrees(int part) {
            return SHARE[part] * this.yaw;
        }

        public double pitchDegrees(int part) {
            return SHARE[part] * this.pitch;
        }

        public double heading() {
            return this.faces + this.yaw;
        }

        public double fidgetDegrees(double now) {
            return this.temper.fidget * (Math.sin(now * 2.3D) + Math.sin(now * 3.7D + 1.0D));
        }

        public double jawDegrees(double now) {
            return this.temper.embers * Math.max(0.0D, Math.sin(now * 1.3D));
        }
    }

    private record Temper(double tau, double pitch, double fidget, double embers) {
    }
}
