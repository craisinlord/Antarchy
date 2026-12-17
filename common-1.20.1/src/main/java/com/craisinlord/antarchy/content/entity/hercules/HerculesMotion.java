package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HerculesMotion {
    private static final double SINK_STEP = 0.08D;
    private static final double DEEPEST_SINK = 1.0D;
    private static final double FALL_STEP = 0.7D;
    private static final double RISE_STEP = 0.9D;
    private static final double SAMPLE_RISE = 1.1D;
    private static final double SAMPLE_DROP = 2.5D;
    private static final double SNAP_DISTANCE_SQR = 9.0D;
    private static final double MISSED_DISTANCE_SQR = 1.0D;
    private static final double NUDGE_STEP = 0.5D;
    private static final int NUDGE_RINGS = 8;
    private static final double STRIDE = 0.035D;
    private static final double TURN_STRIDE = 0.02D;

    private final HerculesBeetleEntity beetle;
    @Nullable
    private HerculesPath path;
    @Nullable
    private Vec3 skipped;
    private double groundY;
    private double sink;
    private double sinkO;
    private double stride;
    private float lean;
    private float leanO;
    private float nose;
    private float noseO;

    public HerculesMotion(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
    }

    public boolean following() {
        return this.path != null;
    }

    public boolean aloft() {
        return this.path != null && !this.path.hugsGround();
    }

    public void follow(HerculesPath next) {
        if (this.path == null) {
            this.groundY = this.beetle.getY() + this.sink;
            this.sink = 0.0D;
            this.sinkO = 0.0D;
        } else if (!this.path.hugsGround()) {
            this.groundY = this.beetle.getY();
        }
        this.path = next;
        this.beetle.noPhysics = true;
    }

    public void stop() {
        if (this.path == null) {
            return;
        }
        boolean grounded = this.path.hugsGround();
        this.path = null;
        this.beetle.noPhysics = false;
        Vec3 at = this.beetle.position();
        double footing = this.highestFooting(at);
        this.beetle.setPos(this.clearOfWalls(new Vec3(at.x, grounded ? footing : Math.max(at.y, footing), at.z)));
        this.beetle.setDeltaMovement(Vec3.ZERO);
        this.beetle.setOnGround(grounded);
        this.beetle.clearPath();
    }

    public void appearAt(Vec3 at) {
        this.beetle.setPos(at);
        this.groundY = at.y;
        this.path = standing(BossClock.now(this.beetle.level()), at);
        this.beetle.noPhysics = true;
        this.beetle.follow(this.path);
    }

    public void receive(@Nullable HerculesPath received) {
        if (received != null) {
            this.follow(received);
            Vec3 there = received.at(BossClock.now(this.beetle.level()));
            if (Mth.square(there.x - this.beetle.getX()) + Mth.square(there.z - this.beetle.getZ()) > SNAP_DISTANCE_SQR) {
                double y = received.hugsGround() ? this.ground(there, this.beetle.getY(), 4.0D, 4.0D) : there.y;
                this.groundY = y;
                this.beetle.setPos(there.x, y, there.z);
                this.beetle.setOldPosAndRot();
            }
            return;
        }
        if (this.path == null) {
            return;
        }
        this.path = null;
        this.beetle.noPhysics = false;
        double before = this.beetle.getY();
        boolean strayed = this.skipped != null && this.skipped.distanceToSqr(this.beetle.position()) > MISSED_DISTANCE_SQR;
        Vec3 at = strayed ? this.skipped : this.beetle.position();
        double footing = Math.max(at.y, this.highestFooting(at));
        this.beetle.setPos(this.clearOfWalls(new Vec3(at.x, footing, at.z)));
        this.beetle.setOldPosAndRot();
        this.sink = Mth.clamp(before - footing, -DEEPEST_SINK, 0.0D);
        this.sinkO = this.sink;
        this.skipped = null;
    }

    public boolean skipServerPosition(double x, double y, double z) {
        if (this.path == null) {
            return false;
        }
        this.skipped = new Vec3(x, y, z);
        return true;
    }

    public Vec3 end() {
        return this.path == null ? this.beetle.position() : this.path.end();
    }

    public Vec3 velocity() {
        return this.path == null ? Vec3.ZERO : this.path.velocity(BossClock.now(this.beetle.level()));
    }

    public void tick() {
        Level level = this.beetle.level();
        if (this.path != null) {
            Vec3 at = this.path.at(BossClock.now(level));
            if (this.path.hugsGround()) {
                double ground = this.ground(at, this.groundY, SAMPLE_RISE, SAMPLE_DROP);
                this.groundY += Mth.clamp(ground - this.groundY, -FALL_STEP, RISE_STEP);
                this.beetle.setPos(at.x, this.groundY + at.y, at.z);
            } else {
                this.beetle.setPos(at);
            }
            this.beetle.setDeltaMovement(Vec3.ZERO);
            this.beetle.setOnGround(this.path.hugsGround() && at.y < 0.1D);
        }
        if (level.isClientSide) {
            this.tickPose();
        }
    }

    private void tickPose() {
        this.sinkO = this.sink;
        double wanted = 0.0D;
        if (this.path == null && this.beetle.onGround() && !this.beetle.isVehicle() && GravityApi.getGravityDirection(this.beetle) == GravityDirection.DOWN) {
            double y = this.beetle.getY();
            wanted = Mth.clamp(this.ground(this.beetle.position(), y, 0.1D, DEEPEST_SINK) - y, -DEEPEST_SINK, 0.0D);
        }
        this.sink += Mth.clamp(wanted - this.sink, -SINK_STEP, SINK_STEP);

        double moved = Math.hypot(this.beetle.getX() - this.beetle.xo, this.beetle.getZ() - this.beetle.zo);
        double turned = Math.abs(Mth.wrapDegrees(this.beetle.yBodyRot - this.beetle.yBodyRotO));
        this.stride = this.stride * 0.6D + (moved + turned * TURN_STRIDE) * 0.4D;

        this.leanO = this.lean;
        this.noseO = this.nose;
        float wantedLean = 0.0F;
        float wantedNose = 0.0F;
        if (this.path != null && !this.path.hugsGround()) {
            wantedLean = Mth.clamp(Mth.wrapDegrees(this.beetle.yBodyRot - this.beetle.yBodyRotO) * 3.0F, -34.0F, 34.0F);
            wantedNose = Mth.clamp((float) (this.beetle.getY() - this.beetle.yo) * 40.0F, -16.0F, 16.0F);
        }
        this.lean += (wantedLean - this.lean) * 0.25F;
        this.nose += (wantedNose - this.nose) * 0.25F;
    }

    public boolean striding() {
        return this.stride > STRIDE;
    }

    public double sink(float partialTick) {
        return Mth.lerp(partialTick, this.sinkO, this.sink);
    }

    public float lean(float partialTick) {
        return Mth.lerp(partialTick, this.leanO, this.lean);
    }

    public float nose(float partialTick) {
        return Mth.lerp(partialTick, this.noseO, this.nose);
    }

    private double ground(Vec3 at, double reference, double rise, double drop) {
        double sum = 0.0D;
        int found = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                double height = GroundSurface.height(this.beetle.level(), Mth.floor(at.x + dx * 1.3D), Mth.floor(at.z + dz * 1.3D), reference);
                if (!Double.isNaN(height) && height <= reference + rise && height >= reference - drop) {
                    sum += height;
                    found++;
                }
            }
        }
        return found == 0 ? reference : sum / found;
    }

    private AABB boxAt(Vec3 at) {
        return this.beetle.getBoundingBox().move(at.subtract(this.beetle.position()));
    }

    private boolean fits(Vec3 at) {
        return !this.beetle.level().getBlockCollisions(this.beetle, this.boxAt(at).deflate(0.01D)).iterator().hasNext();
    }

    private Vec3 clearOfWalls(Vec3 at) {
        if (this.fits(at)) {
            return at;
        }
        for (int ring = 1; ring <= NUDGE_RINGS; ring++) {
            for (int turn = 0; turn < 16; turn++) {
                double angle = turn * Math.PI / 8.0D;
                Vec3 there = at.add(Math.sin(angle) * ring * NUDGE_STEP, 0.0D, Math.cos(angle) * ring * NUDGE_STEP);
                Vec3 spot = new Vec3(there.x, this.highestFooting(there), there.z);
                if (this.fits(spot) && this.openBetween(at, there, ring)) {
                    return spot;
                }
            }
        }
        return at;
    }

    private boolean openBetween(Vec3 from, Vec3 to, int steps) {
        for (int step = 0; step <= steps; step++) {
            Vec3 at = from.lerp(to, step / (double) steps);
            if (!GroundSurface.shape(this.beetle.level(), BlockPos.containing(at.x, at.y + 1.5D, at.z)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private double highestFooting(Vec3 at) {
        double highest = Double.NEGATIVE_INFINITY;
        AABB box = this.boxAt(at);
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                double height = GroundSurface.height(this.beetle.level(), x, z, at.y);
                if (!Double.isNaN(height) && height <= at.y + SAMPLE_RISE) {
                    highest = Math.max(highest, height);
                }
            }
        }
        return highest == Double.NEGATIVE_INFINITY ? at.y : highest;
    }

    public static HerculesPath standing(long now, Vec3 at) {
        return HerculesPath.overGround(MotionPath.from(now, new Vec3(at.x, 0.0D, at.z)).build());
    }
}
