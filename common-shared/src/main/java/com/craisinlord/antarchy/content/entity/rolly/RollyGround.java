package com.craisinlord.antarchy.content.entity.rolly;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class RollyGround {
    private static final int DEEPEST = 6;
    private static final int DIRECTIONS = 16;
    private static final int SLOPE_REACH = 14;
    private static final double MIDDLE = 0.45D;

    private RollyGround() {
    }

    record Way(Vec3 direction, int length, double rise) {
    }

    static Vec3 toLocal(Entity entity, Vec3 world) {
        return GravityRotationUtil.vecWorldToPlayer(world, GravityApi.getGravityDirection(entity));
    }

    static Vec3 toWorld(Entity entity, Vec3 local) {
        return GravityRotationUtil.vecPlayerToWorld(local, GravityApi.getGravityDirection(entity));
    }

    static Vec3 facing(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
    }

    static Vec3 flat(Vec3 local) {
        Vec3 flat = new Vec3(local.x, 0.0D, local.z);
        return flat.lengthSqr() < 1.0E-6D ? Vec3.ZERO : flat.normalize();
    }

    static boolean clear(Mob mob, Vec3 to) {
        Vec3 up = toWorld(mob, new Vec3(0.0D, MIDDLE, 0.0D));
        return mob.level().clip(new ClipContext(mob.position().add(up), to.add(up), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS;
    }

    private static BlockPos cell(Mob mob, double x, double y, double z) {
        return BlockPos.containing(mob.position().add(toWorld(mob, new Vec3(x, y, z))));
    }

    private static boolean open(Mob mob, BlockPos pos) {
        return mob.level().getBlockState(pos).getCollisionShape(mob.level(), pos).isEmpty();
    }

    private static double floor(Mob mob, double x, double z, double last) {
        double start = last + 1.5D;
        if (!open(mob, cell(mob, x, start, z))) {
            return Double.NaN;
        }
        for (int i = 1; i <= DEEPEST + 1; i++) {
            BlockPos pos = cell(mob, x, start - i, z);
            if (!mob.level().getFluidState(pos).isEmpty()) {
                return Double.NaN;
            }
            if (!open(mob, pos)) {
                return last + 2 - i;
            }
        }
        return Double.NaN;
    }

    static Way look(Mob mob, Vec3 direction, int most) {
        double height = 0.0D;
        int length = 0;
        for (int i = 1; i <= most; i++) {
            double next = floor(mob, direction.x * i, direction.z * i, height);
            if (Double.isNaN(next)) {
                break;
            }
            height = next;
            length = i;
        }
        return new Way(direction, length, height);
    }

    private static Vec3 direction(int index) {
        double angle = index * Math.PI * 2.0D / DIRECTIONS;
        return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
    }

    static Way escape(Mob mob, Vec3 threat) {
        Vec3 away = flat(toLocal(mob, mob.position().subtract(threat)));
        Way best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            Way way = look(mob, direction(i), 6);
            double score = way.length() * 0.6D - way.rise() * 0.8D + way.direction().dot(away) * 2.6D;
            if (score > bestScore) {
                bestScore = score;
                best = way;
            }
        }
        return best;
    }

    static Way downhill(Mob mob) {
        Way best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            Way way = look(mob, direction(i), 8);
            double score = way.length() * 0.15D - way.rise();
            if (score > bestScore) {
                bestScore = score;
                best = way;
            }
        }
        return best;
    }

    static Vec3 slope(Mob mob) {
        Vec3 best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            Vec3 direction = direction(i);
            double height = 0.0D;
            for (int k = 1; k <= SLOPE_REACH; k++) {
                height = floor(mob, direction.x * k, direction.z * k, height);
                if (Double.isNaN(height) || height < -1.0D) {
                    break;
                }
                double score = height - k * 0.15D;
                if (height >= 2.0D && score > bestScore) {
                    bestScore = score;
                    best = mob.position().add(toWorld(mob, new Vec3(direction.x * k, height, direction.z * k)));
                }
            }
        }
        return best;
    }
}
