package com.craisinlord.antarchy.content.worldgen;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public interface BiomeRegistrationLookup {
    void antarchy$setBiomeAvailability(Predicate<Identifier> available);

    boolean antarchy$isBiomeAvailable(Identifier id);

    static Optional<Holder.Reference<Biome>> find(HolderGetter<Biome> biomes, ResourceKey<Biome> biome) {
        if (biomes instanceof BiomeRegistrationLookup registration && !registration.antarchy$isBiomeAvailable(biome.identifier())) {
            return Optional.empty();
        }
        return biomes.get(biome);
    }
}
