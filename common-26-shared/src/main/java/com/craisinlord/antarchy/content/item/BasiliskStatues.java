package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.StatueBlock;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.craisinlord.antarchy.content.util.BlockSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public final class BasiliskStatues {
    public static final String DEAD_STATUE_KEY = "AntarchyBasiliskStatue";

    private BasiliskStatues() {
    }

    public static void captureOnClient(Mob mob) {
        StatueBoneSync.captureOnClient(mob);
    }

    public static boolean petrifyPrey(ServerLevel level, Mob mob) {
        BlockPos pos = mob.blockPosition();
        if (!level.getBlockState(pos).canBeReplaced()) {
            return false;
        }
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        StatuePose pose = StatuePose.capture(mob);
        int rotation = RotationSegment.convertToSegment(mob.yBodyRot);
        mob.ejectPassengers();
        mob.stopRiding();
        if (mob instanceof InventoryCarrier carrier) {
            for (ItemStack item : carrier.getInventory().removeAllItems()) {
                Containers.dropItemStack(level, mob.getX(), mob.getY() + 0.5D, mob.getZ(), item);
            }
        }
        mob.dropLeash();
        CompoundTag entityData = StatueBlockEntity.captureEntityData(mob);
        crumble(level, mob);
        mob.discard();
        return place(level, pos, rotation, typeId, entityData, pose, null);
    }

    public static void petrifyDead(ServerLevel level, Mob mob, @Nullable Player witness) {
        BlockPos pos = mob.blockPosition();
        if (!level.getBlockState(pos).canBeReplaced()) {
            pos = pos.above();
            if (!level.getBlockState(pos).canBeReplaced()) {
                return;
            }
        }
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        StatuePose pose = StatuePose.capture(mob);
        int rotation = RotationSegment.convertToSegment(mob.yBodyRot);
        CompoundTag entityData = StatueBlockEntity.captureEntityData(mob);
        entityData.putFloat("Health", mob.getMaxHealth());
        entityData.putShort("DeathTime", (short) 0);
        entityData.putShort("HurtTime", (short) 0);
        entityData.remove("ActiveEffects");
        entityData.putBoolean(DEAD_STATUE_KEY, true);
        CompoundTag bones = witness == null ? null : StatueBoneSync.consumePending(witness, mob.getId());
        if (place(level, pos, rotation, typeId, entityData, pose, bones) && bones == null && witness != null) {
            StatueBoneSync.recordStatue(witness, mob.getId(), level, pos);
        }
    }

    public static void crumble(ServerLevel level, Mob mob) {
        double centerY = mob.getY() + mob.getBbHeight() * 0.5D;
        double spread = Math.max(0.25D, mob.getBbWidth() * 0.5D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                mob.getX(), centerY, mob.getZ(), 40, spread, mob.getBbHeight() * 0.4D, spread, 0.1D);
        level.playSound(null, mob.getX(), centerY, mob.getZ(), BlockSounds.vanilla("block.basalt.place"), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    private static boolean place(ServerLevel level, BlockPos pos, int rotation, Identifier typeId, CompoundTag entityData,
                                 StatuePose pose, @Nullable CompoundTag bones) {
        BlockState state = AntarchyObjects.STATUE_BLOCK.get().defaultBlockState()
                .setValue(StatueBlock.ROTATION, rotation)
                .setValue(StatueBlock.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        if (level.setBlock(pos, state, Block.UPDATE_ALL) && level.getBlockEntity(pos) instanceof StatueBlockEntity statue) {
            statue.setStatue(typeId, entityData, pose, bones);
            return true;
        }
        return false;
    }
}
