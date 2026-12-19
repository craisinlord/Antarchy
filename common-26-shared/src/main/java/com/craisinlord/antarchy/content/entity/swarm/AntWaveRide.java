package com.craisinlord.antarchy.content.entity.swarm;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AntWaveRide {
    public static final double HEIGHT = 2.2D;
    private static final Map<Player, WeakReference<AntSwarmEntity>> WAVES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final double STEERING = 0.16D;
    private static final double GRAVITY = 0.08D;
    private static final double LEAP = 0.85D;
    private static final double CLIMB = 0.55D;
    private static final double RISE_SPEED = 0.45D;
    private static final double SINK_SPEED = 0.9D;
    private static final double CLINGS = 3.0D;
    private static final int LOOK_AHEAD = 3;
    private static final int RISE = 4;
    private static final int DROP = 14;

    private double floor = Double.NaN;

    static void track(AntSwarmEntity swarm) {
        if (swarm.state() == AntSwarmState.WAVE && swarm.owner() instanceof Player rider) {
            WAVES.put(rider, new WeakReference<>(swarm));
        }
    }

    @Nullable
    public static AntSwarmEntity under(Player rider) {
        WeakReference<AntSwarmEntity> wave = WAVES.get(rider);
        AntSwarmEntity swarm = wave == null ? null : wave.get();
        if (swarm == null) {
            return null;
        }
        if (swarm.isRemoved() || swarm.level() != rider.level() || swarm.state() != AntSwarmState.WAVE) {
            WAVES.remove(rider, wave);
            return null;
        }
        return swarm;
    }

    public static boolean travel(Player rider, Vec3 input) {
        AntSwarmEntity swarm = under(rider);
        if (swarm == null || rider.isPassenger() || rider.isFallFlying() || rider.getAbilities().flying) {
            return false;
        }
        swarm.ride.carry(rider, input, swarm.waveSpeed() / 20.0D, swarm.smashes());
        return true;
    }

    void letGo() {
        this.floor = Double.NaN;
    }

    private void carry(Player rider, Vec3 input, double speed, boolean smashes) {
        Vec3 motion = rider.getDeltaMovement();
        boolean leaping = rider.onGround() && motion.y > 0.3D;
        Vec3 wish = wish(rider, input).scale(speed);
        double vx = Mth.lerp(STEERING, motion.x, wish.x);
        double vz = Mth.lerp(STEERING, motion.z, wish.z);

        double y = rider.getY();
        double target = this.target(rider, vx, vz, smashes);
        boolean climbing = rider.horizontalCollision && !rider.verticalCollision && wish.lengthSqr() > 1.0E-4D;
        boolean floating = !climbing && (leaping || motion.y != 0.0D || y - target > CLINGS);
        double vy;
        if (climbing) {
            vy = CLIMB;
        } else if (leaping) {
            vy = LEAP;
        } else if (floating) {
            vy = (motion.y - GRAVITY) * 0.98D;
            if (y + vy <= target) {
                vy = Math.min(target - y, RISE_SPEED);
                floating = false;
            }
        } else {
            vy = Math.clamp((target - y) * 0.4D, -SINK_SPEED, RISE_SPEED);
        }

        rider.makeStuckInBlock(Blocks.AIR.defaultBlockState(), Vec3.ZERO);
        rider.setDeltaMovement(vx, vy, vz);
        rider.move(MoverType.SELF, rider.getDeltaMovement());
        rider.setDeltaMovement(vx, floating ? vy : 0.0D, vz);
        rider.setOnGround(!floating);
        rider.minorHorizontalCollision = true;
        rider.resetFallDistance();
        rider.walkAnimation.update(0.0F, 0.4F, 1.0F);
    }

    private double target(Player rider, double vx, double vz, boolean smashes) {
        Level level = rider.level();
        double y = rider.getY();
        double base = Double.isNaN(this.floor) ? y : Math.clamp(this.floor, y - HEIGHT - 0.5D, y);
        double pace = Math.sqrt(vx * vx + vz * vz);
        double dx = pace < 1.0E-3D ? 0.0D : vx / pace;
        double dz = pace < 1.0E-3D ? 0.0D : vz / pace;
        double highest = Double.NaN;
        double room = HEIGHT + 2.0D;
        for (int ahead = 0; ahead <= LOOK_AHEAD; ahead++) {
            double x = rider.getX() + dx * ahead;
            double z = rider.getZ() + dz * ahead;
            double ground = AntWaveGround.footing(level, x, z, base, smashes, RISE, DROP);
            if (Double.isNaN(ground)) {
                continue;
            }
            highest = Double.isNaN(highest) ? ground : Math.max(highest, ground);
            room = Math.min(room, AntWaveGround.headroom(level, x, z, ground, base, smashes, 5));
        }
        if (Double.isNaN(highest)) {
            this.floor = y - HEIGHT;
            return Double.NEGATIVE_INFINITY;
        }
        this.floor = highest;
        return highest + Math.clamp(room - rider.getBbHeight() - 0.1D, 0.1D, HEIGHT);
    }

    private static Vec3 wish(Player rider, Vec3 input) {
        Vec3 flat = new Vec3(input.x, 0.0D, input.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return Vec3.ZERO;
        }
        return flat.normalize().yRot(-rider.getYRot() * Mth.DEG_TO_RAD);
    }
}
