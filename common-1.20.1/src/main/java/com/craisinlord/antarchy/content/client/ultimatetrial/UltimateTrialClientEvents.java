package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialEvents;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialRegistry;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialSpawner;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateVaultBlockEntity;
import com.craisinlord.antarchy.content.network.UltimateTrialEventPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class UltimateTrialClientEvents {
    private UltimateTrialClientEvents() {
    }

    public static void handle(UltimateTrialEventPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RandomSource random = level.random;
        BlockPos pos = payload.pos();
        int data = payload.data();
        switch (payload.event()) {
            case UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_PARTICLES ->
                    UltimateTrialSpawner.addSpawnParticles(level, pos, random, UltimateTrialSpawner.FlameParticle.decode(data).particleType);
            case UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_MOB_AT -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_SPAWN_MOB.get(), 1.0F, random);
                UltimateTrialSpawner.addSpawnParticles(level, pos, random, UltimateTrialSpawner.FlameParticle.decode(data).particleType);
            }
            case UltimateTrialEvents.TRIAL_SPAWNER_DETECT_PLAYER -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_DETECT_PLAYER.get(), 1.0F, random);
                UltimateTrialSpawner.addDetectPlayerParticles(level, pos, random, data, UltimateTrialRegistry.TRIAL_SPAWNER_DETECTED_PLAYER.get());
            }
            case UltimateTrialEvents.TRIAL_SPAWNER_EJECT_ITEM -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_EJECT_ITEM.get(), 1.0F, random);
                UltimateTrialSpawner.addEjectItemParticles(level, pos, random);
            }
            case UltimateTrialEvents.VAULT_ACTIVATE -> {
                if (level.getBlockEntity(pos) instanceof UltimateVaultBlockEntity vault) {
                    UltimateVaultBlockEntity.Client.emitActivationParticles(level, vault.getBlockPos(), vault.getBlockState(), vault.getSharedData(),
                            data == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SOUL_FIRE_FLAME);
                    playLocal(level, pos, UltimateTrialRegistry.VAULT_ACTIVATE.get(), 1.0F, random);
                }
            }
            case UltimateTrialEvents.VAULT_DEACTIVATE -> {
                UltimateVaultBlockEntity.Client.emitDeactivationParticles(level, pos, data == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SOUL_FIRE_FLAME);
                playLocal(level, pos, UltimateTrialRegistry.VAULT_DEACTIVATE.get(), 1.0F, random);
            }
            case UltimateTrialEvents.VAULT_EJECT_ITEM -> UltimateTrialSpawner.addEjectItemParticles(level, pos, random);
            case UltimateTrialEvents.TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_DETECT_PLAYER.get(), 1.0F, random);
                UltimateTrialSpawner.addDetectPlayerParticles(level, pos, random, data, UltimateTrialRegistry.TRIAL_SPAWNER_DETECTED_PLAYER_OMINOUS.get());
            }
            case UltimateTrialEvents.TRIAL_SPAWNER_BECOME_OMINOUS -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_OMINOUS_ACTIVATE.get(), data == 0 ? 0.3F : 1.0F, random);
                UltimateTrialSpawner.addDetectPlayerParticles(level, pos, random, 0, UltimateTrialRegistry.TRIAL_SPAWNER_DETECTED_PLAYER_OMINOUS.get());
                UltimateTrialSpawner.addBecomeOminousParticles(level, pos, random);
            }
            case UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_ITEM -> {
                playLocal(level, pos, UltimateTrialRegistry.TRIAL_SPAWNER_SPAWN_ITEM.get(), 1.0F, random);
                UltimateTrialSpawner.addSpawnParticles(level, pos, random, UltimateTrialSpawner.FlameParticle.decode(data).particleType);
            }
            default -> {
            }
        }
    }

    private static void playLocal(ClientLevel level, BlockPos pos, SoundEvent sound, float volume, RandomSource random) {
        level.playLocalSound(pos, sound, SoundSource.BLOCKS, volume, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, true);
    }
}
