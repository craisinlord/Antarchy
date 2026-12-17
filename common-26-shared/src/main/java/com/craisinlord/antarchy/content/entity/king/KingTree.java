package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingTree {
    private static final int[][] LEVELS = {{150, 215}, {214, 262}, {288, 345}};
    private static final double TREE_REACH = 280.0D;
    private static final double PATROL_RADIUS = 128.0D;
    private static final double PATROL_HEIGHT = 190.0D;
    private static final int PATROL_SEGMENT_TICKS = 40;
    private static final double PATROL_STEP = Mth.TWO_PI / 40.0D;
    private static final double SEARCH_REACH = 44.0D;
    private static final double STAIR_RADIUS = 6.0D;
    private static final double STAIR_STEP = 1.4D;
    private static final int MOST_STEPS = 200;
    private static final int STAIR_BLOCKS_PER_TICK = 24;
    private static final int MELT_BLOCKS_PER_TICK = 48;
    private static final int CLIMB_LIMIT_TICKS = 20 * 40;
    private static final double UP_THERE = 6.0D;
    private static final int ROOM_CELLS = 49;
    private static final int ROOM_NEEDED = 34;

    private final KingFight fight;
    @Nullable
    private Vec3 center;
    private double base;
    private double patrolAngle;
    private final Set<BlockPos> stair = new LinkedHashSet<>();
    private final List<BlockPos> building = new ArrayList<>();
    private final Set<BlockPos> planned = new HashSet<>();
    private final ArrayDeque<BlockPos> melting = new ArrayDeque<>();
    @Nullable
    private Vec3 landing;
    private long climbStarted = -1L;

    KingTree(KingFight fight) {
        this.fight = fight;
    }

    public void setHome(Vec3 center, double minimumY, double angle) {
        this.center = new Vec3(center.x, 0.0D, center.z);
        this.base = minimumY - 24.0D;
        this.patrolAngle = angle;
    }

    public boolean isFor(Vec3 center) {
        return this.center != null && Math.abs(this.center.x - center.x) < 1.0D && Math.abs(this.center.z - center.z) < 1.0D;
    }

    public boolean hasHome() {
        return this.center != null;
    }

    boolean here() {
        if (this.center == null) {
            return false;
        }
        Vec3 at = this.fight.boss().position();
        return Math.hypot(at.x - this.center.x, at.z - this.center.z) < TREE_REACH && at.y > this.base + 60.0D;
    }

    public boolean climbing() {
        return this.climbStarted >= 0L;
    }

    public void patrol(long now) {
        KingEntity boss = this.fight.boss();
        if (this.center == null || boss.hasPath()) {
            return;
        }
        this.patrolAngle += PATROL_STEP;
        Vec3 next = new Vec3(this.center.x + Math.sin(this.patrolAngle) * PATROL_RADIUS, this.base + PATROL_HEIGHT
                + Math.sin(this.patrolAngle * 3.0D) * 6.0D, this.center.z + Math.cos(this.patrolAngle) * PATROL_RADIUS);
        Vec3 from = boss.position();
        double distance = from.distanceTo(next);
        int ticks = Math.max(PATROL_SEGMENT_TICKS, (int) (distance / 0.9D));
        boss.setFlying(true);
        boss.turnTo(KingFight.angleTo(from, next), 360.0F);
        boss.followPath(MotionPath.from(now, from).to(ticks, next, MotionPath.Ease.LINEAR).build());
    }

    void climb() {
        KingEntity boss = this.fight.boss();
        if (!this.here() || boss.stage() > LEVELS.length) {
            return;
        }
        Player lead = null;
        for (Player player : this.fight.players()) {
            if (lead == null || player.distanceTo(boss) < lead.distanceTo(boss)) {
                lead = player;
            }
        }
        if (lead == null) {
            return;
        }
        int[] band = LEVELS[boss.stage() - 1];
        if (lead.getY() >= this.base + band[0]) {
            return;
        }
        Vec3 spot = this.findLevel(lead.position(), band);
        if (spot == null) {
            return;
        }
        this.landing = spot;
        this.climbStarted = this.fight.now();
        this.buildStair(lead.blockPosition(), BlockPos.containing(spot));
        this.fight.chooser().rise(spot.add(KingFight.flat(lead.position(), spot).scale(14.0D)));
    }

    @Nullable
    private Vec3 findLevel(Vec3 near, int[] band) {
        ServerLevel level = this.fight.level();
        int top = (int) (this.base + band[1]);
        int bottom = (int) (this.base + band[0]);
        Emptiness empty = new Emptiness(level);
        Vec3 best = null;
        double bestScore = 0.0D;
        for (double radius = 4.0D; radius <= SEARCH_REACH; radius += 4.0D) {
            double penalty = radius * 0.15D;
            if (best != null && ROOM_CELLS - penalty <= bestScore) {
                break;
            }
            int count = Math.max(6, (int) (radius * 1.5D));
            for (int i = 0; i < count; i++) {
                double angle = Mth.TWO_PI * i / count;
                int x = Mth.floor(near.x + Math.sin(angle) * radius);
                int z = Mth.floor(near.z + Math.cos(angle) * radius);
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                int feet = Integer.MIN_VALUE;
                int clear = 0;
                for (int y = top + 1; y >= bottom - 1; y--) {
                    boolean open = empty.at(x, y, z);
                    if (!open && clear >= 2 && y + 1 <= top) {
                        feet = y + 1;
                        break;
                    }
                    clear = open ? clear + 1 : 0;
                }
                if (feet == Integer.MIN_VALUE) {
                    continue;
                }
                int y = feet;
                int need = Math.max(ROOM_NEEDED, (int) Math.floor(bestScore + penalty) + 1);
                int room = 0;
                int left = ROOM_CELLS;
                for (int dx = -3; dx <= 3 && room + left >= need; dx++) {
                    for (int dz = -3; dz <= 3 && room + left >= need; dz++) {
                        left--;
                        if (stand(empty, x + dx, y, z + dz) || stand(empty, x + dx, y - 1, z + dz) || stand(empty, x + dx, y + 1, z + dz)) {
                            room++;
                        }
                    }
                }
                double score = room - penalty;
                if (left == 0 && room >= ROOM_NEEDED && score > bestScore) {
                    bestScore = score;
                    best = new Vec3(x + 0.5D, y, z + 0.5D);
                }
            }
            if (best != null && bestScore > 40.0D) {
                break;
            }
        }
        return best;
    }

    private static boolean stand(Emptiness empty, int x, int feet, int z) {
        return !empty.at(x, feet - 1, z) && empty.at(x, feet, z) && empty.at(x, feet + 1, z);
    }

    private static final class Emptiness {
        private final ServerLevel level;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final Long2ByteOpenHashMap known = new Long2ByteOpenHashMap();

        Emptiness(ServerLevel level) {
            this.level = level;
        }

        boolean at(int x, int y, int z) {
            long key = BlockPos.asLong(x, y, z);
            byte seen = this.known.get(key);
            if (seen != 0) {
                return seen > 0;
            }
            boolean open = this.level.getBlockState(this.pos.set(x, y, z)).getCollisionShape(this.level, this.pos).isEmpty();
            this.known.put(key, open ? (byte) 1 : (byte) -1);
            return open;
        }
    }

    private void buildStair(BlockPos from, BlockPos to) {
        this.building.clear();
        Vec3 start = Vec3.atBottomCenterOf(from);
        Vec3 end = Vec3.atBottomCenterOf(to);
        Vec3 toward = KingFight.flat(start, end);
        Vec3 middle = start.add(toward.scale(STAIR_RADIUS));
        double angle = Math.atan2(start.x - middle.x, start.z - middle.z);
        int y = from.getY() - 1;
        int lastY = to.getY() - 1;
        Vec3 point = start;
        for (int step = 0; step < MOST_STEPS && y < lastY; step++) {
            angle += STAIR_STEP / STAIR_RADIUS;
            y++;
            for (double r = STAIR_RADIUS - 1.0D; r <= STAIR_RADIUS + 1.01D; r += 1.0D) {
                point = new Vec3(middle.x + Math.sin(angle) * r, y, middle.z + Math.cos(angle) * r);
                this.plan(BlockPos.containing(point));
            }
            point = new Vec3(middle.x + Math.sin(angle) * STAIR_RADIUS, y, middle.z + Math.cos(angle) * STAIR_RADIUS);
        }
        Vec3 bridgeFrom = new Vec3(point.x, lastY, point.z);
        double length = bridgeFrom.distanceTo(new Vec3(end.x, lastY, end.z));
        Vec3 way = KingFight.flat(bridgeFrom, end);
        Vec3 side = new Vec3(-way.z, 0.0D, way.x);
        for (double s = 0.0D; s <= length; s += 0.7D) {
            for (int w = -1; w <= 1; w++) {
                this.plan(BlockPos.containing(bridgeFrom.add(way.scale(s)).add(side.scale(w))));
            }
        }
    }

    private void plan(BlockPos pos) {
        BlockPos fixed = pos.immutable();
        if (this.planned.add(fixed)) {
            this.building.add(fixed);
        }
    }

    void tick(long now) {
        ServerLevel level = this.fight.level();
        Block cloud = AntarchyObjects.CLOUD_BLOCK.get();
        for (int i = 0; i < STAIR_BLOCKS_PER_TICK && !this.building.isEmpty(); i++) {
            BlockPos pos = this.building.removeFirst();
            this.planned.remove(pos);
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, cloud.defaultBlockState(), Block.UPDATE_ALL);
                this.stair.add(pos);
                if (i % 6 == 0) {
                    level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 2, 0.3D, 0.2D, 0.3D, 0.01D);
                }
            }
        }
        if (!this.climbing()) {
            return;
        }
        boolean allUp = this.landing != null;
        for (Player player : this.fight.players()) {
            if (this.landing == null || player.getY() < this.landing.y - UP_THERE) {
                allUp = false;
            }
        }
        if (allUp || now - this.climbStarted > CLIMB_LIMIT_TICKS) {
            this.climbStarted = -1L;
            this.meltSoon();
            this.fight.rescan();
        }
    }

    private void meltSoon() {
        if (!this.stair.isEmpty()) {
            this.fight.effects().sound(BlockSounds.vanilla("block.snow.break"), this.fight.boss().position(), 2.0F, 0.6F);
        }
        this.melting.addAll(this.stair);
        this.stair.clear();
        this.building.clear();
        this.planned.clear();
        this.climbStarted = -1L;
    }

    void melt() {
        ServerLevel level = this.fight.level();
        Block cloud = AntarchyObjects.CLOUD_BLOCK.get();
        this.meltSoon();
        List<BlockPos> waiting = new ArrayList<>();
        int i = 0;
        while (!this.melting.isEmpty()) {
            BlockPos pos = this.melting.removeFirst();
            if (!this.meltOne(level, cloud, pos, i++)) {
                waiting.add(pos);
            }
        }
        this.melting.addAll(waiting);
    }

    public void tickMelting() {
        if (this.melting.isEmpty()) {
            return;
        }
        ServerLevel level = this.fight.level();
        Block cloud = AntarchyObjects.CLOUD_BLOCK.get();
        int tries = Math.min(MELT_BLOCKS_PER_TICK, this.melting.size());
        for (int i = 0; i < tries; i++) {
            BlockPos pos = this.melting.removeFirst();
            if (!this.meltOne(level, cloud, pos, i)) {
                this.melting.addLast(pos);
            }
        }
    }

    private boolean meltOne(ServerLevel level, Block cloud, BlockPos pos, int i) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        if (level.getBlockState(pos).is(cloud)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (i % 5 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 2, 0.3D, 0.2D, 0.3D, 0.01D);
            }
        }
        return true;
    }

    @Nullable
    Vec3 cloudOver(Vec3 at, int reach) {
        ServerLevel level = this.fight.level();
        Block cloud = AntarchyObjects.CLOUD_BLOCK.get();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int x = Mth.floor(at.x);
        int z = Mth.floor(at.z);
        int from = Mth.floor(at.y) + 2;
        boolean blocked = false;
        for (int y = from; y < from + reach && y < level.getMaxY(); y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (state.is(cloud)) {
                return new Vec3(x + 0.5D, y, z + 0.5D);
            }
            if (!state.isAir()) {
                blocked = true;
            }
        }
        if (!blocked && !this.here() && level.canSeeSky(BlockPos.containing(at).above())) {
            return new Vec3(at.x, at.y + 30.0D, at.z);
        }
        return null;
    }

    public void save(CompoundTag tag) {
        if (!this.stair.isEmpty() || !this.melting.isEmpty()) {
            long[] placed = new long[this.stair.size() + this.melting.size()];
            int i = 0;
            for (BlockPos pos : this.stair) {
                placed[i++] = pos.asLong();
            }
            for (BlockPos pos : this.melting) {
                placed[i++] = pos.asLong();
            }
            tag.putLongArray("KingStair", placed);
        }
        if (this.center == null) {
            return;
        }
        CompoundTag tree = new CompoundTag();
        tree.putDouble("X", this.center.x);
        tree.putDouble("Z", this.center.z);
        tree.putDouble("Base", this.base);
        tree.putDouble("Angle", this.patrolAngle);
        tag.put("KingTree", tree);
    }

    public void load(CompoundTag tag) {
        for (long placed : tag.getLongArray("KingStair").orElse(new long[0])) {
            this.melting.add(BlockPos.of(placed));
        }
        if (!tag.contains("KingTree")) {
            return;
        }
        CompoundTag tree = tag.getCompoundOrEmpty("KingTree");
        this.center = new Vec3(tree.getDoubleOr("X", 0.0D), 0.0D, tree.getDoubleOr("Z", 0.0D));
        this.base = tree.getDoubleOr("Base", 0.0D);
        this.patrolAngle = tree.getDoubleOr("Angle", 0.0D);
    }
}
