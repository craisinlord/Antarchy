package com.craisinlord.antarchy.content.entity.cavaryn;

import com.craisinlord.antarchy.content.block.CrawlingBlightEggBlock;
import com.craisinlord.antarchy.content.block.SkulkingFrightEggBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

final class CavarynEggs {
    private static final int SMELLS_FROM = 16;
    private static final int SMELLS_UP = 5;
    private static final int CLUTCH = 5;
    private static final int MOST_HATCHED = 8;

    private CavarynEggs() {
    }

    static boolean isEgg(Level level, BlockPos pos) {
        return isEgg(level.getBlockState(pos));
    }

    private static boolean isEgg(BlockState state) {
        return state.getBlock() instanceof CrawlingBlightEggBlock || state.getBlock() instanceof SkulkingFrightEggBlock;
    }

    private static boolean mayHaveEggs(Level level, BlockPos from) {
        for (int x = (from.getX() - SMELLS_FROM) >> 4; x <= (from.getX() + SMELLS_FROM) >> 4; x++) {
            for (int z = (from.getZ() - SMELLS_FROM) >> 4; z <= (from.getZ() + SMELLS_FROM) >> 4; z++) {
                LevelChunk chunk = level.getChunk(x, z);
                for (int section = (from.getY() - SMELLS_UP) >> 4; section <= (from.getY() + SMELLS_UP) >> 4; section++) {
                    int y = section << 4;
                    if (!level.isOutsideBuildHeight(y) && chunk.getSection(level.getSectionIndex(y)).maybeHas(state -> isEgg(state))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static BlockPos nearest(Level level, BlockPos from) {
        if (!mayHaveEggs(level, from)) {
            return null;
        }
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-SMELLS_FROM, -SMELLS_UP, -SMELLS_FROM), from.offset(SMELLS_FROM, SMELLS_UP, SMELLS_FROM))) {
            if (isEgg(level, pos) && (best == null || pos.distSqr(from) < best.distSqr(from))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    static void crack(Level level, BlockPos center, int stage) {
        for (BlockPos pos : clutch(level, center)) {
            BlockState state = level.getBlockState(pos);
            if (state.getValue(BlockStateProperties.HATCH) < stage) {
                level.setBlock(pos, state.setValue(BlockStateProperties.HATCH, stage), 2);
            }
        }
        level.playSound(null, center, SoundEvents.TURTLE_EGG_CRACK, SoundSource.HOSTILE, 1.4F, 0.7F + stage * 0.15F);
    }

    static void wake(Level level, BlockPos center, LivingEntity target) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        int hatched = 0;
        for (BlockPos pos : clutch(level, center)) {
            BlockState state = level.getBlockState(pos);
            int eggs = state.getValue(BlockStateProperties.EGGS);
            if (hatched > 0 && hatched + eggs > MOST_HATCHED) {
                continue;
            }
            hatched += eggs;
            if (state.getBlock() instanceof CrawlingBlightEggBlock egg) {
                egg.hatchWithNucleus(server, pos, state);
            } else if (state.getBlock() instanceof SkulkingFrightEggBlock egg) {
                egg.hatchWithNucleus(server, pos, state);
            }
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(center).inflate(CLUTCH + 2.0D),
                mob -> mob instanceof PackBug bug && !bug.servesPlayer() && mob.getTarget() == null)) {
            if (mob.canAttack(target)) {
                mob.setTarget(target);
            }
        }
    }

    private static List<BlockPos> clutch(Level level, BlockPos center) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-CLUTCH, -2, -CLUTCH), center.offset(CLUTCH, 2, CLUTCH))) {
            if (isEgg(level, pos)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        return found;
    }
}
