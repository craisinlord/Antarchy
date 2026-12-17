package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.BiomeRegistrationLookup;
import com.mojang.serialization.Lifecycle;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.NetworkRegistryLoadTask;

@Mixin(NetworkRegistryLoadTask.class)
public abstract class NetworkBiomeRegistrationMixin<T> extends RegistryLoadTask<T> {
    @Shadow
    @Final
    private Map<ResourceKey<? extends Registry<?>>, RegistryDataLoader.NetworkedRegistryData> entries;

    protected NetworkBiomeRegistrationMixin(RegistryDataLoader.RegistryData<T> data, Lifecycle lifecycle, Map<ResourceKey<?>, Exception> errors) {
        super(data, lifecycle, errors);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void antarchy$trackNetworkBiomes(CallbackInfo callback) {
        if (this.registryKey().equals(Registries.BIOME)) {
            var biomeEntries = this.entries.get(Registries.BIOME);
            Set<Identifier> ids = biomeEntries == null ? Set.of() : biomeEntries.elements().stream()
                    .map(entry -> entry.id()).collect(Collectors.toUnmodifiableSet());
            ((BiomeRegistrationLookup) this.concurrentRegistrationGetter).antarchy$setBiomeAvailability(ids::contains);
        }
    }
}
