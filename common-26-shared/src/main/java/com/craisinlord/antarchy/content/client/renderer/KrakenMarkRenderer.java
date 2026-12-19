package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenWater;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenMarkRenderer {
    private static final double GROWS_TICKS = 5.0D;
    private static final double RIM = 0.4D;
    private static final double EDGE = 0.14D;
    private static final double LIFT = 0.03D;
    private static final double POOL_TOP = 0.875D;
    private static final int SEARCH_UP = 2;
    private static final int SEARCH_DOWN = 4;
    private static final int FINE = 8;
    private static final int COARSE = 4;
    private static final double COARSE_FROM = 5.0D;
    private static final double UNSEEN = Double.POSITIVE_INFINITY;
    private static final Long2DoubleOpenHashMap GROUND = new Long2DoubleOpenHashMap();
    private static WeakReference<Seen> seen = new WeakReference<>(null);

    static {
        GROUND.defaultReturnValue(UNSEEN);
    }

    private KrakenMarkRenderer() {
    }

    private record Seen(ClientLevel level, long tick, int count, List<Entity> marking) {
    }

    interface Quads {
        void add(float x0, float x1, float y, float z, float depth, int colour);
    }

    static void render(Quads quads, Vec3 eye, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        for (Entity entity : marking(level)) {
            if (entity.isRemoved()) {
                continue;
            }
            if (entity instanceof KrakenBomb bomb && bomb.markFill(time) >= 0.0D) {
                KrakenEntity owner = bomb.owner();
                mark(quads, eye, level, owner == null ? null : owner.water(), bomb.markSpot(), KrakenBomb.LOB_RADIUS, bomb.markFill(time), bomb.markAge(time));
            } else if (entity instanceof KrakenEntity kraken && kraken.fallMarkFill(time) >= 0.0D) {
                mark(quads, eye, level, null, kraken.fallMark(), kraken.fallMarkRadius(), kraken.fallMarkFill(time), kraken.fallMarkAge(time));
            }
        }
    }

    private static void mark(Quads quads, Vec3 eye, ClientLevel level, @Nullable KrakenWater water, Vec3 center, double full, double fill, double age) {
        double radius = full * Math.clamp(age / GROWS_TICKS, 0.0D, 1.0D);
        KrakenWater.Pool pool = water == null ? null : poolUnder(water, center);
        int pixels = full > COARSE_FROM ? COARSE : FINE;
        for (int x = Mth.floor(center.x - radius); x <= Mth.floor(center.x + radius); x++) {
            for (int z = Mth.floor(center.z - radius); z <= Mth.floor(center.z + radius); z++) {
                double top = pool == null ? groundSeen(level, x, center.y, z) : poolTop(pool, x, z);
                if (!Double.isNaN(top)) {
                    block(quads, eye, center, x, top + LIFT, z, radius, radius * fill, pixels);
                }
            }
        }
    }

    @Nullable
    private static KrakenWater.Pool poolUnder(KrakenWater water, Vec3 center) {
        for (KrakenWater.Pool pool : water.pools()) {
            if (Math.hypot(center.x - pool.center.x, center.z - pool.center.z) < pool.width && Math.abs(center.y - pool.center.y) <= pool.depth + 1.0D) {
                return pool;
            }
        }
        return null;
    }

    private static double poolTop(KrakenWater.Pool pool, int x, int z) {
        double top = pool.surfaceAbove(x + 0.5D, z + 0.5D);
        return top - 1.0D + POOL_TOP;
    }

    private static List<Entity> marking(ClientLevel level) {
        Seen known = seen.get();
        if (known == null || known.level() != level || known.tick() != level.getGameTime() || known.count() != level.getEntityCount()) {
            List<Entity> marking = new ArrayList<>();
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof KrakenBomb || entity instanceof KrakenEntity) {
                    marking.add(entity);
                }
            }
            GROUND.clear();
            known = new Seen(level, level.getGameTime(), level.getEntityCount(), marking);
            seen = new WeakReference<>(known);
        }
        return known.marking();
    }

    private static double groundSeen(ClientLevel level, int x, double y, int z) {
        long column = BlockPos.asLong(x, Mth.floor(y), z);
        double ground = GROUND.get(column);
        if (ground == UNSEEN) {
            ground = ground(level, x, y, z);
            GROUND.put(column, ground);
        }
        return ground;
    }

    private static double ground(ClientLevel level, int x, double y, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, Mth.floor(y) + SEARCH_UP, z);
        for (int i = 0; i <= SEARCH_UP + SEARCH_DOWN; i++, at.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(at);
            double solid = state.getCollisionShape(level, at).max(Direction.Axis.Y);
            double wet = state.getFluidState().isEmpty() ? 0.0D : state.getFluidState().getHeight(level, at);
            double top = Math.max(Math.max(0.0D, solid), wet);
            if (top > 0.0D) {
                return at.getY() + top;
            }
        }
        return Double.NaN;
    }

    private static void block(Quads quads, Vec3 eye, Vec3 center, int x, double y, int z, double radius, double filled, int pixels) {
        double pixel = 1.0D / pixels;
        for (int j = 0; j < pixels; j++) {
            double dz = z + (j + 0.5D) * pixel - center.z;
            int from = 0;
            int colour = 0;
            for (int i = 0; i <= pixels; i++) {
                int next = i == pixels ? 0 : colour(Math.hypot(x + (i + 0.5D) * pixel - center.x, dz), radius, filled, pixel);
                if (i < pixels && next == colour) {
                    continue;
                }
                if (colour != 0) {
                    quads.add((float) (x + from * pixel - eye.x), (float) (x + i * pixel - eye.x), (float) (y - eye.y), (float) (z + j * pixel - eye.z),
                            (float) pixel, colour);
                }
                from = i;
                colour = next;
            }
        }
    }

    private static int colour(double distance, double radius, double filled, double pixel) {
        if (distance >= radius) {
            return 0;
        }
        boolean rim = distance > radius - RIM;
        boolean edge = Math.abs(distance - filled) < Math.max(EDGE, pixel * 0.5D);
        double pale = edge ? 1.0D : rim ? 0.35D : 0.0D;
        double alpha = rim ? 0.95D : edge ? 0.9D : distance < filled ? 0.66D : 0.3D;
        return ARGB.color(channel(alpha), channel(Mth.lerp(pale, 0.93D, 1.0D)), channel(Mth.lerp(pale, 0.1D, 0.8D)), channel(Mth.lerp(pale, 0.46D, 0.9D)));
    }

    private static int channel(double value) {
        return (int) Math.round(value * 255.0D);
    }
}
