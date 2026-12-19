package com.craisinlord.antarchy.content.entity.bug;

import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class Goo {
    public static final int CELLS = 6;
    public static final double RADIUS = 1.7D;
    public static final int LASTS = 240;
    public static final int DRIES = 20;
    private static final double DRAG = 0.99D;

    private Goo() {
    }

    public static List<SpitBugProjectileEntity> puddles(Level level, Vec3 near, double range) {
        return new ArrayList<>(level.getEntitiesOfClass(SpitBugProjectileEntity.class,
                new AABB(near.x - range, near.y - 6.0D, near.z - range, near.x + range, near.y + 6.0D, near.z + range),
                one -> one.isLingering() && !one.isDrying()));
    }

    @Nullable
    public static SpitBugProjectileEntity puddleUnder(Entity entity) {
        for (SpitBugProjectileEntity one : entity.level().getEntitiesOfClass(SpitBugProjectileEntity.class, entity.getBoundingBox().inflate(2.0D, 0.6D, 2.0D))) {
            if (one.isLingering() && covers(one, entity)) {
                return one;
            }
        }
        return null;
    }

    public static boolean covers(Entity puddle, Entity entity) {
        double far = RADIUS + entity.getBbWidth() * 0.25D;
        return BugFlight.flat(puddle.position(), entity.position()) < far
                && entity.getBoundingBox().minY < puddle.getY() + 0.6D && entity.getBoundingBox().maxY > puddle.getY() - 0.6D;
    }

    public static Vec3 throwTo(Vec3 from, Vec3 to, int ticks, double gravity, boolean slowsFirst) {
        double reach = 0.0D;
        double drop = 0.0D;
        double speed = 1.0D;
        double fall = 0.0D;
        for (int i = 0; i < ticks; i++) {
            if (slowsFirst) {
                speed *= DRAG;
                fall = (fall + gravity) * DRAG;
            }
            reach += speed;
            drop += fall;
            if (!slowsFirst) {
                speed *= DRAG;
                fall = fall * DRAG + gravity;
            }
        }
        Vec3 way = to.subtract(from);
        return new Vec3(way.x / reach, (way.y + drop) / reach, way.z / reach);
    }

    public static float[] lie(Level level, Vec3 middle) {
        float[] heights = new float[CELLS * CELLS];
        int west = (int) Math.round(middle.x) - CELLS / 2;
        int north = (int) Math.round(middle.z) - CELLS / 2;
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int i = 0; i < heights.length; i++) {
            heights[i] = Float.NaN;
            boolean open = false;
            for (int down = 1; down >= -2; down--) {
                block.set(west + i % CELLS, (int) Math.floor(middle.y + 0.01D) + down, north + i / CELLS);
                VoxelShape shape = level.getBlockState(block).getCollisionShape(level, block);
                double top = shape.isEmpty() ? 0.0D : block.getY() + shape.max(Direction.Axis.Y);
                if (open && !shape.isEmpty()) {
                    heights[i] = (float) (top - middle.y);
                    break;
                }
                open = shape.isEmpty() || open && top < block.getY() + 0.9D;
            }
        }
        return heights;
    }
}
