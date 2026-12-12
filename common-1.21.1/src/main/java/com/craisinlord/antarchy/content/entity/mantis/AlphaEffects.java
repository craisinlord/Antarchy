package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AlphaEffects {
    private static final double VIEW_DISTANCE_SQR = 96.0D * 96.0D;

    private final AlphaMantisEntity boss;

    AlphaEffects(AlphaMantisEntity boss) {
        this.boss = boss;
    }

    void lock(Vec3 at) {
        this.boss.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.6F, 1.1F);
        this.boss.soundAt(at, SoundEvents.TRIPWIRE_CLICK_ON, 1.0F, 1.1F);
    }

    void sweep(Vec3 at, double angle, double ahead, int count) {
        for (int i = 0; i < count; i++) {
            Vec3 there = AlphaFight.off(at, angle, ahead, (i - (count - 1) * 0.5D) * 1.9D);
            this.emit(ParticleTypes.SWEEP_ATTACK, there.add(0.0D, 1.1D, 0.0D), 1, 0.0D, 0.0D, 0.0D);
        }
    }

    void boom(Vec3 at, double size) {
        this.emit(this.ground(at), at.add(0.0D, 0.3D, 0.0D), (int) (24 + size * 26), size * 0.5D, 0.25D, 0.12D + size * 0.05D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.25D, 0.0D), (int) (3 + size * 3), size * 0.45D, 0.1D, 0.05D);
        this.boss.soundAt(at, SoundEvents.GENERIC_EXPLODE.value(), 0.45F + (float) size * 0.1F, 1.35F - (float) size * 0.08F);
        this.boss.soundAt(at, this.boss.level().getBlockState(under(at)).getSoundType().getBreakSound(), 2.0F, 0.6F);
    }

    void dust(Vec3 at, double size) {
        this.emit(this.ground(at), at.add(0.0D, 0.2D, 0.0D), (int) (8 + size * 12), size * 0.5D, 0.12D, 0.12D);
    }

    void plough(Vec3 at) {
        this.emit(this.ground(at), at.add(0.0D, 0.2D, 0.0D), 12, 0.35D, 0.15D, 0.14D);
    }

    void wash(Vec3 at) {
        this.emit(this.ground(at), at.add(0.0D, 0.1D, 0.0D), 7, 2.2D, 0.05D, 0.2D);
    }

    void ring(Vec3 at, double radius) {
        for (int i = 0; i < 18; i++) {
            double angle = i * Math.PI / 9.0D;
            Vec3 there = at.add(Math.sin(angle) * radius, 0.25D, Math.cos(angle) * radius);
            this.emit(ParticleTypes.POOF, there, 1, 0.15D, 0.05D, 0.01D);
        }
    }

    void crit(Vec3 at) {
        this.emit(ParticleTypes.CRIT, at, 14, 0.4D, 0.4D, 0.25D);
    }

    void poof(Vec3 at) {
        this.emit(ParticleTypes.POOF, at, 14, 0.8D, 0.5D, 0.03D);
    }

    void hearts(Vec3 at) {
        this.emit(ParticleTypes.HEART, at, 7, 1.0D, 0.6D, 0.0D);
    }

    void crumbs(Vec3 at) {
        this.emit(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SPIDER_EYE)), at, 5, 0.2D, 0.15D, 0.06D);
    }

    private ParticleOptions ground(Vec3 at) {
        BlockState state = this.boss.level().getBlockState(under(at));
        return new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.COARSE_DIRT.defaultBlockState() : state);
    }

    private static BlockPos under(Vec3 at) {
        return BlockPos.containing(at.x, at.y - 0.4D, at.z);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        ParticleOptions shown = GlimmerEchoes.particle(this.boss, particle);
        int amount = shown == particle ? count : Mth.ceil(count * 0.3D);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < VIEW_DISTANCE_SQR) {
                level.sendParticles(player, shown, true, at.x, at.y, at.z, amount, spread, height, spread, speed);
            }
        }
    }
}
