package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenMove;
import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.renderer.base.BoneSnapshots;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class QueenSway {
    private static final String[] TAIL = {"Tail", "Tail2", "Tail3", "Tail4"};
    private static final double FORGET_SECONDS = 0.5D;
    private static final double LONGEST_STEP = 0.05D;
    private static final double FADE_SECONDS = 0.35D;
    private static final double SPEED_TAU = 0.2D;
    private static final double BUSY_SHARE = 0.3D;
    private static final double BREATH_RATE = 1.9D;
    private static final double RECOIL_SECONDS = 0.7D;
    private static final double RECOIL_DEGREES = 3.5D;
    private static final double LASH_EVERY = 6.5D;
    private static final double LASH_SECONDS = 1.3D;

    private final Spring swing = new Spring(45.0D, 5.5D);
    private final Spring roll = new Spring(55.0D, 8.0D);
    private final Spring pitch = new Spring(60.0D, 8.0D);
    @Nullable
    private Vec3 at;
    private Vec3 front = Vec3.ZERO;
    private Vec3 speed = Vec3.ZERO;
    private double last;
    private double breath;
    private double body;
    private double tail;
    private double wings;

    void apply(QueenEntity queen, BoneSnapshots bones, float partialTick) {
        double time = BossClock.renderTime(partialTick) / 20.0D;
        this.update(queen, partialTick, time);
        double recoil = this.recoil(queen, time * 20.0D);
        double in = Math.sin(this.breath);
        double drift = Math.sin(time * 0.62D) + 0.5D * Math.sin(time * 1.31D + 1.0D);
        turn(bones, "Torso",
                (this.pitch.value + in * 1.1D) * this.body + recoil,
                drift * 1.4D * this.body,
                (this.roll.value + Math.sin(time * 0.47D) * 1.6D) * this.body);
        turn(bones, "R_wing", 0.0D, 0.0D, (in * 3.0D + recoil * 1.5D) * this.wings);
        turn(bones, "L_wing", 0.0D, 0.0D, (-in * 3.0D - recoil * 1.5D) * this.wings);
        turn(bones, "R_wing2", 0.0D, 0.0D, Math.sin(this.breath - 0.7D) * 2.5D * this.wings);
        turn(bones, "L_wing2", 0.0D, 0.0D, -Math.sin(this.breath - 0.7D) * 2.5D * this.wings);
        double since = time % LASH_EVERY;
        double lash = since < LASH_SECONDS ? Math.sin(Math.PI * since / LASH_SECONDS) : 0.0D;
        for (int i = 0; i < TAIL.length; i++) {
            double wave = Math.sin(time * 1.5D - i * 0.8D) * (2.0D + i * 1.5D) + lash * Math.sin(since * 9.0D - i * 0.9D) * (4.0D + i * 2.0D);
            double lift = Math.sin(time * 1.1D - i * 0.7D) * (1.0D + i * 0.6D) - this.pitch.value * 0.35D;
            turn(bones, TAIL[i], lift * this.tail, (wave + this.swing.value * (0.7D + i * 0.3D)) * this.tail, 0.0D);
        }
    }

    private void update(QueenEntity queen, float partialTick, double time) {
        Vec3 now = queen.getPosition(partialTick);
        Vec3 facing = queen.front(partialTick);
        double gone = time - this.last;
        if (this.at == null || gone > FORGET_SECONDS || gone < -FORGET_SECONDS) {
            this.at = now;
            this.front = facing;
            this.speed = Vec3.ZERO;
            this.last = time;
            this.swing.rest();
            this.roll.rest();
            this.pitch.rest();
            return;
        }
        if (gone <= 1.0E-4D) {
            return;
        }
        this.last = time;
        double up = queen.upsideDown() ? -1.0D : 1.0D;
        Vec3 right = new Vec3(-facing.z, 0.0D, facing.x).scale(up);
        Vec3 moved = now.subtract(this.at).scale(1.0D / gone);
        Vec3 local = new Vec3(moved.dot(right), moved.y * up, moved.dot(facing));
        if (local.lengthSqr() < 3600.0D) {
            this.speed = this.speed.lerp(local, 1.0D - Math.exp(-gone / SPEED_TAU));
        }
        double turning = Math.clamp(-Math.toDegrees(Math.asin(Math.clamp(this.front.dot(right), -1.0D, 1.0D))) / gone, -120.0D, 120.0D);
        this.at = now;
        this.front = facing;
        boolean flying = queen.isFlying();
        double lean = flying ? Math.clamp(this.speed.y * 0.6D - Math.abs(this.speed.z) * 0.35D, -9.0D, 9.0D) : Math.clamp(-this.speed.z * 0.7D, -4.0D, 4.0D);
        double bank = flying ? Math.clamp(-turning * 0.08D - this.speed.x * 0.5D, -12.0D, 12.0D) : Math.clamp(-turning * 0.04D - this.speed.x * 0.8D, -5.0D, 5.0D);
        for (double left = Math.min(gone, FORGET_SECONDS); left > 0.0D; left -= LONGEST_STEP) {
            double step = Math.min(left, LONGEST_STEP);
            this.swing.toward(Math.clamp(turning * 0.14D, -14.0D, 14.0D), step);
            this.roll.toward(bank, step);
            this.pitch.toward(lean, step);
        }
        this.breath += gone * BREATH_RATE * (0.85D + 0.25D * queen.stage());
        double ticks = time * 20.0D;
        QueenMove move = queen.move(QueenTrack.BODY);
        boolean plays = move.playing(queen.moveTime(QueenTrack.BODY, ticks));
        boolean down = queen.isDeadOrDying() || plays && (move == QueenMove.FALL || move == QueenMove.DEFEAT);
        boolean still = down || queen.lean() != null || plays;
        this.body = fade(this.body, still ? 0.0D : headsBusy(queen, ticks) ? BUSY_SHARE : 1.0D, gone);
        this.wings = fade(this.wings, still && !(plays && move.peeks()) ? 0.0D : 1.0D, gone);
        this.tail = fade(this.tail, down ? 0.0D : 1.0D, gone);
    }

    private static double fade(double from, double to, double seconds) {
        double step = seconds / FADE_SECONDS;
        return from + Math.clamp(to - from, -step, step);
    }

    private static boolean headsBusy(QueenEntity queen, double ticks) {
        for (QueenHead head : QueenHead.values()) {
            QueenTrack track = QueenTrack.of(head);
            if (queen.move(track).playing(queen.moveTime(track, ticks))) {
                return true;
            }
        }
        return false;
    }

    private double recoil(QueenEntity queen, double ticks) {
        double most = 0.0D;
        for (QueenHead head : QueenHead.values()) {
            QueenTrack track = QueenTrack.of(head);
            QueenMove move = queen.move(track);
            double fired = switch (move) {
                case SHOOT -> QueenMove.WHIP;
                case STREAM -> QueenMove.STREAM_SHOT;
                case PORTAL -> QueenMove.PORTAL_SHOT;
                case PEEK_FIRE -> QueenMove.PEEK_SHOT;
                default -> Double.NaN;
            };
            double since = queen.moveTime(track, ticks) - fired;
            if (since > 0.0D && since < RECOIL_SECONDS) {
                double share = since / RECOIL_SECONDS;
                most = Math.max(most, Math.sin(Math.PI * Math.sqrt(share)) * (1.0D - share));
            }
        }
        return most * RECOIL_DEGREES;
    }

    private static void turn(BoneSnapshots bones, String name, double pitch, double yaw, double roll) {
        bones.ifPresent(name, bone -> {
            bone.setRotX(bone.getRotX() + (float) Math.toRadians(pitch));
            bone.setRotY(bone.getRotY() + (float) Math.toRadians(yaw));
            bone.setRotZ(bone.getRotZ() + (float) Math.toRadians(roll));
        });
    }

    private static final class Spring {
        private final double stiffness;
        private final double damping;
        private double value;
        private double velocity;

        private Spring(double stiffness, double damping) {
            this.stiffness = stiffness;
            this.damping = damping;
        }

        private void toward(double target, double seconds) {
            this.velocity += ((target - this.value) * this.stiffness - this.velocity * this.damping) * seconds;
            this.value += this.velocity * seconds;
        }

        private void rest() {
            this.value = 0.0D;
            this.velocity = 0.0D;
        }
    }
}
