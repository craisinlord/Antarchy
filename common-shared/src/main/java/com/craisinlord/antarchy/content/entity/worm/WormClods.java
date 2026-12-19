package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.util.WormTow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class WormClods {
    private static final int MOST = 160;

    private final WormEntity worm;
    private final List<Clod> clods = new ArrayList<>();
    @Nullable
    private Vec3 last;

    public WormClods(WormEntity worm) {
        this.worm = worm;
    }

    public List<Clod> all() {
        return this.clods;
    }

    public void tick() {
        this.clods.removeIf(clod -> ++clod.age >= clod.life);
        Vec3 here = this.worm.position();
        Vec3 before = this.last == null ? here : this.last;
        this.last = here;
        int clock = this.worm.actTicks();
        switch (this.worm.act()) {
            case BURIED -> {
                double moved = Math.hypot(here.x - before.x, here.z - before.z);
                if (moved > 0.02D && moved < 2.0D) {
                    this.churn(here, moved > 0.2D ? 3 : this.worm.tickCount % 3 == 0 ? 1 : 0);
                }
            }
            case GAPE -> {
                if (clock % 3 == 0) {
                    this.spray(here, 2, 0.7D, 0.06D);
                }
            }
            case BURST -> {
                if (clock == 1) {
                    this.ring(here, 12, 1.25D);
                    this.spray(here, 60, 1.0D, 0.35D);
                }
            }
            case TOPPLE -> {
                if (clock == 17) {
                    this.land(here, 3.4D);
                }
            }
            case DIVE -> {
                if (clock == 9) {
                    this.land(here, 3.0D);
                }
            }
            case BREACH -> {
                if (clock == 2) {
                    this.ring(here, 10, 1.15D);
                    this.spray(here, 50, 1.0D, 0.3D);
                }
                if (clock == 20) {
                    this.land(here, 8.0D);
                }
            }
            case CLIMB -> {
                if (clock == 5) {
                    this.ring(here, 10, 1.1D);
                    this.spray(here, 30, 1.0D, 0.2D);
                }
            }
            case POP -> {
                if (clock == 2) {
                    this.ring(here, 7, 0.65D);
                    this.spray(here, 24, 0.5D, 0.2D);
                }
            }
            case DUCK -> {
                if (clock == 8) {
                    this.ring(here.add(this.worm.forwardFlat().scale(1.2D)), 6, 0.6D);
                    this.spray(here.add(this.worm.forwardFlat().scale(1.2D)), 20, 0.5D, 0.2D);
                }
            }
            case SINK, RISE -> {
                if (clock == 3) {
                    this.ring(here, 5, this.size() * 0.9D);
                }
                if (clock % 2 == 0) {
                    this.spray(here, 4, this.size() * 0.7D, 0.15D);
                }
            }
            case SLAM -> {
                if (clock == 23) {
                    this.land(here, 2.0D);
                }
            }
            default -> {
            }
        }
    }

    private float size() {
        return switch (this.worm.getGrowthStage()) {
            case SMALL -> 0.4F;
            case MEDIUM -> 0.65F;
            case LARGE -> 1.0F;
        };
    }

    private void land(Vec3 from, double far) {
        Vec3 head = from.add(this.worm.forwardFlat().scale(far));
        this.ring(head, 8, 1.1D);
        this.spray(head, 45, 1.2D, 0.25D);
    }

    private void churn(Vec3 at, int count) {
        RandomSource random = this.worm.getRandom();
        for (int i = 0; i < count; i++) {
            this.add(at.add((random.nextDouble() - 0.5D) * 1.6D * this.size(), 0.0D, (random.nextDouble() - 0.5D) * 1.6D * this.size()), 0.45F + random.nextFloat() * 0.3F, 24);
        }
        this.spray(at, count, 0.8D, 0.1D);
    }

    private void ring(Vec3 at, int count, double radius) {
        RandomSource random = this.worm.getRandom();
        for (int i = 0; i < count; i++) {
            double turn = (i + random.nextDouble()) / count * Mth.TWO_PI;
            double far = radius * (0.85D + random.nextDouble() * 0.35D);
            this.add(at.add(Math.cos(turn) * far, 0.0D, Math.sin(turn) * far), 0.45F + random.nextFloat() * 0.35F, 46);
        }
    }

    private void add(Vec3 at, float size, int life) {
        Vec3 floor = WormLoam.surface(this.worm.level(), at.x, at.y, at.z);
        if (floor != null && this.clods.size() < MOST) {
            RandomSource random = this.worm.getRandom();
            this.clods.add(new Clod(floor, WormLoam.floorState(this.worm.level(), floor), size * this.size(), life,
                    random.nextFloat() * 360.0F, random.nextFloat() * 50.0F - 25.0F));
        }
    }

    private void spray(Vec3 at, int count, double spread, double speed) {
        BlockState state = WormLoam.floorState(this.worm.level(), at);
        if (state.isAir()) {
            return;
        }
        RandomSource random = this.worm.getRandom();
        BlockParticleOption option = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < count; i++) {
            double x = (random.nextDouble() - 0.5D) * 2.0D * spread;
            double z = (random.nextDouble() - 0.5D) * 2.0D * spread;
            this.worm.level().addParticle(option, at.x + x, at.y + 0.1D, at.z + z, x * speed, speed * (1.0D + random.nextDouble()), z * speed);
        }
    }

    public static final class Clod {
        public final Vec3 at;
        public final BlockState state;
        public final float size;
        public final float yaw;
        public final float tilt;
        private final int life;
        private int age;

        private Clod(Vec3 at, BlockState state, float size, int life, float yaw, float tilt) {
            this.at = at;
            this.state = state;
            this.size = size;
            this.life = life;
            this.yaw = yaw;
            this.tilt = tilt;
        }

        public float lift(float partialTick) {
            float time = (this.age + partialTick) / this.life;
            float up = Mth.sin(Math.min(1.0F, time * 5.0F) * Mth.HALF_PI);
            float down = WormTow.clamp((time - 0.45F) / 0.55F, 0.0F, 1.0F);
            return (up * (1.0F - down * down * (3.0F - 2.0F * down)) * 0.95F - 1.1F) * this.size;
        }
    }
}
