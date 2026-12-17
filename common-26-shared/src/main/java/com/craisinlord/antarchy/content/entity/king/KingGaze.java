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

public final class KingGaze {
    private static final double MOST_YAW = 55.0D;
    private static final double MOST_PITCH = 22.0D;
    private static final double MOST_BONE_YAW = 35.0D;
    private static final double MOST_BONE_PITCH = 30.0D;
    private static final double MOST_INWARD = 15.0D;
    private static final double BEHIND = 110.0D;
    private static final double MOUTH_CLEARANCE = 4.0D;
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
    private static final double[] YAW_SHARE = {0.3D, 0.25D, 0.15D, 0.3D};
    private static final double[] PITCH_SHARE = {0.0D, 0.2D, 0.3D, 0.5D};

    private final Map<KingHead, Head> heads = new EnumMap<>(KingHead.class);
    private double last = Double.NaN;
    private double busyUntil;

    public KingGaze() {
        for (KingHead head : KingHead.values()) {
            this.heads.put(head, new Head(head));
        }
    }

    private static boolean driven(KingEntity king, KingHead head, double clock) {
        for (KingTrack track : KingTrack.ALL) {
            KingMove move = king.move(track);
            if (move.drives(head, track.head()) && move.playing(king.moveTime(track, clock))) {
                return true;
            }
        }
        return false;
    }

    public void update(KingEntity king, float partialTick) {
        double now = (king.tickCount + partialTick) / 20.0D;
        double dt = Double.isNaN(this.last) ? 0.0D : Math.clamp(now - this.last, 0.0D, 0.1D);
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
            if (confer && head.head != KingHead.CROWN && !king.broken(KingHead.CROWN)) {
                want = Head.mouth(KingHead.CROWN).add(0.0D, -CONFER_DROP, 0.0D);
            } else if (confer && head.head == KingHead.CROWN) {
                want = want.add(0.0D, -2.0D * CONFER_DROP, 0.0D);
            }
            head.aim(want, dt);
        }
    }

    public double now() {
        return this.last;
    }

    public Iterable<Head> heads() {
        return this.heads.values();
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
        private final double[] yawGain;
        private final double[] pitchGain;
        private final Vec3 root;
        private final Vec3 rest;
        private final Deque<double[]> trail = new ArrayDeque<>();
        private int target = -1;
        private double yaw;
        private double pitch;
        private double weight;
        private boolean busy;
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
            this.yawGain = head == KingHead.CROWN ? new double[]{0.893D, 0.694D, 0.508D, 0.256D} : new double[]{0.73D, 0.785D, 0.527D, 0.253D};
            this.pitchGain = head == KingHead.CROWN ? new double[]{1.0D, 0.827D, 0.554D, 0.267D} : new double[]{0.986D, 0.785D, 0.531D, 0.255D};
            this.root = head == KingHead.CROWN ? new Vec3(0.0D, 12.97D, 7.37D) : new Vec3(2.62D * head.sign(), 11.96D, 7.85D);
            this.rest = angles(mouth(head).subtract(this.root));
        }

        static Vec3 mouth(KingHead head) {
            return head == KingHead.CROWN ? new Vec3(0.0D, 12.45D, 23.8D) : new Vec3(11.13D * head.sign(), 8.28D, 22.41D);
        }

        private static Vec3 angles(Vec3 v) {
            return new Vec3(Math.toDegrees(Math.atan2(v.x, v.z)), Math.toDegrees(Math.atan2(-v.y, Math.hypot(v.x, v.z))), 0.0D);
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

        private void aim(Vec3 want, double dt) {
            this.fade(dt);
            if (this.busy && this.weight <= 0.0D) {
                this.yaw = 0.0D;
                this.pitch = 0.0D;
                return;
            }
            Vec3 a = angles(want.subtract(this.root));
            double turn = Mth.wrapDegrees(a.x - this.rest.x);
            double errYaw = Math.abs(turn) > BEHIND ? this.yaw : Math.clamp(turn, -MOST_YAW, MOST_YAW);
            double inward = -this.head.sign();
            if (inward != 0.0D && errYaw * inward > MOST_INWARD) {
                errYaw = MOST_INWARD * inward;
            }
            double wanted = a.y - this.rest.y + this.temper.pitch;
            double errPitch = wanted < -MOST_PITCH ? -MOST_PITCH : Math.min(wanted, Math.min(MOST_PITCH, this.lowest()));
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / this.temper.tau);
            this.yaw += (errYaw - this.yaw) * k;
            this.pitch += (errPitch - this.pitch) * k;
        }

        private double lowest() {
            Vec3 arm = mouth(this.head).subtract(this.root);
            double reach = arm.length();
            double drop = Math.clamp((this.root.y - MOUTH_CLEARANCE) / reach, -1.0D, 1.0D);
            return Math.toDegrees(Math.asin(drop)) - this.rest.y;
        }

        private void relax(double dt) {
            this.fade(dt);
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / (this.temper.tau * LOST_SLOWER));
            this.yaw -= this.yaw * k;
            this.pitch -= this.pitch * k;
        }

        private void fade(double dt) {
            double step = dt / FADE_SECONDS;
            this.weight = Math.clamp(this.weight + (this.busy ? -step : step), 0.0D, 1.0D);
        }

        public String bone(int part) {
            return this.bones[part];
        }

        public double weight() {
            return this.weight * this.weight * (3.0D - 2.0D * this.weight);
        }

        public double yawDegrees(int part) {
            return Math.clamp(YAW_SHARE[part] * this.yaw / this.yawGain[part], -MOST_BONE_YAW, MOST_BONE_YAW);
        }

        public double pitchDegrees(int part) {
            return PITCH_SHARE[part] == 0.0D ? 0.0D : Math.clamp(PITCH_SHARE[part] * this.pitch / this.pitchGain[part], -MOST_BONE_PITCH, MOST_BONE_PITCH);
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
