package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.BossClock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class QueenGaze {
    private static final double MIDDLE_YAW = 40.0D;
    private static final double OUTWARD_YAW = 26.0D;
    private static final double INWARD_YAW = 18.0D;
    private static final double MOST_PITCH = 22.0D;
    private static final double MOST_BONE_YAW = 35.0D;
    private static final double MOST_BONE_PITCH = 30.0D;
    private static final double FADE_SECONDS = 0.3D;
    private static final double SACCADE_SECONDS = 0.9D;
    private static final double AHEAD_SECONDS = 0.5D;
    private static final double MOST_SPEED = 110.0D;
    private static final double TOO_NEAR = 2.0D;
    private static final double NEAR = 6.0D;
    private static final double BEHIND = 115.0D;
    private static final double READ_SECONDS = 0.3D;
    private static final double READ_TAU = 0.15D;
    private static final double READ_SPEED = 2.0D;
    private static final double READ_TURN = 0.5D;
    private static final double TALK_EVERY = 3.1D;
    private static final double TALK_FROM = 1.6D;
    private static final double TALK_UNTIL = 2.05D;
    private static final double TALK_DROP = 1.5D;
    private static final double QUIET_SECONDS = 1.2D;
    private static final double TILT_DEGREES = 9.0D;
    private static final double TILT_RATE = 1.7D;
    private static final double TRAIL_SECONDS = 0.6D;
    private static final double[] YAW_SHARE = {0.3D, 0.25D, 0.15D, 0.3D};
    private static final double[] PITCH_SHARE = {0.0D, 0.2D, 0.3D, 0.5D};

    private final Map<QueenHead, Head> heads = new EnumMap<>(QueenHead.class);
    private final Deque<double[]> trail = new ArrayDeque<>();
    private double last = Double.NaN;
    private double busyUntil;
    private double readUntil;
    private int target = -1;

    public QueenGaze() {
        for (QueenHead head : QueenHead.values()) {
            this.heads.put(head, new Head(head));
        }
    }

    public void update(QueenEntity queen, float partialTick) {
        double now = (queen.tickCount + partialTick) / 20.0D;
        double dt = Double.isNaN(this.last) ? 0.0D : Math.clamp(now - this.last, 0.0D, 0.1D);
        this.last = now;
        Entity foe = queen.gazeTarget();
        if (foe == null || queen.isDeadOrDying()) {
            this.trail.clear();
            this.target = -1;
            for (Head head : this.heads.values()) {
                head.relax(dt);
            }
            return;
        }
        if (foe.getId() != this.target) {
            this.trail.clear();
            this.target = foe.getId();
        }
        Vec3 eye = foe.getPosition(partialTick).add(0.0D, foe.getBbHeight() * 0.7D, 0.0D);
        this.remember(now, eye);
        Vec3 run = this.run(now, 0.0D);
        if (this.turned(now, run)) {
            this.readUntil = now + READ_SECONDS;
        }
        Frame frame = Frame.of(queen, partialTick);
        double clock = BossClock.renderTime(partialTick);
        boolean bodyBusy = queen.move(QueenTrack.BODY).playing(queen.moveTime(QueenTrack.BODY, clock))
                && queen.move(QueenTrack.BODY) != QueenMove.STOMP;
        for (QueenHead head : QueenHead.values()) {
            bodyBusy |= QueenPose.plunging(queen, head, clock);
        }
        boolean anyBusy = bodyBusy;
        for (Head head : this.heads.values()) {
            QueenTrack track = trackOf(head.head);
            head.busy = bodyBusy || queen.broken(head.head)
                    || queen.move(track).playing(queen.moveTime(track, clock));
            anyBusy |= head.busy;
        }
        if (anyBusy) {
            this.busyUntil = now + QUIET_SECONDS;
        }
        boolean talk = now > this.busyUntil && now % TALK_EVERY >= TALK_FROM && now % TALK_EVERY <= TALK_UNTIL;
        boolean read = now < this.readUntil;
        Vec3 you = frame.local(eye);
        for (Head head : this.heads.values()) {
            Vec3 want = you;
            if (head.head == QueenHead.LEFT) {
                long beat = (long) Math.floor(now / SACCADE_SECONDS);
                if (beat != head.beat) {
                    head.beat = beat;
                    double lead = AHEAD_SECONDS * (0.6D + 0.4D * Math.sin(beat * 2.3D));
                    head.spot = frame.local(eye.add(run.scale(lead)));
                }
                want = head.spot;
            }
            if (talk && head.head != QueenHead.CENTER) {
                want = Head.mouth(QueenHead.CENTER).add(0.0D, -TALK_DROP, 0.0D);
            }
            head.aim(want, dt, read);
        }
    }

    public double now() {
        return this.last;
    }

    public Iterable<Head> heads() {
        return this.heads.values();
    }

    private void remember(double now, Vec3 eye) {
        this.trail.addLast(new double[]{now, eye.x, eye.y, eye.z});
        while (this.trail.size() > 2 && this.trail.peekFirst()[0] < now - TRAIL_SECONDS) {
            this.trail.removeFirst();
        }
    }

    private Vec3 run(double now, double ago) {
        double[] end = null;
        double[] start = null;
        for (double[] point : this.trail) {
            if (point[0] <= now - ago) {
                end = point;
            }
            if (point[0] <= now - ago - 0.2D) {
                start = point;
            }
        }
        if (end == null || start == null || end[0] - start[0] < 1.0E-3D) {
            return Vec3.ZERO;
        }
        double span = end[0] - start[0];
        return new Vec3((end[1] - start[1]) / span, 0.0D, (end[3] - start[3]) / span);
    }

    private boolean turned(double now, Vec3 run) {
        Vec3 before = this.run(now, 0.25D);
        double a = run.length();
        double b = before.length();
        return a > READ_SPEED && b > READ_SPEED && run.dot(before) / (a * b) < READ_TURN;
    }

    private static QueenTrack trackOf(QueenHead head) {
        return switch (head) {
            case RIGHT -> QueenTrack.RIGHT;
            case LEFT -> QueenTrack.LEFT;
            case CENTER -> QueenTrack.CENTER;
        };
    }

    private record Frame(Vec3 at, Vec3 forward, Vec3 right, double up, float scale) {
        static Frame of(QueenEntity queen, float partialTick) {
            Vec3 forward = queen.front(partialTick);
            double up = queen.upsideDown() ? -1.0D : 1.0D;
            return new Frame(queen.getPosition(partialTick), forward, new Vec3(-forward.z, 0.0D, forward.x).scale(up), up, queen.cageScale());
        }

        Vec3 local(Vec3 world) {
            Vec3 d = world.subtract(this.at).scale(1.0D / this.scale);
            return new Vec3(d.dot(this.right), Math.max(0.0D, d.y * this.up), d.dot(this.forward));
        }
    }

    public static final class Head {
        private static final Map<QueenHead, Temper> TEMPERS = Map.of(
                QueenHead.CENTER, new Temper(0.3D, 0.0D, false),
                QueenHead.RIGHT, new Temper(0.75D, 5.0D, false),
                QueenHead.LEFT, new Temper(0.28D, 0.0D, true));

        private final QueenHead head;
        private final Temper temper;
        private final String[] bones;
        private final double[] yawGain;
        private final double[] pitchGain;
        private final Vec3 root;
        private final Vec3 rest;
        private double yaw;
        private double pitch;
        private double weight;
        private double side;
        private boolean busy;
        private long beat = Long.MIN_VALUE;
        private Vec3 spot = Vec3.ZERO;

        private Head(QueenHead head) {
            this.head = head;
            this.temper = TEMPERS.get(head);
            this.bones = switch (head) {
                case CENTER -> new String[]{"neck", "neck3", "neck4", "head", "jaw"};
                case RIGHT -> new String[]{"R_neck", "R_neck2", "R_neck3", "R_head", "R_jaw"};
                case LEFT -> new String[]{"L_neck", "L_neck2", "L_neck3", "L_head", "L_jaw"};
            };
            this.yawGain = head == QueenHead.CENTER ? new double[]{0.893D, 0.694D, 0.508D, 0.256D} : new double[]{0.73D, 0.785D, 0.527D, 0.253D};
            this.pitchGain = head == QueenHead.CENTER ? new double[]{1.0D, 0.827D, 0.554D, 0.267D} : new double[]{0.986D, 0.785D, 0.531D, 0.255D};
            this.root = head == QueenHead.CENTER ? new Vec3(0.0D, 12.97D, 7.37D) : new Vec3(2.62D * head.side(), 11.96D, 7.85D);
            this.rest = angles(mouth(head).subtract(this.root));
        }

        static Vec3 mouth(QueenHead head) {
            return head == QueenHead.CENTER ? new Vec3(0.0D, 12.45D, 23.8D) : new Vec3(11.13D * head.side(), 8.28D, 22.41D);
        }

        private static Vec3 angles(Vec3 v) {
            return new Vec3(Math.toDegrees(Math.atan2(v.x, v.z)), Math.toDegrees(Math.atan2(-v.y, Math.hypot(v.x, v.z))), 0.0D);
        }

        private void aim(Vec3 want, double dt, boolean read) {
            this.fade(dt);
            if (this.busy && this.weight <= 0.0D) {
                this.yaw = 0.0D;
                this.pitch = 0.0D;
                return;
            }
            Vec3 a = angles(want.subtract(this.root));
            double turn = Mth.wrapDegrees(a.x - this.rest.x);
            if (Math.abs(turn) > BEHIND && this.side != 0.0D) {
                turn = Math.abs(turn) * this.side;
            } else {
                this.side = Math.signum(turn);
            }
            double near = Math.clamp((Math.hypot(want.x - this.root.x, want.z - this.root.z) - TOO_NEAR) / (NEAR - TOO_NEAR), 0.0D, 1.0D);
            double errYaw = Math.clamp(turn, -this.mostYaw(-1.0D), this.mostYaw(1.0D)) * near;
            double errPitch = Math.clamp(a.y - this.rest.y + this.temper.pitch, -MOST_PITCH, MOST_PITCH);
            double tau = read ? Math.min(this.temper.tau, READ_TAU) : this.temper.tau;
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / tau);
            double most = MOST_SPEED * dt;
            this.yaw += Math.clamp((errYaw - this.yaw) * k, -most, most);
            this.pitch += Math.clamp((errPitch - this.pitch) * k, -most, most);
        }

        private double mostYaw(double way) {
            return this.head == QueenHead.CENTER ? MIDDLE_YAW : way == this.head.side() ? OUTWARD_YAW : INWARD_YAW;
        }

        private void relax(double dt) {
            double k = dt <= 0.0D ? 0.0D : 1.0D - Math.exp(-dt / this.temper.tau);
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

        public double tiltDegrees(double now) {
            return this.temper.tilts ? TILT_DEGREES * Math.sin(now * TILT_RATE) : 0.0D;
        }
    }

    private record Temper(double tau, double pitch, boolean tilts) {
    }
}
