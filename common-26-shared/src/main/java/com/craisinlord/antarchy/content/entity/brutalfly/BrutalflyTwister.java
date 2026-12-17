package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.DriftPayload;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BrutalflyTwister {
    static final double FORMS = 0.8D;
    static final double THROWN = 2.375D;
    static final double FLUNG = 3.25D;
    static final double THROW_DISTANCE = 11.3D;
    static final double LANE = 32.0D;
    static final double ROLL_SPEED = 6.0D;
    static final double RADIUS = 3.6D;
    private static final double PULL_RADIUS = 9.0D;
    private static final double PULL = 0.06D;
    private static final double PULL_AIRBORNE = 0.012D;
    private static final int DEBRIS_TICKS = 10;
    private static final double REACH_UP = 4.0D;
    private static final double CARRY_SECONDS = 2.8D;
    private static final double CARRY_TOP = 14.0D;
    private static final double CARRY_RADIUS = 2.0D;
    private static final double CARRY_SPIN = 7.0D;
    private static final double THROW_OUT = 0.42D;
    private static final int MOST_BLOCKS = 40;
    private static final int LIFT_EVERY_TICKS = 2;
    private static final int ROAR_TICKS = 20;
    private static final double DROP_HEIGHT = 7.0D;
    private static final double DROP_SPREAD = 3.5D;
    private static final int DROP_RISE = 4;

    private final BrutalflyFight fight;
    private final ServerLevel level;
    private final long born;
    private final long thrown;
    private final long gone;
    private final double angle;
    private final int key = BrutalflyVfx.key();
    private final MotionPath path;
    private final Map<UUID, Long> carried = new HashMap<>();
    private final Set<UUID> done = new HashSet<>();
    private final Set<Long> torn = new HashSet<>();
    private final List<BlockState> lifted = new ArrayList<>();
    private Vec3 shownAt;

    BrutalflyTwister(BrutalflyFight fight, long start, Vec3 under, double angle) {
        this.fight = fight;
        this.level = fight.level();
        this.born = start + ticks(FORMS);
        this.thrown = start + ticks(THROWN);
        long flung = start + ticks(FLUNG);
        this.gone = flung + ticks((LANE - THROW_DISTANCE) / ROLL_SPEED);
        this.angle = angle;
        this.path = MotionPath.from(this.born, under)
                .to(this.thrown - this.born, under, MotionPath.Ease.LINEAR)
                .to(flung - this.born, BossGeometry.off(under, angle, THROW_DISTANCE), MotionPath.Ease.OUT)
                .to(this.gone - this.born, BossGeometry.off(under, angle, LANE), MotionPath.Ease.LINEAR)
                .build();
    }

    private static long ticks(double seconds) {
        return Math.round(seconds * BrutalflyFight.TICKS);
    }

    boolean tick(long now) {
        if (now < this.born) {
            return false;
        }
        Vec3 at = this.fight.onFloor(this.path.at(now));
        this.fight.effects().twister(at, this.angle, now - this.born, this.key);
        if (!at.equals(this.shownAt)) {
            BrutalflyVfx.move(this.level, this.key, at);
            this.shownAt = at;
        }
        if ((now - this.born) % ROAR_TICKS == 0) {
            this.level.playSound(null, at.x, at.y, at.z, BrutalflySounds.WHIRL, this.fight.boss().getSoundSource(), 3.0F, 0.6F);
        }
        if (now >= this.thrown && now < this.gone) {
            this.draw(at);
            this.catchAt(at, now);
            if ((now - this.thrown) % LIFT_EVERY_TICKS == 0) {
                this.tear(at);
            }
        }
        this.carry(now);
        if (now >= this.gone && this.carried.isEmpty()) {
            this.end();
            return true;
        }
        return false;
    }

    void end() {
        Vec3 at = this.where(this.fight.now());
        this.fight.effects().twisterGone(at, this.key);
        for (UUID id : this.carried.keySet()) {
            Entity entity = this.level.getEntity(id);
            if (entity != null) {
                BrutalflyCarry.fling(entity, Vec3.ZERO);
            }
        }
        this.carried.clear();
        putDown(this.level, at, this.lifted);
        this.lifted.clear();
    }

    private void catchAt(Vec3 at, long now) {
        AABB area = new AABB(at.x - RADIUS - 1.0D, at.y - 1.0D, at.z - RADIUS - 1.0D, at.x + RADIUS + 1.0D, at.y + REACH_UP, at.z + RADIUS + 1.0D);
        for (Entity entity : this.level.getEntities((Entity) null, area, this::catchable)) {
            double dx = entity.getX() - at.x;
            double dz = entity.getZ() - at.z;
            if (dx * dx + dz * dz <= RADIUS * RADIUS && this.done.add(entity.getUUID())) {
                this.carried.put(entity.getUUID(), now);
            }
        }
    }

    private void draw(Vec3 at) {
        AABB area = new AABB(at.x - PULL_RADIUS, at.y - 1.0D, at.z - PULL_RADIUS, at.x + PULL_RADIUS, at.y + REACH_UP, at.z + PULL_RADIUS);
        for (Entity entity : this.level.getEntities((Entity) null, area, this::catchable)) {
            if (this.done.contains(entity.getUUID())) {
                continue;
            }
            Vec3 in = new Vec3(at.x - entity.getX(), 0.0D, at.z - entity.getZ());
            double distance = in.length();
            if (distance > RADIUS && distance <= PULL_RADIUS) {
                if (entity instanceof ServerPlayer player) {
                    Vec3 step = in.scale((player.onGround() ? PULL : PULL_AIRBORNE) / distance);
                    AntarchyNetwork.sendToPlayer(player, new DriftPayload((float) step.x, (float) step.z));
                    continue;
                }
                Vec3 step = in.scale(PULL / distance);
                entity.push(step.x, 0.0D, step.z);
                EntityMotionSync.mark(entity);
            }
        }
    }

    private boolean catchable(Entity entity) {
        if (entity instanceof ItemEntity) {
            return entity.isAlive();
        }
        return entity instanceof LivingEntity living && this.fight.boss().canTargetEntity(living);
    }

    private void carry(long now) {
        if (this.carried.isEmpty()) {
            return;
        }
        Vec3 middle = this.fight.onFloor(this.path.at(now));
        var iterator = this.carried.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Entity entity = this.level.getEntity(entry.getKey());
            if (entity == null || !this.catchable(entity)) {
                iterator.remove();
                continue;
            }
            double held = (now - entry.getValue()) / BrutalflyFight.TICKS;
            double spin = held * CARRY_SPIN;
            if (held >= CARRY_SECONDS) {
                Vec3 out = new Vec3(Math.sin(spin), 0.0D, Math.cos(spin)).scale(THROW_OUT);
                BrutalflyCarry.fling(entity, out);
                iterator.remove();
                continue;
            }
            long spun = now - entry.getValue();
            if (spun > 0 && spun % DEBRIS_TICKS == 0 && entity instanceof LivingEntity living) {
                this.fight.hit(living, BrutalflyStrike.Kind.DEBRIS, middle);
            }
            double rise = CARRY_TOP * held / CARRY_SECONDS;
            BrutalflyCarry.pull(entity, middle.add(Math.sin(spin) * CARRY_RADIUS, rise, Math.cos(spin) * CARRY_RADIUS));
        }
    }

    private void tear(Vec3 at) {
        if (this.lifted.size() >= MOST_BLOCKS || !this.level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        int floor = Mth.floor(at.y);
        int reach = Mth.ceil(RADIUS);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS) {
                    continue;
                }
                int x = Mth.floor(at.x) + dx;
                int z = Mth.floor(at.z) + dz;
                if (!this.torn.add(BlockPos.asLong(x, 0, z))) {
                    continue;
                }
                for (int dy = 2; dy >= -1; dy--) {
                    pos.set(x, floor + dy, z);
                    BlockState state = this.level.getBlockState(pos);
                    if (liftable(state) && this.level.getBlockState(pos.above()).isAir()) {
                        this.level.removeBlock(pos, false);
                        this.lifted.add(state.hasProperty(LeavesBlock.PERSISTENT) ? state.setValue(LeavesBlock.PERSISTENT, true) : state);
                        this.fight.effects().lifted(state, Vec3.atBottomCenterOf(pos));
                        if (this.lifted.size() >= MOST_BLOCKS) {
                            return;
                        }
                    }
                }
            }
        }
    }

    private static boolean liftable(BlockState state) {
        if (state.getBlock() instanceof DoublePlantBlock || !state.getFluidState().isEmpty()) {
            return false;
        }
        return state.is(BlockTags.DIRT) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.LEAVES)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN);
    }

    List<BlockState> lifted() {
        return this.lifted;
    }

    Vec3 where(long now) {
        return this.fight.onFloor(this.path.at(Math.min(now, this.gone)));
    }

    static void putDown(ServerLevel level, Vec3 at, List<BlockState> blocks) {
        for (int i = 0; i < blocks.size(); i++) {
            double angle = i * 2.39996D;
            double out = DROP_SPREAD * Math.sqrt((i + 0.5D) / blocks.size());
            BlockPos pos = BlockPos.containing(at.x + Math.sin(angle) * out, at.y + DROP_HEIGHT, at.z + Math.cos(angle) * out);
            while (!level.isEmptyBlock(pos) && pos.getY() < at.y + DROP_HEIGHT + DROP_RISE) {
                pos = pos.above();
            }
            if (level.isEmptyBlock(pos)) {
                FallingBlockEntity.fall(level, pos, blocks.get(i));
            } else {
                Block.popResource(level, BlockPos.containing(at), new ItemStack(blocks.get(i).getBlock()));
            }
        }
    }
}
