package com.craisinlord.antarchy.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mixin(TrialSpawnerStateData.class)
public abstract class TrialSpawnerWaveMixin {
    @Unique
    private static final String WAVE_KEY = "AntarchyWave";

    @Shadow
    @Final
    Set<UUID> detectedPlayers;
    @Shadow
    int totalMobsSpawned;
    @Shadow
    Optional<SpawnData> nextSpawnData;

    @ModifyReturnValue(method = "getOrCreateNextSpawnData", require = 0, at = @At("RETURN"))
    private SpawnData antarchy$pickFromWave(SpawnData original, TrialSpawner spawner, RandomSource random) {
        TrialSpawnerConfig config = spawner.activeConfig();
        WeightedList<SpawnData> potentials = config.spawnPotentialsDefinition();
        int waves = 0;
        for (Weighted<SpawnData> entry : potentials.unwrap()) {
            waves = Math.max(waves, entry.value().entityToSpawn().getIntOr(WAVE_KEY, 0));
        }
        if (waves <= 0) {
            return original;
        }
        int total = Math.max(1, config.calculateTargetTotalMobs(this.detectedPlayers.size()));
        int wave = Math.min(waves, 1 + this.totalMobsSpawned * waves / total);
        if (original != null && original.entityToSpawn().getIntOr(WAVE_KEY, 0) == wave) {
            return original;
        }
        WeightedList.Builder<SpawnData> builder = WeightedList.builder();
        for (Weighted<SpawnData> entry : potentials.unwrap()) {
            if (entry.value().entityToSpawn().getIntOr(WAVE_KEY, 0) == wave) {
                builder.add(entry.value(), entry.weight());
            }
        }
        Optional<SpawnData> picked = builder.build().getRandom(random);
        if (picked.isEmpty()) {
            return original;
        }
        this.nextSpawnData = picked;
        return picked.get();
    }
}
