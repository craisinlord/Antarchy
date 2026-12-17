package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.BiomeRegistrationLookup;
import java.util.function.Predicate;
import net.minecraft.core.registries.ConcurrentHolderGetter;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ConcurrentHolderGetter.class)
public abstract class ConcurrentBiomeRegistrationMixin implements BiomeRegistrationLookup {
    @Unique
    private Predicate<Identifier> antarchy$availableBiomes = id -> true;

    @Override
    public void antarchy$setBiomeAvailability(Predicate<Identifier> available) {
        this.antarchy$availableBiomes = available;
    }

    @Override
    public boolean antarchy$isBiomeAvailable(Identifier id) {
        return this.antarchy$availableBiomes.test(id);
    }
}
