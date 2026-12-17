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
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.server.packs.resources.ResourceManager;

@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class ResourceBiomeRegistrationMixin<T> extends RegistryLoadTask<T> {
    @Shadow
    @Final
    private ResourceManager resourceManager;

    protected ResourceBiomeRegistrationMixin(RegistryDataLoader.RegistryData<T> data, Lifecycle lifecycle, Map<ResourceKey<?>, Exception> errors) {
        super(data, lifecycle, errors);
    }

    @Inject(method = "<init>*", at = @At("RETURN"))
    private void antarchy$trackBiomeResources(CallbackInfo callback) {
        if (this.registryKey().equals(Registries.BIOME)) {
            var converter = FileToIdConverter.registry(Registries.BIOME);
            var files = converter.listMatchingResources(this.resourceManager).keySet();
            ((BiomeRegistrationLookup) this.concurrentRegistrationGetter).antarchy$setBiomeAvailability(id -> files.contains(converter.idToFile(id)));
        }
    }
}
