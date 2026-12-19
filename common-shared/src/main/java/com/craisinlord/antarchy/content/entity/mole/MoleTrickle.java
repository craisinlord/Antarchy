package com.craisinlord.antarchy.content.entity.mole;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class MoleTrickle {
    public static final int TICKS = 21;
    private static final int CRACK_STAGES = 10;
    private static final int PUFFS_PER_TICK = 3;
    private static final double PUFF_SPEED = 0.12D;
    private static final double SPILL_SPEED = 0.3D;

    private final List<BlockPos> blocks;
    private final Vec3 face;
    private final Vec3 out;
    private final Vec3 foot;
    private final int rain;
    private final int crackId;

    public MoleTrickle(MoleLane lane, int entityId) {
        this.blocks = lane.blocks(lane.face() - 1.0D, lane.face() + 0.45D);
        this.face = lane.at(lane.face() + 0.1D).add(lane.up().scale(1.5D));
        this.out = lane.forward();
        this.foot = this.face.add(this.out.scale(0.4D)).subtract(lane.up().scale(1.3D));
        this.rain = 0;
        this.crackId = -(entityId * 32 + 1);
    }

    public MoleTrickle(MoleDrop drop, int entityId) {
        this.blocks = drop.layer(drop.ceiling());
        this.face = drop.floor().add(drop.up().scale(drop.ceiling()));
        this.out = drop.up().scale(-1.0D);
        this.foot = drop.floor().add(drop.up().scale(0.1D));
        this.rain = drop.ceiling();
        this.crackId = -(entityId * 32 + 1);
    }

    public void tick(ServerLevel level, int elapsed) {
        int stage = Math.min(CRACK_STAGES - 1, elapsed * CRACK_STAGES / TICKS);
        for (int i = 0; i < this.blocks.size(); i++) {
            BlockPos pos = this.blocks.get(i);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            level.destroyBlockProgress(this.crackId - i, pos, stage);
            Vec3 at = Vec3.atCenterOf(pos).add(this.out.scale(0.6D));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 3, 0.25D, 0.25D, 0.25D, 0.05D);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 0, this.out.x, this.out.y, this.out.z, SPILL_SPEED);
            if (this.rain > 0) {
                Vec3 falling = at.add(this.out.scale(level.getRandom().nextDouble() * (this.rain - 0.6D)));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), falling.x, falling.y, falling.z, 1, 0.35D, 0.2D, 0.35D, 0.02D);
            }
            if (level.getRandom().nextInt(this.blocks.size()) < PUFFS_PER_TICK) {
                level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 0, this.out.x, this.out.y, this.out.z, PUFF_SPEED);
            }
        }
        if (elapsed % 3 == 0) {
            level.sendParticles(ParticleTypes.POOF, this.foot.x, this.foot.y, this.foot.z, 3, 0.6D, 0.1D, 0.6D, 0.01D);
        }
        if (elapsed % 7 == 0) {
            level.playSound(null, this.face.x, this.face.y, this.face.z, AntarchySoundEvents.MOLEVORE_DIG.get(), SoundSource.HOSTILE, 0.8F + elapsed * 0.03F, 1.1F);
        }
    }

    public void clear(ServerLevel level) {
        for (int i = 0; i < this.blocks.size(); i++) {
            level.destroyBlockProgress(this.crackId - i, this.blocks.get(i), -1);
        }
    }
}
