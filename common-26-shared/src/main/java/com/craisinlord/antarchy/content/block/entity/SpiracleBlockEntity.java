package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.SpiracleBlock;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SpiracleBlockEntity extends BlockEntity {
    public static final int CALM_INTERVAL = 20 * 25;
    public static final int PANIC_INTERVAL = 20 * 5;
    private static final int EXHALE_TICKS = 24;
    private static final int REACH = 6;
    private static final double PUSH = 0.16D;
    private static final double LAUNCH = 1.25D;

    private static final int HAZE_INTERVAL = 60;
    private static final int HAZE_DURATION = 200;
    private static final float HAZE_RADIUS = 2.8F;
    private static final int STINKY_TICKS = 120;

    private double phase = -1.0D;
    private int hazeCooldown;
    private int exhaleTicks;
    private float pressure;

    public SpiracleBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.SPIRACLE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiracleBlockEntity spiracle) {
        if (level instanceof ServerLevel serverLevel) {
            spiracle.tick(serverLevel, pos, state);
        }
    }

    private void tick(ServerLevel level, BlockPos pos, BlockState state) {
        boolean breathing;
        boolean starting = false;
        boolean powered = state.getValue(SpiracleBlock.POWERED);
        if (powered) {
            breathing = true;
            starting = !state.getValue(SpiracleBlock.OPEN);
            this.exhaleTicks = 0;
        } else if (CavarynHordeManager.isCavaryn(level)) {
            if (this.phase < 0.0D) {
                this.phase = (level.getGameTime() % CALM_INTERVAL) / (double) CALM_INTERVAL;
            }
            if (level.getGameTime() % 20L == 0L) {
                this.pressure = CavarynHordeManager.pressureNear(level, pos, 64.0D);
            }
            float interval = Mth.lerp(this.pressure, CALM_INTERVAL, PANIC_INTERVAL);
            this.phase += 1.0D / interval;
            if (this.phase >= 1.0D) {
                this.phase -= Math.floor(this.phase);
                this.exhaleTicks = EXHALE_TICKS;
                starting = true;
            }
            breathing = this.exhaleTicks > 0;
            if (this.exhaleTicks > 0) {
                this.exhaleTicks--;
            }
        } else {
            breathing = false;
        }

        if (breathing != state.getValue(SpiracleBlock.OPEN)) {
            level.setBlock(pos, state.setValue(SpiracleBlock.OPEN, breathing), Block.UPDATE_CLIENTS);
        }
        if (!breathing) {
            return;
        }
        Direction facing = state.getValue(SpiracleBlock.FACING);
        if (this.hazeCooldown > 0) {
            this.hazeCooldown--;
        }
        if (starting || this.hazeCooldown <= 0) {
            this.releaseHaze(level, pos, facing);
            this.hazeCooldown = HAZE_INTERVAL;
        }
        if (starting) {
            level.playSound(null, pos, SoundEvents.BREEZE_INHALE, SoundSource.BLOCKS, 0.9F, 0.5F);
            level.playSound(null, pos, SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, 0.4F, 0.6F);
        }
        this.blow(level, pos, facing, starting);
    }

    private void releaseHaze(ServerLevel level, BlockPos pos, Direction facing) {
        boolean stink = CavarynHordeManager.isCavaryn(level);
        double reach = 2.5D + level.getRandom().nextDouble() * 1.5D;
        Vec3 at = Vec3.atBottomCenterOf(pos).add(facing.getStepX() * reach, facing.getStepY() * reach, facing.getStepZ() * reach);
        AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
        cloud.setCustomParticle(stink ? AntarchyObjects.STINKY_GAS.get() : AntarchyObjects.SPIRACLE_FOG.get());
        cloud.setRadius(HAZE_RADIUS);
        cloud.setRadiusOnUse(0.0F);
        cloud.setDuration(HAZE_DURATION);
        cloud.setWaitTime(0);
        cloud.setRadiusPerTick(-HAZE_RADIUS * 0.35F / HAZE_DURATION);
        if (stink) {
            cloud.addEffect(new MobEffectInstance(AntarchyObjects.STINKY_EFFECT.get(), STINKY_TICKS, 0));
        }
        level.addFreshEntity(cloud);
    }

    private void blow(ServerLevel level, BlockPos pos, Direction facing, boolean starting) {
        BlockPos start = pos.relative(facing);
        BlockPos end = pos.relative(facing, REACH);
        AABB area = AABB.encapsulatingFullBlocks(start, end);
        List<Entity> entities = level.getEntities((Entity) null, area, entity -> entity.isAlive() && !entity.isSpectator() && !(entity instanceof Player player && player.getAbilities().flying));
        for (Entity entity : entities) {
            double distance = Math.sqrt(entity.distanceToSqr(Vec3.atCenterOf(pos)));
            double falloff = Math.clamp(1.0D - distance / (REACH + 1.0D), 0.25D, 1.0D);
            Vec3 motion = entity.getDeltaMovement();
            if (facing == Direction.UP) {
                double lift = starting ? LAUNCH * falloff : PUSH * falloff;
                motion = new Vec3(motion.x, Math.max(motion.y, 0.0D) + lift, motion.z);
                if (starting) {
                    motion = new Vec3(motion.x, Math.min(motion.y, LAUNCH), motion.z);
                }
            } else {
                double strength = (starting ? PUSH * 3.0D : PUSH) * falloff;
                motion = motion.add(facing.getStepX() * strength, facing.getStepY() * strength, facing.getStepZ() * strength);
            }
            entity.setDeltaMovement(motion);
            EntityMotionSync.mark(entity);
            entity.resetFallDistance();
        }
        if (starting || level.getGameTime() % 4L == 0L) {
            Vec3 mouth = Vec3.atCenterOf(pos).add(facing.getStepX() * 0.55D, facing.getStepY() * 0.55D, facing.getStepZ() * 0.55D);
            double speed = starting ? 0.45D : 0.3D;
            for (int i = 0; i < (starting ? 10 : 3); i++) {
                level.sendParticles(AntarchyObjects.STINKY_GAS.get(), mouth.x, mouth.y, mouth.z, 0,
                        facing.getStepX() + (level.getRandom().nextDouble() - 0.5D) * 0.3D,
                        facing.getStepY() + (level.getRandom().nextDouble() - 0.5D) * 0.3D,
                        facing.getStepZ() + (level.getRandom().nextDouble() - 0.5D) * 0.3D,
                        speed);
            }
        }
    }
}
