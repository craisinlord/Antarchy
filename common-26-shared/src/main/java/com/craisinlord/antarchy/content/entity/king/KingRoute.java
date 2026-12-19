package com.craisinlord.antarchy.content.entity.king;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingRoute {
    static final Size RIDER = new Size(6, 1.8D, 5.4D, 1.8D);
    static final Size KING = new Size(12, 11.0D, 16.5D, 5.5D);
    private static final double EAGER = 1.6D;
    private static final int MOST_STEPS = 2500;
    private static final double LOOK_EVERY = 3.0D;
    private static final double BODY = 5.0D;
    private static final double BODY_LOW = 1.5D;
    private static final double BODY_HIGH = 10.5D;
    private static final double BODY_APART = 4.5D;

    private final ServerLevel level;
    private final Size size;
    private final Long2ByteOpenHashMap known = new Long2ByteOpenHashMap();
    private final Long2ByteOpenHashMap blocks = new Long2ByteOpenHashMap();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    @Nullable
    private LevelChunk chunk;

    KingRoute(ServerLevel level, Size size) {
        this.level = level;
        this.size = size;
    }

    record Size(int step, double half, double tall, double apart) {
    }

    private record Step(long key, double rank) {
    }

    List<Vec3> find(Vec3 from, Vec3 to) {
        if (this.sees(from, to)) {
            return List.of(to);
        }
        Long2DoubleOpenHashMap cost = new Long2DoubleOpenHashMap();
        cost.defaultReturnValue(Double.MAX_VALUE);
        Long2LongOpenHashMap before = new Long2LongOpenHashMap();
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::rank));
        long first = BlockPos.asLong(0, 0, 0);
        cost.put(first, 0.0D);
        open.add(new Step(first, 0.0D));
        for (int steps = 0; steps < MOST_STEPS && !open.isEmpty(); steps++) {
            long key = open.poll().key();
            if (this.at(from, key).distanceTo(to) < this.size.step() * 1.5D) {
                return this.straighten(from, to, before, first, key);
            }
            double spent = cost.get(key);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        long next = BlockPos.asLong(BlockPos.getX(key) + dx, BlockPos.getY(key) + dy, BlockPos.getZ(key) + dz);
                        double total = spent + Math.sqrt(dx * dx + dy * dy + dz * dz) * this.size.step();
                        if (next != key && total < cost.get(next) && this.open(from, next)) {
                            cost.put(next, total);
                            before.put(next, key);
                            open.add(new Step(next, total + this.at(from, next).distanceTo(to) * EAGER));
                        }
                    }
                }
            }
        }
        return List.of(to);
    }

    private List<Vec3> straighten(Vec3 from, Vec3 to, Long2LongOpenHashMap before, long first, long last) {
        List<Vec3> way = new ArrayList<>();
        way.add(to);
        for (long key = last; key != first; key = before.get(key)) {
            way.add(this.at(from, key));
        }
        way.add(from);
        Collections.reverse(way);
        List<Vec3> straight = new ArrayList<>();
        int at = 0;
        while (at < way.size() - 1) {
            int next = way.size() - 1;
            while (next > at + 1 && !this.sees(way.get(at), way.get(next))) {
                next--;
            }
            straight.add(way.get(next));
            at = next;
        }
        return straight;
    }

    private Vec3 at(Vec3 from, long key) {
        return from.add(BlockPos.getX(key) * this.size.step(), BlockPos.getY(key) * this.size.step(), BlockPos.getZ(key) * this.size.step());
    }

    private boolean open(Vec3 from, long key) {
        byte seen = this.known.get(key);
        if (seen == 0) {
            seen = (byte) (this.clear(this.at(from, key)) ? 1 : -1);
            this.known.put(key, seen);
        }
        return seen > 0;
    }

    private boolean sees(Vec3 from, Vec3 to) {
        int pieces = Math.max(1, Mth.ceil(from.distanceTo(to) / (this.size.step() * 0.5D)));
        for (int i = 1; i < pieces; i++) {
            if (!this.clear(from.lerp(to, (double) i / pieces))) {
                return false;
            }
        }
        return true;
    }

    List<Vec3> clearest(Vec3 from, List<List<Vec3>> ways) {
        List<Vec3> best = ways.getFirst();
        int least = Integer.MAX_VALUE;
        for (List<Vec3> way : ways) {
            int met = 0;
            Vec3 last = from;
            for (Vec3 point : way) {
                met += met < least ? this.met(last, point, least - met) : 0;
                last = point;
            }
            if (met < least) {
                least = met;
                best = way;
            }
            if (met == 0) {
                break;
            }
        }
        return best;
    }

    private int met(Vec3 from, Vec3 to, int enough) {
        int met = 0;
        int pieces = Math.max(1, Mth.ceil(from.distanceTo(to) / LOOK_EVERY));
        for (int i = 1; i < pieces && met < enough; i++) {
            met += this.crowded(from.lerp(to, (double) i / pieces));
        }
        return met;
    }

    int crowded(Vec3 feet) {
        int met = 0;
        for (double x = -BODY; x <= BODY; x += BODY) {
            for (double z = -BODY; z <= BODY; z += BODY) {
                for (double y = BODY_LOW; y <= BODY_HIGH; y += BODY_APART) {
                    met += this.solid(feet.x + x, feet.y + y, feet.z + z) ? 1 : 0;
                }
            }
        }
        return met;
    }

    boolean clear(Vec3 feet) {
        for (double y = 0.0D; y <= this.size.tall(); y += this.size.apart()) {
            for (double x = -this.size.half(); x <= this.size.half(); x += this.size.apart()) {
                for (double z = -this.size.half(); z <= this.size.half(); z += this.size.apart()) {
                    if (this.solid(feet.x + x, feet.y + y, feet.z + z)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    boolean solid(double x, double y, double z) {
        this.pos.set(x, y, z);
        long key = this.pos.asLong();
        byte seen = this.blocks.get(key);
        if (seen == 0) {
            seen = (byte) (this.solidNow() ? 1 : -1);
            this.blocks.put(key, seen);
        }
        return seen > 0;
    }

    private boolean solidNow() {
        int chunkX = this.pos.getX() >> 4;
        int chunkZ = this.pos.getZ() >> 4;
        if (this.chunk == null || this.chunk.getPos().x() != chunkX || this.chunk.getPos().z() != chunkZ) {
            this.chunk = this.level.getChunkSource().getChunkNow(chunkX, chunkZ);
        }
        return this.chunk != null && !this.chunk.getBlockState(this.pos).getCollisionShape(this.level, this.pos).isEmpty();
    }
}
