package com.craisinlord.antarchy.content.entity.mole;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.AntDimensionPortalBlock;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class MoleDirt {
    private static final TagKey<Block> DIGGABLE = TagKey.create(Registries.BLOCK, Antarchy.id("mole_diggable"));
    private static final ResourceKey<Block> TRUFFLED = ResourceKey.create(Registries.BLOCK, Antarchy.id("truffled_loam"));
    private static final TagKey<Structure> BROOD_STRUCTURES = TagKey.create(Registries.STRUCTURE, Antarchy.id("brood_structures"));

    private MoleDirt() {
    }

    public static boolean isOpen(Level level, BlockPos pos, BlockState state) {
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean isDiggable(Level level, BlockPos pos, BlockState state) {
        return state.is(DIGGABLE) && !(state.is(AntarchyTags.Blocks.CAVARYN_PORTAL_FRAMES) && framesPortal(level, pos));
    }

    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, BROOD_STRUCTURES);
        return start != null && !start.getPieces().isEmpty();
    }

    static boolean nearProtected(ServerLevel level, BlockPos pos) {
        Map<Structure, LongSet> here = level.structureManager().getAllStructuresAt(pos);
        if (here.isEmpty()) {
            return false;
        }
        Optional<HolderSet.Named<Structure>> kept = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(BROOD_STRUCTURES);
        return kept.isPresent() && kept.get().stream().anyMatch(kind -> here.containsKey(kind.value()));
    }

    public static boolean dig(ServerLevel level, BlockPos pos, Entity digger) {
        BlockState state = level.getBlockState(pos);
        return isDiggable(level, pos, state)
                && !isProtected(level, pos)
                && level.destroyBlock(pos, BuiltInRegistries.BLOCK.getResourceKey(state.getBlock()).filter(TRUFFLED::equals).isPresent(), digger);
    }

    private static boolean framesPortal(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).getBlock() instanceof AntDimensionPortalBlock) {
                return true;
            }
        }
        return false;
    }
}
