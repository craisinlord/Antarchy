package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.craisinlord.antarchy.Antarchy;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class UltimateTrialRegistry {
    public static final Supplier<BlockEntityType<UltimateTrialSpawnerBlockEntity>> TRIAL_SPAWNER_BLOCK_ENTITY = lookup(BuiltInRegistries.BLOCK_ENTITY_TYPE, "ultimate_trial_spawner");
    public static final Supplier<BlockEntityType<UltimateVaultBlockEntity>> VAULT_BLOCK_ENTITY = lookup(BuiltInRegistries.BLOCK_ENTITY_TYPE, "ultimate_vault");
    public static final Supplier<EntityType<UltimateOminousItemSpawner>> OMINOUS_ITEM_SPAWNER = lookup(BuiltInRegistries.ENTITY_TYPE, "ultimate_ominous_item_spawner");
    public static final Supplier<Item> ULTIMATE_TRIAL_KEY = lookup(BuiltInRegistries.ITEM, "ultimate_trial_key");
    public static final Supplier<MobEffect> TRIAL_OMEN = lookup(BuiltInRegistries.MOB_EFFECT, "trial_omen");

    public static final Supplier<SimpleParticleType> TRIAL_SPAWNER_DETECTED_PLAYER = particle("ultimate_trial_spawner_detection");
    public static final Supplier<SimpleParticleType> TRIAL_SPAWNER_DETECTED_PLAYER_OMINOUS = particle("ultimate_trial_spawner_detection_ominous");
    public static final Supplier<SimpleParticleType> VAULT_CONNECTION = particle("ultimate_vault_connection");
    public static final Supplier<SimpleParticleType> OMINOUS_SPAWNING = particle("ultimate_ominous_spawning");
    public static final Supplier<SimpleParticleType> TRIAL_OMEN_PARTICLE = particle("trial_omen");

    public static final Supplier<SoundEvent> TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM = sound("block.ultimate_trial_spawner.about_to_spawn_item");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_AMBIENT = sound("block.ultimate_trial_spawner.ambient");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_AMBIENT_OMINOUS = sound("block.ultimate_trial_spawner.ambient_ominous");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_CLOSE_SHUTTER = sound("block.ultimate_trial_spawner.close_shutter");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_DETECT_PLAYER = sound("block.ultimate_trial_spawner.detect_player");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_EJECT_ITEM = sound("block.ultimate_trial_spawner.eject_item");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_OMINOUS_ACTIVATE = sound("block.ultimate_trial_spawner.ominous_activate");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_OPEN_SHUTTER = sound("block.ultimate_trial_spawner.open_shutter");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_SPAWN_ITEM = sound("block.ultimate_trial_spawner.spawn_item");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_SPAWN_ITEM_BEGIN = sound("block.ultimate_trial_spawner.spawn_item_begin");
    public static final Supplier<SoundEvent> TRIAL_SPAWNER_SPAWN_MOB = sound("block.ultimate_trial_spawner.spawn_mob");
    public static final Supplier<SoundEvent> VAULT_ACTIVATE = sound("block.ultimate_vault.activate");
    public static final Supplier<SoundEvent> VAULT_AMBIENT = sound("block.ultimate_vault.ambient");
    public static final Supplier<SoundEvent> VAULT_CLOSE_SHUTTER = sound("block.ultimate_vault.close_shutter");
    public static final Supplier<SoundEvent> VAULT_DEACTIVATE = sound("block.ultimate_vault.deactivate");
    public static final Supplier<SoundEvent> VAULT_EJECT_ITEM = sound("block.ultimate_vault.eject_item");
    public static final Supplier<SoundEvent> VAULT_INSERT_ITEM = sound("block.ultimate_vault.insert_item");
    public static final Supplier<SoundEvent> VAULT_INSERT_ITEM_FAIL = sound("block.ultimate_vault.insert_item_fail");
    public static final Supplier<SoundEvent> VAULT_OPEN_SHUTTER = sound("block.ultimate_vault.open_shutter");
    public static final Supplier<SoundEvent> VAULT_REJECT_REWARDED_PLAYER = sound("block.ultimate_vault.reject_rewarded_player");
    public static final Supplier<SoundEvent> TRIAL_OMEN_APPLY = sound("event.trial_omen");

    private UltimateTrialRegistry() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(Antarchy.MODID, path);
    }

    private static Supplier<SimpleParticleType> particle(String path) {
        Supplier<ParticleType<?>> type = lookup(BuiltInRegistries.PARTICLE_TYPE, path);
        return () -> (SimpleParticleType) type.get();
    }

    private static Supplier<SoundEvent> sound(String path) {
        return lookup(BuiltInRegistries.SOUND_EVENT, path);
    }

    @SuppressWarnings("unchecked")
    private static <T, R> Supplier<T> lookup(Registry<R> registry, String path) {
        ResourceLocation id = id(path);
        return new Supplier<>() {
            private T value;

            @Override
            public T get() {
                if (this.value == null) {
                    Object found = registry.getOptional(id).orElse(null);
                    if (found == null) {
                        throw new IllegalStateException("Missing Antarchy registry entry " + id);
                    }
                    this.value = (T) found;
                }
                return this.value;
            }
        };
    }
}
