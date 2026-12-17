package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.swarm.AntSwarmEntity;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarmState;
import com.craisinlord.antarchy.content.entity.swarm.AntWaveGround;
import com.craisinlord.antarchy.content.entity.swarm.AntWaveRide;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

final class AntWaveCrowd {
    private static final int RUNNERS = 208;
    private static final double GOLDEN = 0.6180339887498949D;
    private static final double BACK = -6.0D;
    private static final double RIDER = -0.4D;
    private static final double CREST = 1.0D;
    private static final double FRONT = 2.8D;
    private static final double LIP = 0.08D;
    private static final double FACE_SHARE = 0.36D;
    private static final double STEEPEST_FLANK = 1.15D;
    private static final double HALF_WIDTH = 3.3D;
    private static final double ROLL = 0.018D;
    private static final float UP = 0.14F;
    private static final float DOWN = 0.12F;
    private static final int LOST_TICKS = 10;

    private final List<Runner> runners = new ArrayList<>(RUNNERS);
    private int lastTick = Integer.MIN_VALUE;
    private int ticks;
    private float risen;
    private float risenBefore;
    private float heading;
    private float headingBefore;
    private double height;

    AntWaveCrowd() {
        RandomSource random = RandomSource.create(41L);
        for (int i = 0; i < RUNNERS; i++) {
            this.runners.add(new Runner(i, random));
        }
    }

    List<Runner> runners() {
        return this.runners;
    }

    float risen(float partialTick) {
        return Mth.lerp(partialTick, this.risenBefore, this.risen);
    }

    float heading(float partialTick) {
        return Mth.rotLerp(partialTick, this.headingBefore, this.heading);
    }

    float ticks(float partialTick) {
        return this.ticks + partialTick;
    }

    void catchUp(AntSwarmEntity swarm, Entity rider) {
        long behind = (long) swarm.tickCount - this.lastTick;
        if (behind == 0L) {
            return;
        }
        if (behind < 0L || behind > LOST_TICKS) {
            this.risen = 0.0F;
            this.heading = rider.getYRot();
            this.height = 0.0D;
            behind = 1L;
        }
        this.lastTick = swarm.tickCount;
        for (int i = 0; i < behind; i++) {
            this.tick(swarm, rider);
        }
    }

    private void tick(AntSwarmEntity swarm, Entity rider) {
        this.ticks++;
        boolean rolling = swarm.state() == AntSwarmState.WAVE;
        this.risenBefore = this.risen;
        this.risen = Math.clamp(this.risen + (rolling ? UP : -DOWN), 0.0F, 1.0F);
        this.headingBefore = this.heading;
        if (this.risen <= 0.0F) {
            this.heading = rider.getYRot();
            return;
        }
        double vx = rider.getX() - rider.xOld;
        double vz = rider.getZ() - rider.zOld;
        if (vx * vx + vz * vz > 0.01D) {
            float toward = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
            this.heading = Mth.rotLerp(0.35F, this.heading, toward);
        }
        double feet = rider.getY();
        double floor = AntWaveGround.footing(rider.level(), rider.getX(), rider.getZ(), feet - this.height - 0.3D, swarm.smashes(), 4, 6);
        double want = Double.isNaN(floor) ? AntWaveRide.HEIGHT : Math.clamp(feet - floor, 0.0D, AntWaveRide.HEIGHT + 0.6D);
        this.height = rolling ? Mth.lerp(0.5D, this.height, want) : this.height * 0.75D;
        boolean fresh = this.risenBefore <= 0.0F;
        double fx = -Mth.sin(this.heading * Mth.DEG_TO_RAD);
        double fz = Mth.cos(this.heading * Mth.DEG_TO_RAD);
        for (Runner runner : this.runners) {
            runner.tick(this, swarm, rider, fx, fz, fresh);
        }
    }

    private static double along(double phase) {
        double top = 1.0D - FACE_SHARE;
        return phase < top ? Mth.lerp(phase / top, BACK, CREST) : Mth.lerp(Math.sqrt((phase - top) / FACE_SHARE), CREST, FRONT);
    }

    private static double crest(double along) {
        if (along <= RIDER) {
            double t = Math.clamp((along - BACK) / (RIDER - BACK), 0.0D, 1.0D);
            return t * t * (3.0D - 2.0D * t);
        }
        if (along <= CREST) {
            return 1.0D + LIP * (along - RIDER) / (CREST - RIDER);
        }
        double t = Math.clamp((along - CREST) / (FRONT - CREST), 0.0D, 1.0D);
        return (1.0D + LIP) * (1.0D - t * t);
    }

    static final class Runner {
        final int kind;
        final float size;
        final float sway;
        final float offset;
        private final double side;
        private final double edge;
        private final double start;
        private final double pace;
        private final double sunk;
        private double round = -1.0D;
        private float x;
        private float y;
        private float z;
        private float pitch;
        private float lean;
        private float xBefore;
        private float yBefore;
        private float zBefore;
        private float pitchBefore;
        private float leanBefore;

        private Runner(int index, RandomSource random) {
            int roll = random.nextInt(100);
            this.kind = roll < 38 ? 0 : roll < 72 ? 1 : roll < 92 ? 2 : 3;
            this.size = 0.95F + random.nextFloat() * 0.35F;
            this.sway = (random.nextFloat() - 0.5F) * 34.0F;
            this.offset = random.nextFloat() * 10.0F;
            double lane = Mth.frac(index * GOLDEN) * 2.0D - 1.0D;
            this.side = (lane + Math.sin(lane * Math.PI / 2.0D)) / 2.0D * HALF_WIDTH;
            this.edge = Math.abs(this.side) / (HALF_WIDTH + 0.25D);
            this.start = (index + random.nextDouble()) / RUNNERS;
            this.pace = ROLL * (index % 2 == 0 ? 1.0D : 1.06D);
            this.sunk = index % 4 == 0 ? 0.3D : 0.0D;
        }

        private void tick(AntWaveCrowd crowd, AntSwarmEntity swarm, Entity rider, double fx, double fz, boolean fresh) {
            double phase = Mth.frac(this.start + crowd.ticks * this.pace);
            boolean again = fresh || phase < this.round;
            this.round = phase;
            double along = along(phase);
            double share = crest(along) * (1.0D - this.edge * this.edge * this.edge);
            double ox = fx * along - fz * this.side;
            double oz = fz * along + fx * this.side;
            double base = rider.getY() - crowd.height;
            double ground = AntWaveGround.footing(rider.level(), rider.getX() + ox, rider.getZ() + oz, base, swarm.smashes(), 3, 5);
            double flat = Double.isNaN(ground) ? base : Mth.lerp(Math.min(1.0D, share), ground, base);
            double lift = crowd.height * share;
            double bob = Math.sin((crowd.ticks + this.offset * 3.0D) * 0.7D) * 0.05D;
            float up = (float) (flat - rider.getY() + lift - Math.min(this.sunk, lift) - 0.12D + bob);
            double slope = (crest(along + 0.25D) - crest(along - 0.25D)) / 0.5D * crowd.height;
            float tilt = (float) Math.clamp(Math.atan(slope), -1.35D, 1.0D);
            double flank = 3.0D * this.edge * this.edge / HALF_WIDTH * crest(along) * crowd.height;
            float lean = (float) (-Math.signum(this.side) * Math.min(Math.atan(flank), STEEPEST_FLANK));
            this.xBefore = again ? (float) ox : this.x;
            this.yBefore = again ? up : this.y;
            this.zBefore = again ? (float) oz : this.z;
            this.pitchBefore = again ? tilt : this.pitch;
            this.leanBefore = again ? lean : this.lean;
            this.x = (float) ox;
            this.y = again ? up : Mth.lerp(0.6F, this.y, up);
            this.z = (float) oz;
            this.pitch = tilt;
            this.lean = lean;
        }

        float x(float partialTick) {
            return Mth.lerp(partialTick, this.xBefore, this.x);
        }

        float y(float partialTick) {
            return Mth.lerp(partialTick, this.yBefore, this.y);
        }

        float z(float partialTick) {
            return Mth.lerp(partialTick, this.zBefore, this.z);
        }

        float lean(float partialTick) {
            return Mth.lerp(partialTick, this.leanBefore, this.lean);
        }

        float pitch(float partialTick) {
            return Mth.lerp(partialTick, this.pitchBefore, this.pitch);
        }
    }
}
