package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.random.SimpleWeightedRandomList;

public record UltimateTrialSpawnerConfig(
        int spawnRange,
        float totalMobs,
        float simultaneousMobs,
        float totalMobsAddedPerPlayer,
        float simultaneousMobsAddedPerPlayer,
        int ticksBetweenSpawn,
        SimpleWeightedRandomList<UltimateSpawnData> spawnPotentialsDefinition,
        SimpleWeightedRandomList<ResourceLocation> lootTablesToEject,
        ResourceLocation itemsToDropWhenOminous
) {
    public static final ResourceLocation DEFAULT_REWARD = Antarchy.id("spawners/ultimate_dungeon/reward");
    public static final ResourceLocation DEFAULT_ITEMS_TO_DROP_WHEN_OMINOUS = Antarchy.id("spawners/ultimate_dungeon/items_to_drop_when_ominous");
    public static final UltimateTrialSpawnerConfig DEFAULT = new UltimateTrialSpawnerConfig(
            4,
            6.0F,
            2.0F,
            2.0F,
            1.0F,
            40,
            SimpleWeightedRandomList.empty(),
            SimpleWeightedRandomList.<ResourceLocation>builder().add(DEFAULT_REWARD, 1).build(),
            DEFAULT_ITEMS_TO_DROP_WHEN_OMINOUS
    );
    public static final Codec<UltimateTrialSpawnerConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 128).optionalFieldOf("spawn_range", DEFAULT.spawnRange).forGetter(UltimateTrialSpawnerConfig::spawnRange),
            Codec.floatRange(0.0F, Float.MAX_VALUE).optionalFieldOf("total_mobs", DEFAULT.totalMobs).forGetter(UltimateTrialSpawnerConfig::totalMobs),
            Codec.floatRange(0.0F, Float.MAX_VALUE).optionalFieldOf("simultaneous_mobs", DEFAULT.simultaneousMobs).forGetter(UltimateTrialSpawnerConfig::simultaneousMobs),
            Codec.floatRange(0.0F, Float.MAX_VALUE).optionalFieldOf("total_mobs_added_per_player", DEFAULT.totalMobsAddedPerPlayer).forGetter(UltimateTrialSpawnerConfig::totalMobsAddedPerPlayer),
            Codec.floatRange(0.0F, Float.MAX_VALUE).optionalFieldOf("simultaneous_mobs_added_per_player", DEFAULT.simultaneousMobsAddedPerPlayer).forGetter(UltimateTrialSpawnerConfig::simultaneousMobsAddedPerPlayer),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("ticks_between_spawn", DEFAULT.ticksBetweenSpawn).forGetter(UltimateTrialSpawnerConfig::ticksBetweenSpawn),
            UltimateSpawnData.LIST_CODEC.optionalFieldOf("spawn_potentials", SimpleWeightedRandomList.empty()).forGetter(UltimateTrialSpawnerConfig::spawnPotentialsDefinition),
            SimpleWeightedRandomList.wrappedCodecAllowingEmpty(ResourceLocation.CODEC).optionalFieldOf("loot_tables_to_eject", DEFAULT.lootTablesToEject).forGetter(UltimateTrialSpawnerConfig::lootTablesToEject),
            ResourceLocation.CODEC.optionalFieldOf("items_to_drop_when_ominous", DEFAULT.itemsToDropWhenOminous).forGetter(UltimateTrialSpawnerConfig::itemsToDropWhenOminous)
    ).apply(instance, UltimateTrialSpawnerConfig::new));

    public int calculateTargetTotalMobs(int additionalPlayers) {
        return (int) Math.floor(this.totalMobs + this.totalMobsAddedPerPlayer * additionalPlayers);
    }

    public int calculateTargetSimultaneousMobs(int additionalPlayers) {
        return (int) Math.floor(this.simultaneousMobs + this.simultaneousMobsAddedPerPlayer * additionalPlayers);
    }

    public long ticksBetweenItemSpawners() {
        return 160L;
    }
}
