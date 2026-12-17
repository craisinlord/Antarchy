package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.BossEffects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AlphaEffects {
    private static final Vec3 BLADE_STANDING = new Vec3(1.5D, 5.0D, 3.1D);
    private static final Vec3 BLADE_FLYING = new Vec3(2.2D, 2.0D, 3.9D);
    private static final double HEARTS_HEIGHT = 10.0D;
    private static final double CHEW_HEIGHT = 9.0D;

    private final AlphaMantisEntity boss;

    AlphaEffects(AlphaMantisEntity boss) {
        this.boss = boss;
    }

    void boom(Vec3 at, double size) {
        this.boom(at, size, MantisSounds.LAND.get());
    }

    void boom(Vec3 at, double size, SoundEvent sound) {
        this.emit(this.ground(at), at.add(0.0D, 0.3D, 0.0D), (int) (24 + size * 26), size * 0.5D, 0.25D, 0.12D + size * 0.05D);
        BossVfx.play(this.boss, BossVfx.GROUND_IMPACT, at, (float) Mth.clamp(size * 0.2D, 0.35D, 0.7D));
        this.boss.soundAt(at, sound, 1.0F + (float) size, 1.2F - (float) size * 0.07F);
        this.boss.soundAt(at, this.boss.level().getBlockState(under(at)).getSoundType().getBreakSound(), 1.0F, 0.6F);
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

    void glint() {
        Vec3 blade = this.boss.motion().aloft() ? BLADE_FLYING : BLADE_STANDING;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = AlphaFight.off(this.boss.position(), this.boss.facingAngle(), blade.z, side * blade.x).add(0.0D, blade.y, 0.0D);
            this.emit(ParticleTypes.ELECTRIC_SPARK, at, 4, 0.22D, 0.32D, 0.02D);
        }
    }

    void poof(Entity prey) {
        this.emit(ParticleTypes.POOF, middle(prey), 14, 0.8D, 0.5D, 0.03D);
    }

    void hearts() {
        this.emit(ParticleTypes.HEART, this.boss.position().add(0.0D, HEARTS_HEIGHT, 0.0D), 7, 1.0D, 0.6D, 0.0D);
    }

    void chew(Entity prey) {
        this.emit(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SPIDER_EYE)), middle(prey), 5, 0.2D, 0.15D, 0.06D);
        this.boss.soundAt(this.boss.position().add(0.0D, CHEW_HEIGHT, 0.0D), MantisSounds.CRUNCH.get(), 1.8F, 0.95F + this.boss.getRandom().nextFloat() * 0.1F);
    }

    private static Vec3 middle(Entity prey) {
        return prey.position().add(0.0D, prey.getBbHeight() * 0.5D, 0.0D);
    }

    private ParticleOptions ground(Vec3 at) {
        BlockState state = this.boss.level().getBlockState(under(at));
        return new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.COARSE_DIRT.defaultBlockState() : state);
    }

    private static BlockPos under(Vec3 at) {
        return BlockPos.containing(at.x, at.y - 0.4D, at.z);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        BossEffects.emit(this.boss, particle, true, at, count, spread, height, speed);
    }
}
