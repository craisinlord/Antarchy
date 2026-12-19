package com.craisinlord.antarchy.content.entity.mole;

import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MoleFling {
    public static final double RANGE = 14.0D;

    private static final double GRAVITY = 0.04D;
    private static final double DRAG = 0.98D;
    private static final double TOUCH = 0.2D;
    private static final double SPLASH = 0.9D;
    private static final int LATE_TICKS = 20;
    private static final int HIGHEST_ARC_TICKS = 24;
    private static final int ARC_STEP_TICKS = 3;
    private static final double CLOD_WIDTH = 1.0D;
    private static final double[] HAND_REACHES = {1.8D, 0.9D, 0.0D, -0.9D};

    private final List<FallingBlockEntity> clods;
    private final BlockState dirt;
    private final int lastTick;
    private int age;

    public MoleFling(List<FallingBlockEntity> clods, BlockState dirt, int flightTicks) {
        this.clods = clods;
        this.dirt = dirt;
        this.lastTick = flightTicks + LATE_TICKS;
    }

    @Nullable
    public static BlockPos handFor(ServerLevel level, Vec3 feet, Vec3 spot) {
        Vec3 way = spot.subtract(feet).multiply(1.0D, 0.0D, 1.0D).normalize();
        for (double reach : HAND_REACHES) {
            BlockPos hand = BlockPos.containing(feet.add(way.scale(reach)).add(0.0D, 1.0D, 0.0D));
            if (level.getBlockState(hand).isAir() && clearArc(level, Vec3.atBottomCenterOf(hand), landing(spot)) > 0) {
                return hand;
            }
        }
        return null;
    }

    public static Vec3 landing(Vec3 spot) {
        return spot.add(0.0D, 0.3D, 0.0D);
    }

    public static int flightTicks(ServerLevel level, Vec3 from, Vec3 to) {
        int clear = clearArc(level, from, to);
        return clear > 0 ? clear : quickest(from, to);
    }

    private static int quickest(Vec3 from, Vec3 to) {
        return (int) Math.round(6.0D + to.subtract(from).length() / 1.3D);
    }

    private static int clearArc(ServerLevel level, Vec3 from, Vec3 to) {
        int quickest = quickest(from, to);
        for (int ticks = quickest; ticks <= quickest + HIGHEST_ARC_TICKS; ticks += ARC_STEP_TICKS) {
            if (isClear(level, from, launch(from, to, ticks), ticks)) {
                return ticks;
            }
        }
        return 0;
    }

    private static boolean isClear(ServerLevel level, Vec3 from, Vec3 launch, int ticks) {
        Vec3 at = from;
        Vec3 motion = launch;
        for (int i = 0; i < ticks - 2; i++) {
            motion = motion.add(0.0D, -GRAVITY, 0.0D);
            at = at.add(motion);
            motion = motion.scale(DRAG);
            if (!level.noCollision(AABB.ofSize(at.add(0.0D, CLOD_WIDTH * 0.5D, 0.0D), CLOD_WIDTH, CLOD_WIDTH, CLOD_WIDTH))) {
                return false;
            }
        }
        return true;
    }

    public static Vec3 launch(Vec3 from, Vec3 to, int ticks) {
        double reach = 0.0D;
        double speed = 1.0D;
        double fallen = 0.0D;
        double falling = 0.0D;
        for (int i = 0; i < ticks; i++) {
            reach += speed;
            speed *= DRAG;
            falling -= GRAVITY;
            fallen += falling;
            falling *= DRAG;
        }
        Vec3 way = to.subtract(from);
        return new Vec3(way.x / reach, (way.y - fallen) / reach, way.z / reach);
    }

    public static BlockState dirtUnder(ServerLevel level, BlockPos floor) {
        BlockState state = level.getBlockState(floor);
        return MoleDirt.isDiggable(level, floor, state) && state.isCollisionShapeFullBlock(level, floor) ? state : Blocks.COARSE_DIRT.defaultBlockState();
    }

    public boolean tick(ServerLevel level, Predicate<LivingEntity> hit) {
        this.age++;
        boolean struck = false;
        for (FallingBlockEntity clod : this.clods) {
            boolean landed = clod.isRemoved() || this.age >= this.lastTick;
            AABB reach = landed ? new AABB(clod.position(), clod.position()).inflate(SPLASH) : clod.getBoundingBox().inflate(TOUCH);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, reach)) {
                struck = struck || hit.test(entity);
            }
            if (landed) {
                this.crumble(level, clod);
            }
        }
        if (struck) {
            this.clods.forEach(clod -> {
                if (!clod.isRemoved()) {
                    this.crumble(level, clod);
                }
            });
            return true;
        }
        this.clods.removeIf(FallingBlockEntity::isRemoved);
        return this.clods.isEmpty();
    }

    private void crumble(ServerLevel level, FallingBlockEntity clod) {
        Vec3 at = clod.position();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.dirt), at.x, at.y + 0.3D, at.z, 24, 0.3D, 0.2D, 0.3D, 0.1D);
        level.playSound(null, at.x, at.y, at.z, BlockSounds.breaking(level, this.dirt), SoundSource.HOSTILE, 0.8F, 0.8F);
        clod.discard();
    }
}
