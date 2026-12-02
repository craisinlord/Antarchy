package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.jetbrains.annotations.Nullable;

public class UltimateTrialSpawnerData {
    public static final String TAG_SPAWN_DATA = "spawn_data";
    private static final String TAG_NEXT_MOB_SPAWNS_AT = "next_mob_spawns_at";
    private static final int TRIAL_OMEN_PER_BAD_OMEN_LEVEL = 18000;
    private static final String WAVE_KEY = "AntarchyWave";
    private static final Codec<Set<UUID>> UUID_SET_CODEC = UUIDUtil.CODEC.listOf().xmap(HashSet::new, ArrayList::new);
    public static final MapCodec<UltimateTrialSpawnerData> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            UUID_SET_CODEC.optionalFieldOf("registered_players", new HashSet<>()).forGetter(data -> data.detectedPlayers),
            UUID_SET_CODEC.optionalFieldOf("current_mobs", new HashSet<>()).forGetter(data -> data.currentMobs),
            Codec.LONG.optionalFieldOf("cooldown_ends_at", 0L).forGetter(data -> data.cooldownEndsAt),
            Codec.LONG.optionalFieldOf(TAG_NEXT_MOB_SPAWNS_AT, 0L).forGetter(data -> data.nextMobSpawnsAt),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("total_mobs_spawned", 0).forGetter(data -> data.totalMobsSpawned),
            UltimateSpawnData.CODEC.optionalFieldOf(TAG_SPAWN_DATA).forGetter(data -> data.nextSpawnData),
            ResourceLocation.CODEC.optionalFieldOf("ejecting_loot_table").forGetter(data -> data.ejectingLootTable)
    ).apply(instance, UltimateTrialSpawnerData::new));
    protected final Set<UUID> detectedPlayers = new HashSet<>();
    protected final Set<UUID> currentMobs = new HashSet<>();
    protected long cooldownEndsAt;
    protected long nextMobSpawnsAt;
    protected int totalMobsSpawned;
    protected Optional<UltimateSpawnData> nextSpawnData;
    protected Optional<ResourceLocation> ejectingLootTable;
    @Nullable
    protected Entity displayEntity;
    @Nullable
    private SimpleWeightedRandomList<ItemStack> dispensing;
    protected double spin;
    protected double oSpin;

    public UltimateTrialSpawnerData() {
        this(Collections.emptySet(), Collections.emptySet(), 0L, 0L, 0, Optional.empty(), Optional.empty());
    }

    public UltimateTrialSpawnerData(Set<UUID> detectedPlayers, Set<UUID> currentMobs, long cooldownEndsAt, long nextMobSpawnsAt,
                                    int totalMobsSpawned, Optional<UltimateSpawnData> nextSpawnData, Optional<ResourceLocation> ejectingLootTable) {
        this.detectedPlayers.addAll(detectedPlayers);
        this.currentMobs.addAll(currentMobs);
        this.cooldownEndsAt = cooldownEndsAt;
        this.nextMobSpawnsAt = nextMobSpawnsAt;
        this.totalMobsSpawned = totalMobsSpawned;
        this.nextSpawnData = nextSpawnData;
        this.ejectingLootTable = ejectingLootTable;
    }

    public void reset() {
        this.detectedPlayers.clear();
        this.totalMobsSpawned = 0;
        this.nextMobSpawnsAt = 0L;
        this.cooldownEndsAt = 0L;
        this.currentMobs.clear();
        this.nextSpawnData = Optional.empty();
    }

    public boolean hasMobToSpawn(UltimateTrialSpawner spawner, RandomSource random) {
        boolean hasId = this.getOrCreateNextSpawnData(spawner, random).getEntityToSpawn().contains("id", 8);
        return hasId || !spawner.getConfig().spawnPotentialsDefinition().isEmpty();
    }

    public boolean hasFinishedSpawningAllMobs(UltimateTrialSpawnerConfig config, int additionalPlayers) {
        return this.totalMobsSpawned >= config.calculateTargetTotalMobs(additionalPlayers);
    }

    public boolean haveAllCurrentMobsDied() {
        return this.currentMobs.isEmpty();
    }

    public boolean isReadyToSpawnNextMob(ServerLevel level, UltimateTrialSpawnerConfig config, int additionalPlayers) {
        return level.getGameTime() >= this.nextMobSpawnsAt && this.currentMobs.size() < config.calculateTargetSimultaneousMobs(additionalPlayers);
    }

    public int countAdditionalPlayers(BlockPos pos) {
        return Math.max(0, this.detectedPlayers.size() - 1);
    }

    public void tryDetectPlayers(ServerLevel level, BlockPos pos, UltimateTrialSpawner spawner) {
        boolean skip = (pos.asLong() + level.getGameTime()) % 20L != 0L;
        if (skip) {
            return;
        }
        if (spawner.getState().equals(UltimateTrialSpawnerState.COOLDOWN) && spawner.isOminous()) {
            return;
        }
        List<UUID> detected = spawner.getPlayerDetector().detect(level, pos, spawner.getRequiredPlayerRange(), true);
        boolean becameOminous;
        if (!spawner.isOminous() && !detected.isEmpty()) {
            Optional<OminousHolder> holder = findPlayerWithOminousEffect(level, detected);
            holder.ifPresent(found -> {
                Player player = found.player();
                if (found.effect() == MobEffects.BAD_OMEN) {
                    transformBadOmenIntoTrialOmen(player);
                }
                UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_BECOME_OMINOUS, BlockPos.containing(player.getEyePosition()), 0);
                spawner.applyOminous(level, pos);
            });
            becameOminous = holder.isPresent();
        } else {
            becameOminous = false;
        }
        if (!spawner.getState().equals(UltimateTrialSpawnerState.COOLDOWN) || becameOminous) {
            boolean noneRegistered = spawner.getData().detectedPlayers.isEmpty();
            List<UUID> toAdd = noneRegistered ? detected : spawner.getPlayerDetector().detect(level, pos, spawner.getRequiredPlayerRange(), false);
            if (this.detectedPlayers.addAll(toAdd)) {
                this.nextMobSpawnsAt = Math.max(level.getGameTime() + UltimateTrialSpawner.DETECT_PLAYER_SPAWN_BUFFER, this.nextMobSpawnsAt);
                if (!becameOminous) {
                    int event = spawner.isOminous() ? UltimateTrialEvents.TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS : UltimateTrialEvents.TRIAL_SPAWNER_DETECT_PLAYER;
                    UltimateTrialEvents.send(level, event, pos, this.detectedPlayers.size());
                }
            }
        }
    }

    private static Optional<OminousHolder> findPlayerWithOminousEffect(ServerLevel level, List<UUID> players) {
        Player badOmenPlayer = null;
        MobEffect trialOmen = UltimateTrialRegistry.TRIAL_OMEN.get();
        for (UUID uuid : players) {
            Player player = level.getPlayerByUUID(uuid);
            if (player != null) {
                if (player.hasEffect(trialOmen)) {
                    return Optional.of(new OminousHolder(player, trialOmen));
                }
                if (player.hasEffect(MobEffects.BAD_OMEN)) {
                    badOmenPlayer = player;
                }
            }
        }
        return Optional.ofNullable(badOmenPlayer).map(player -> new OminousHolder(player, MobEffects.BAD_OMEN));
    }

    public void resetAfterBecomingOminous(UltimateTrialSpawner spawner, ServerLevel level) {
        this.currentMobs.stream().map(level::getEntity).forEach(entity -> {
            if (entity != null) {
                UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_MOB_AT, entity.blockPosition(), UltimateTrialSpawner.FlameParticle.NORMAL.encode());
                if (entity instanceof Mob mob) {
                    UltimateTrialSpawner.dropPreservedEquipment(mob);
                }
                entity.remove(Entity.RemovalReason.DISCARDED);
            }
        });
        if (!spawner.getOminousConfig().spawnPotentialsDefinition().isEmpty()) {
            this.nextSpawnData = Optional.empty();
        }
        this.totalMobsSpawned = 0;
        this.currentMobs.clear();
        this.nextMobSpawnsAt = level.getGameTime() + spawner.getOminousConfig().ticksBetweenSpawn();
        spawner.markUpdated();
        this.cooldownEndsAt = level.getGameTime() + spawner.getOminousConfig().ticksBetweenItemSpawners();
    }

    private static void transformBadOmenIntoTrialOmen(Player player) {
        MobEffectInstance badOmen = player.getEffect(MobEffects.BAD_OMEN);
        if (badOmen != null) {
            int levels = badOmen.getAmplifier() + 1;
            int duration = TRIAL_OMEN_PER_BAD_OMEN_LEVEL * levels;
            player.removeEffect(MobEffects.BAD_OMEN);
            player.addEffect(new MobEffectInstance(UltimateTrialRegistry.TRIAL_OMEN.get(), duration, 0));
        }
    }

    public boolean isReadyToOpenShutter(ServerLevel level, float delay, int targetCooldownLength) {
        long start = this.cooldownEndsAt - targetCooldownLength;
        return (float) level.getGameTime() >= (float) start + delay;
    }

    public boolean isReadyToEjectItems(ServerLevel level, float interval, int targetCooldownLength) {
        long start = this.cooldownEndsAt - targetCooldownLength;
        return (float) (level.getGameTime() - start) % interval == 0.0F;
    }

    public boolean isCooldownFinished(ServerLevel level) {
        return level.getGameTime() >= this.cooldownEndsAt;
    }

    public void setEntityId(UltimateTrialSpawner spawner, RandomSource random, EntityType<?> type) {
        this.getOrCreateNextSpawnData(spawner, random).getEntityToSpawn().putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    protected UltimateSpawnData getOrCreateNextSpawnData(UltimateTrialSpawner spawner, RandomSource random) {
        UltimateSpawnData picked;
        if (this.nextSpawnData.isPresent()) {
            picked = this.nextSpawnData.get();
        } else {
            SimpleWeightedRandomList<UltimateSpawnData> potentials = spawner.getConfig().spawnPotentialsDefinition();
            Optional<UltimateSpawnData> rolled = potentials.isEmpty() ? this.nextSpawnData : potentials.getRandom(random).map(WeightedEntry.Wrapper::getData);
            this.nextSpawnData = Optional.of(rolled.orElseGet(UltimateSpawnData::new));
            spawner.markUpdated();
            picked = this.nextSpawnData.get();
        }
        return this.pickFromWave(picked, spawner, random);
    }

    private UltimateSpawnData pickFromWave(UltimateSpawnData original, UltimateTrialSpawner spawner, RandomSource random) {
        UltimateTrialSpawnerConfig config = spawner.getConfig();
        SimpleWeightedRandomList<UltimateSpawnData> potentials = config.spawnPotentialsDefinition();
        int waves = 0;
        for (WeightedEntry.Wrapper<UltimateSpawnData> entry : potentials.unwrap()) {
            waves = Math.max(waves, entry.getData().entityToSpawn().getInt(WAVE_KEY));
        }
        if (waves <= 0) {
            return original;
        }
        int total = Math.max(1, config.calculateTargetTotalMobs(this.detectedPlayers.size()));
        int wave = Math.min(waves, 1 + this.totalMobsSpawned * waves / total);
        if (original != null && original.entityToSpawn().getInt(WAVE_KEY) == wave) {
            return original;
        }
        SimpleWeightedRandomList.Builder<UltimateSpawnData> builder = SimpleWeightedRandomList.builder();
        for (WeightedEntry.Wrapper<UltimateSpawnData> entry : potentials.unwrap()) {
            if (entry.getData().entityToSpawn().getInt(WAVE_KEY) == wave) {
                builder.add(entry.getData(), entry.getWeight().asInt());
            }
        }
        Optional<UltimateSpawnData> waveData = builder.build().getRandomValue(random);
        if (waveData.isEmpty()) {
            return original;
        }
        this.nextSpawnData = waveData;
        return waveData.get();
    }

    @Nullable
    public Entity getOrCreateDisplayEntity(UltimateTrialSpawner spawner, Level level, UltimateTrialSpawnerState state) {
        if (!state.hasSpinningMob()) {
            return null;
        }
        if (this.displayEntity == null) {
            CompoundTag tag = this.getOrCreateNextSpawnData(spawner, level.getRandom()).getEntityToSpawn();
            if (tag.contains("id", 8)) {
                this.displayEntity = EntityType.loadEntityRecursive(tag, level, Function.identity());
            }
        }
        return this.displayEntity;
    }

    public CompoundTag getUpdateTag(UltimateTrialSpawnerState state) {
        CompoundTag tag = new CompoundTag();
        if (state == UltimateTrialSpawnerState.ACTIVE) {
            tag.putLong(TAG_NEXT_MOB_SPAWNS_AT, this.nextMobSpawnsAt);
        }
        this.nextSpawnData.ifPresent(spawnData -> tag.put(TAG_SPAWN_DATA,
                (Tag) UltimateSpawnData.CODEC.encodeStart(NbtOps.INSTANCE, spawnData).result().orElseThrow(() -> new IllegalStateException("Invalid SpawnData"))));
        return tag;
    }

    public double getSpin() {
        return this.spin;
    }

    public double getOSpin() {
        return this.oSpin;
    }

    SimpleWeightedRandomList<ItemStack> getDispensingItems(ServerLevel level, UltimateTrialSpawnerConfig config, BlockPos pos) {
        if (this.dispensing != null) {
            return this.dispensing;
        }
        LootTable lootTable = level.getServer().getLootData().getLootTable(config.itemsToDropWhenOminous());
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        long seed = lowResolutionPosition(level, pos);
        ObjectArrayList<ItemStack> items = lootTable.getRandomItems(params, seed);
        if (items.isEmpty()) {
            return SimpleWeightedRandomList.empty();
        }
        SimpleWeightedRandomList.Builder<ItemStack> builder = new SimpleWeightedRandomList.Builder<>();
        for (ItemStack stack : items) {
            builder.add(stack.copyWithCount(1), stack.getCount());
        }
        this.dispensing = builder.build();
        return this.dispensing;
    }

    private static long lowResolutionPosition(ServerLevel level, BlockPos pos) {
        BlockPos low = new BlockPos(Mth.floor(pos.getX() / 30.0F), Mth.floor(pos.getY() / 20.0F), Mth.floor(pos.getZ() / 30.0F));
        return level.getSeed() + low.asLong();
    }

    private record OminousHolder(Player player, MobEffect effect) {
    }
}
