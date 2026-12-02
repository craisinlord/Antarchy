package com.craisinlord.antarchy.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mixin(TrialSpawnerData.class)
public abstract class TrialSpawnerWaveMixin {
    @Unique
    private static final String WAVE_KEY = "AntarchyWave";

    @Shadow
    @Final
    protected Set<UUID> detectedPlayers;
    @Shadow
    protected int totalMobsSpawned;
    @Shadow
    protected Optional<SpawnData> nextSpawnData;

    @ModifyReturnValue(method = "getOrCreateNextSpawnData", require = 0, at = @At("RETURN"))
    private SpawnData antarchy$pickFromWave(SpawnData original, TrialSpawner spawner, RandomSource random) {
        TrialSpawnerConfig config = spawner.getConfig();
        SimpleWeightedRandomList<SpawnData> potentials = config.spawnPotentialsDefinition();
        int waves = 0;
        for (WeightedEntry.Wrapper<SpawnData> entry : potentials.unwrap()) {
            waves = Math.max(waves, entry.data().entityToSpawn().getInt(WAVE_KEY));
        }
        if (waves <= 0) {
            return original;
        }
        int total = Math.max(1, config.calculateTargetTotalMobs(this.detectedPlayers.size()));
        int wave = Math.min(waves, 1 + this.totalMobsSpawned * waves / total);
        if (original != null && original.entityToSpawn().getInt(WAVE_KEY) == wave) {
            return original;
        }
        SimpleWeightedRandomList.Builder<SpawnData> builder = SimpleWeightedRandomList.builder();
        for (WeightedEntry.Wrapper<SpawnData> entry : potentials.unwrap()) {
            if (entry.data().entityToSpawn().getInt(WAVE_KEY) == wave) {
                builder.add(entry.data(), entry.getWeight().asInt());
            }
        }
        Optional<SpawnData> picked = builder.build().getRandomValue(random);
        if (picked.isEmpty()) {
            return original;
        }
        this.nextSpawnData = picked;
        return picked.get();
    }
}
