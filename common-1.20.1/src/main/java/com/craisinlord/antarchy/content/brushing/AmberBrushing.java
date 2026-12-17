package com.craisinlord.antarchy.content.brushing;

import com.craisinlord.antarchy.compat.entity.EntityReach;
import com.craisinlord.antarchy.content.block.CrystallizedAmberBlock;
import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AmberBrushing {
    private AmberBrushing() {
    }

    public static boolean handle(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration, int period, int cooldown) {
        if (remainingUseDuration < 0 || !(entity instanceof Player player)) {
            return false;
        }
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, target -> !target.isSpectator() && target.isPickable(), EntityReach.blockInteractionRange(player));
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CrystallizedAmberBlock)) {
            return false;
        }
        int used = stack.getUseDuration() - remainingUseDuration + 1;
        if (used % period != period / 2) {
            return true;
        }
        if (level.isClientSide) {
            Vec3 at = blockHit.getLocation();
            BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, state);
            for (int i = 0; i < 6; i++) {
                level.addParticle(particle, at.x, at.y, at.z,
                        (level.random.nextDouble() - 0.5D) * 0.2D, level.random.nextDouble() * 0.1D, (level.random.nextDouble() - 0.5D) * 0.2D);
            }
        }
        level.playSound(player, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CrystallizedAmberBlockEntity amber) {
            if (amber.brush(level.getGameTime(), player, blockHit.getDirection(), cooldown) && stack.isDamageableItem()) {
                EquipmentSlot slot = stack.equals(player.getItemBySlot(EquipmentSlot.OFFHAND)) ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
                stack.hurtAndBreak(1, entity, broken -> broken.broadcastBreakEvent(slot));
            }
        }
        return true;
    }
}
