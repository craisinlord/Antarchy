package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.brushing.AmberBrushing;
import com.craisinlord.antarchy.mixins.BrushableBlockEntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class UltimateBrushItem extends BrushItem {
    private static final int PERIOD = 5;

    public UltimateBrushItem(Properties properties) {
        super(properties);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (AmberBrushing.handle(level, entity, stack, remainingUseDuration, PERIOD, PERIOD)) {
            return;
        }
        if (remainingUseDuration < 0 || !(entity instanceof Player player)) {
            entity.releaseUsingItem();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, target -> !target.isSpectator() && target.isPickable(), player.blockInteractionRange());
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            entity.releaseUsingItem();
            return;
        }
        int used = this.getUseDuration(stack, entity) - remainingUseDuration + 1;
        if (used % PERIOD != PERIOD / 2) {
            return;
        }
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (level.isClientSide() && state.shouldSpawnTerrainParticles() && state.getRenderShape() != RenderShape.INVISIBLE) {
            Vec3 at = blockHit.getLocation();
            BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, state);
            for (int i = 0; i < 6; i++) {
                level.addParticle(particle, at.x, at.y, at.z,
                        (level.getRandom().nextDouble() - 0.5D) * 0.3D, 0.0D, (level.getRandom().nextDouble() - 0.5D) * 0.3D);
            }
        }
        SoundEvent sound = state.getBlock() instanceof BrushableBlock brushable ? brushable.getBrushSound() : SoundEvents.BRUSH_GENERIC;
        level.playSound(player, pos, sound, SoundSource.BLOCKS);
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) {
            ((BrushableBlockEntityAccessor) brushable).antarchy$setCoolDownEndsAtTick(0L);
            brushable.brush(level.getGameTime(), serverLevel, player, blockHit.getDirection(), stack);
        }
    }
}
