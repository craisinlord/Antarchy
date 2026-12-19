package com.craisinlord.antarchy.content.entity.mole;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class MoleClods {
    private static final int HILL_CLODS = 12;
    private static final int HILL_LIFE = 92;
    private static final int CHURN_LIFE = 24;

    private final Entity mole;
    private final List<Clod> clods = new ArrayList<>();

    public MoleClods(Entity mole) {
        this.mole = mole;
    }

    public List<Clod> all() {
        return this.clods;
    }

    public void tick(PupAct act, int age) {
        this.clods.removeIf(clod -> ++clod.age >= clod.life);
        Vec3 here = this.mole.position();
        switch (act) {
            case HILL -> {
                if (age == 3) {
                    this.hill(here);
                }
                if (age > 2 && age % 2 == 0) {
                    this.spray(here, 3, 0.35D, 0.12D);
                }
            }
            case NIP -> {
                if (age == 1) {
                    this.spray(here, 12, 0.3D, 0.25D);
                }
            }
            case DIG_IN -> {
                if (age % 2 == 0) {
                    this.spray(here, 3, 0.25D, 0.15D);
                }
            }
            case CHURN -> {
                if (age > 3) {
                    this.churn(here);
                }
            }
            default -> {
            }
        }
    }

    private void hill(Vec3 at) {
        RandomSource random = this.mole.level().getRandom();
        for (int i = 0; i <= HILL_CLODS; i++) {
            boolean middle = i == HILL_CLODS;
            double turn = (double) i / HILL_CLODS * Mth.TWO_PI;
            double far = middle ? 0.0D : 0.34D + random.nextDouble() * 0.18D;
            this.add(at.add(Math.cos(turn) * far, 0.0D, Math.sin(turn) * far), 0.32F + random.nextFloat() * 0.14F, middle ? 0.16F : 0.24F, HILL_LIFE, 0.16F, 0.7F);
        }
    }

    private void churn(Vec3 at) {
        RandomSource random = this.mole.level().getRandom();
        for (int i = 0; i < 2; i++) {
            Vec3 spot = at.add((random.nextDouble() - 0.5D) * 0.85D, 0.0D, (random.nextDouble() - 0.5D) * 0.85D);
            this.add(spot, 0.3F + random.nextFloat() * 0.2F, 0.22F + random.nextFloat() * 0.16F, CHURN_LIFE, 0.25F, 0.3F);
        }
        this.spray(at, 4, 0.5D, 0.16D);
    }

    private void add(Vec3 at, float size, float peak, int life, float rise, float hold) {
        Level level = this.mole.level();
        for (double up = 1.5D; up > -1.6D; up--) {
            BlockPos pos = BlockPos.containing(at.x, at.y + up, at.z);
            BlockState state = level.getBlockState(pos);
            if (!MoleDirt.isOpen(level, pos, state)) {
                if (up < 1.0D) {
                    RandomSource random = level.getRandom();
                    this.clods.add(new Clod(new Vec3(at.x, pos.getY() + 1.0D, at.z), state, size, peak, life, rise, hold,
                            random.nextFloat() * 360.0F, random.nextFloat() * 50.0F - 25.0F));
                }
                return;
            }
        }
    }

    private void spray(Vec3 at, int count, double spread, double speed) {
        Level level = this.mole.level();
        BlockState state = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        if (state.isAir()) {
            return;
        }
        RandomSource random = level.getRandom();
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < count; i++) {
            double x = (random.nextDouble() - 0.5D) * 2.0D * spread;
            double z = (random.nextDouble() - 0.5D) * 2.0D * spread;
            level.addParticle(dirt, at.x + x, at.y + 0.1D, at.z + z, x * speed, speed * (1.0D + random.nextDouble()), z * speed);
        }
    }

    public static final class Clod {
        public final Vec3 at;
        public final BlockState state;
        public final float size;
        public final float yaw;
        public final float tilt;
        private final float peak;
        private final int life;
        private final float rise;
        private final float hold;
        private int age;

        private Clod(Vec3 at, BlockState state, float size, float peak, int life, float rise, float hold, float yaw, float tilt) {
            this.at = at;
            this.state = state;
            this.size = size;
            this.peak = peak;
            this.life = life;
            this.rise = rise;
            this.hold = hold;
            this.yaw = yaw;
            this.tilt = tilt;
        }

        public float lift(float partialTick) {
            float time = (this.age + partialTick) / this.life;
            float up = Mth.sin(Math.min(1.0F, time / this.rise) * Mth.HALF_PI);
            float down = Math.max(0.0F, Math.min(1.0F, (time - this.hold) / (1.0F - this.hold)));
            float shown = up * (1.0F - down * down * (3.0F - 2.0F * down));
            float buried = this.size * 1.2F;
            return -buried + shown * (this.peak + buried - this.size);
        }
    }
}
