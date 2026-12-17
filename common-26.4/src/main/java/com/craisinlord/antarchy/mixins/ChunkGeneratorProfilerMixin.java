package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaGenProfiler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.HolderGetter;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorProfilerMixin {
    @WrapMethod(method = "applyBiomeDecoration")
    private void antarchy$profileFeatures(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager, Operation<Void> original) {
        long start = ElythiaGenProfiler.begin();
        original.call(level, chunk, structureManager);
        ElythiaGenProfiler.end(start, (ChunkGenerator) (Object) this, ElythiaGenProfiler.Stage.FEATURES, chunk);
    }

    @WrapMethod(method = "doCreateNoiseBiomes")
    private void antarchy$profileBiomes(Blender blender, RandomState randomState, ProtoChunk chunk,
                                       PalettedContainerFactory factory, Operation<Void> original) {
        long start = ElythiaGenProfiler.begin();
        try {
            original.call(blender, randomState, chunk, factory);
        } finally {
            ElythiaGenProfiler.end(start, (ChunkGenerator) (Object) this, ElythiaGenProfiler.Stage.BIOMES, chunk);
        }
    }

    @WrapMethod(method = "createStructures")
    private CompletableFuture<ChunkAccess> antarchy$profileStructures(HolderGetter.Provider registries,
            ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk,
            StructureTemplateManager templateManager, ResourceKey<Level> level,
            Operation<CompletableFuture<ChunkAccess>> original) {
        long start = ElythiaGenProfiler.begin();
        CompletableFuture<ChunkAccess> result = original.call(registries, structureState, structureManager, chunk, templateManager, level);
        if (start != 0L) {
            result.whenComplete((generated, failure) ->
                    ElythiaGenProfiler.end(start, (ChunkGenerator) (Object) this, ElythiaGenProfiler.Stage.STRUCTURES, chunk));
        }
        return result;
    }
}
