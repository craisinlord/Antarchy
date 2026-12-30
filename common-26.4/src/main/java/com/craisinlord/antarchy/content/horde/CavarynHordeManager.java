package com.craisinlord.antarchy.content.horde;

import com.craisinlord.antarchy.content.enchantment.ImplantBond;
import com.craisinlord.antarchy.content.util.BlockBreakPermission;
import com.craisinlord.antarchy.content.util.BlockSounds;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancementTriggers;
import com.craisinlord.antarchy.content.brood.BroodEncounterManager;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHordeVisit;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.HerculesBeetleImpactShakePayload;
import com.craisinlord.antarchy.content.network.HordeIntensityPayload;
import com.craisinlord.antarchy.content.util.LegacySavedDataFiles;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class CavarynHordeManager {
    private static final ResourceKey<Level> CAVARYN = ResourceKey.create(
            Registries.DIMENSION,
            Antarchy.id("cavaryn")
    );
    private static final ResourceKey<Biome> BIOWART_CAVES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("biowart_caves")
    );
    private static final ResourceKey<Biome> CAVARYN_MOLEWORM_CAVES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("cavaryn_moleworm_caves")
    );
    private static final Identifier DORMANT_HORDE = Antarchy.id("dormant");
    private static final Identifier AWAKENING_HORDE = Antarchy.id("awakening");
    private static final Identifier WAVE_ONE_HORDE = Antarchy.id("wave_1");
    private static final Identifier WAVE_TWO_HORDE = Antarchy.id("wave_2");
    private static final Identifier WAVE_THREE_HORDE = Antarchy.id("wave_3");
    private static final Identifier FINAL_HORDE = Antarchy.id("final");
    private static final String DATA_ID = "antarchy_cavaryn_hordes";

    private static final int GROUP_RADIUS_BLOCKS = 128;
    private static final int ATTENTION_THRESHOLD = 100;
    private static final int TIGERS_EYE_TRIGGER_LEVEL = 125;
    private static final Identifier TIGERS_EYE_BLOCK = Antarchy.id("tigers_eye_block");
    private static final int HOSTILE_KILL_ATTENTION = 4;
    private static final int MOB_KILL_ATTENTION = 3;
    private static final int EGG_OR_NEST_BREAK_ATTENTION = 5;
    private static final int BLOCK_BREAK_ATTENTION = 0;
    private static final int STALE_ATTENTION_PRUNE_TICKS = 20 * 60 * 20;
    private static final int PLAYER_CHECK_INTERVAL = 20;
    private static final int DORMANT_ATTENTION_DECAY_INTERVAL = 20 * 15;
    private static final int DORMANT_MIN_SPAWN_INTERVAL = 20 * 50;
    private static final int DORMANT_RANDOM_SPAWN_INTERVAL = 20 * 35;
    private static final int AWAKENING_SKIRMISH_INTERVAL = 20 * 8;
    private static final int AWAKENING_TICKS = 20 * 25;
    private static final int PULSE_INTERVAL_TICKS = 20 * 18;
    private static final int RECOVERY_TICKS = 20 * 60;
    private static final int ABANDON_TIMEOUT_TICKS = 20 * 20;
    private static final int HERCULES_TIMEOUT_TICKS = 20 * 180;
    private static final int MAX_HORDE_MOBS_PER_ENCOUNTER = 48;
    private static final int MAX_DORMANT_MOBS_PER_AREA = 8;
    private static final int MAX_SPAWN_ATTEMPTS_PER_MOB = 18;
    private static final int ROOF_BEDROCK_LAYERS = 6;
    private static final double MIN_SPAWN_DISTANCE = 18.0D;
    private static final double MAX_SPAWN_DISTANCE = 36.0D;
    private static final int EGG_HATCH_ACCELERATION_MIN_ATTENTION = ATTENTION_THRESHOLD / 2;
    private static final int DISTURBANCE_HOLD_TICKS = 20 * 60;
    private static final int DORMANT_PEAK_MIN_SPAWN_INTERVAL = 20 * 12;
    private static final int DORMANT_PEAK_RANDOM_SPAWN_INTERVAL = 20 * 8;
    private static final int DORMANT_RETRY_TICKS = 20 * 5;
    private static final int TRACKED_SPAWN_ROUNDS = 5;
    private static final double HORDE_FOLLOW_RANGE = 48.0D;
    private static final int STAGE_CALM = 0;
    private static final int STAGE_STIRRING = 1;
    private static final int STAGE_HUNTING = 2;
    private static final int STAGE_SWARMING = 3;
    private static final int STIRRING_LEVEL = ATTENTION_THRESHOLD / 3;
    private static final int HUNTING_LEVEL = ATTENTION_THRESHOLD * 2 / 3;
    private static final int STAGE_DROP_MARGIN = 8;
    private static final int ANSWER_COOLDOWN_TICKS = 20 * 6;
    private static final int QUIET_AFTER_ANTZILLA_TICKS = 72000;

    private CavarynHordeManager() {
    }

    public static void tick(ServerLevel level) {
        BroodEncounterManager.tick(level);
        if (!level.dimension().equals(CAVARYN)) {
            return;
        }

        HordeData data = get(level);
        if (!hordesEnabled(level)) {
            clearDisabledState(level, data);
            return;
        }
        long gameTime = level.getGameTime();
        if (gameTime % PLAYER_CHECK_INTERVAL == 0L) {
            tickPlayers(level, data, gameTime);
        }
        tickEncounters(level, data, gameTime);
        if (gameTime % 100L == 0L) {
            data.prune(level, gameTime);
        }
    }

    public static boolean isCavaryn(Level level) {
        return level.dimension().equals(CAVARYN);
    }

    public static void addActionAttention(ServerPlayer player, int amount) {
        if (amount <= 0 || !(player.level() instanceof ServerLevel level) || !level.dimension().equals(CAVARYN) || !hordesEnabled(level)) {
            return;
        }
        if (!isValidHordeTarget(player) || !isHordeBiome(level, player.blockPosition()) || isPlayerInActiveEncounter(level, player)
                || broodShelters(level, player)) {
            return;
        }
        addAttention(level, player, scaleActionAttention(level, amount));
    }

    private static boolean broodShelters(ServerLevel level, ServerPlayer player) {
        return BroodEncounterManager.get(level).shelters(level, player);
    }

    public static float pressureNear(ServerLevel level, BlockPos pos, double radius) {
        if (!level.dimension().equals(CAVARYN) || !hordesEnabled(level)) {
            return 0.0F;
        }
        double radiusSqr = radius * radius;
        HordeData data = get(level);
        int highest = 0;
        for (ServerPlayer player : level.players()) {
            if (!isValidHordeTarget(player) || player.blockPosition().distSqr(pos) > radiusSqr) {
                continue;
            }
            PlayerAttention attention = data.players.get(player.getUUID());
            if (attention != null) {
                highest = Math.max(highest, attention.attention);
            }
        }
        return Math.clamp(highest / (float) ATTENTION_THRESHOLD, 0.0F, 1.0F);
    }

    public static void quietAfterAntzilla(ServerLevel level) {
        if (!level.dimension().equals(CAVARYN)) {
            return;
        }
        HordeData data = get(level);
        data.quietUntil = level.getGameTime() + QUIET_AFTER_ANTZILLA_TICKS;
        data.encounters.clear();
        data.players.values().forEach(attention -> attention.fade(ATTENTION_THRESHOLD));
        data.setDirty();
    }

    private static boolean antzillaFight(ServerLevel level, BlockPos pos) {
        return AntzillaHiveEntity.fightNear(level, Vec3.atCenterOf(pos));
    }

    public static void recordMobKill(ServerPlayer player, LivingEntity killed) {
        if (ImplantBond.isHatchling(killed)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(CAVARYN) || !hordesEnabled(level)) {
            return;
        }
        if (!isValidHordeTarget(player) || !isHordeBiome(level, player.blockPosition())) {
            return;
        }
        if (isPlayerInActiveEncounter(level, player) || broodShelters(level, player)) {
            return;
        }
        addAttention(level, player, scaleActionAttention(level, killed instanceof Enemy || killed.getType().getCategory() == MobCategory.MONSTER ? HOSTILE_KILL_ATTENTION : MOB_KILL_ATTENTION));
    }

    public static void recordBlockBreak(ServerPlayer player, BlockState brokenState, BlockPos pos) {
        if (BlockBreakPermission.isAsking() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        triggerTigersEyeBlockBreak(player, level, brokenState);
        if (!level.dimension().equals(CAVARYN) || !hordesEnabled(level)) {
            return;
        }
        if (!isValidHordeTarget(player) || !isHordeBiome(level, pos) || isPlayerInActiveEncounter(level, player)
                || broodShelters(level, player)) {
            return;
        }
        int amount = scaleActionAttention(level, isEggOrNest(brokenState) ? EGG_OR_NEST_BREAK_ATTENTION : BLOCK_BREAK_ATTENTION);
        if (amount > 0) {
            addAttention(level, player, amount);
        }
    }

    private static void triggerTigersEyeBlockBreak(ServerPlayer player, ServerLevel level, BlockState brokenState) {
        if (!level.dimension().equals(CAVARYN)
                || !hordesEnabled(level)
                || !isValidHordeTarget(player)
                || !BuiltInRegistries.BLOCK.getKey(brokenState.getBlock()).equals(TIGERS_EYE_BLOCK)) {
            return;
        }

        HordeData data = get(level);
        PlayerAttention attention = data.players.computeIfAbsent(player.getUUID(), ignored -> new PlayerAttention());
        attention.attention = TIGERS_EYE_TRIGGER_LEVEL;
        attention.areaKey = areaKey(player.blockPosition());
        attention.lastSeenGameTime = level.getGameTime();
        data.setDirty();
        AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(attention.attention / (float) ATTENTION_THRESHOLD));
    }

    public static boolean isHordeBiome(ServerLevelAccessor level, BlockPos pos) {
        return level.getBiome(pos).is(AntarchyTags.Biomes.USES_HORDE_SYSTEM);
    }

    public static int maxHordeLevel() {
        return ATTENTION_THRESHOLD;
    }

    public static int getHordeLevel(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(CAVARYN)) {
            return -1;
        }

        PlayerAttention attention = get(level).players.get(player.getUUID());
        return attention != null ? attention.attention : 0;
    }

    public static boolean shouldAccelerateNearbyEggHatching(ServerLevel level, BlockPos pos, double playerRadius, RandomSource random) {
        if (!level.dimension().equals(CAVARYN) || !hordesEnabled(level) || !isHordeBiome(level, pos)) {
            return false;
        }

        double radiusSqr = playerRadius * playerRadius;
        HordeData data = get(level);
        int highestAttention = 0;
        for (ServerPlayer player : level.players()) {
            if (!isValidHordeTarget(player) || player.blockPosition().distSqr(pos) > radiusSqr) {
                continue;
            }
            PlayerAttention attention = data.players.get(player.getUUID());
            if (attention == null) {
                continue;
            }
            highestAttention = Math.max(highestAttention, attention.attention);
        }

        if (highestAttention < EGG_HATCH_ACCELERATION_MIN_ATTENTION) {
            return false;
        }

        float pressure = highestAttention / (float) ATTENTION_THRESHOLD;
        float chance = Mth.lerp(pressure, 0.02F, 0.3F);
        return random.nextFloat() < chance;
    }

    public static int setHordeLevel(ServerPlayer player, int levelValue) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(CAVARYN)) {
            return -1;
        }
        if (!isValidHordeTarget(player)) {
            return -1;
        }

        HordeData data = get(level);
        PlayerAttention attention = data.players.computeIfAbsent(player.getUUID(), ignored -> new PlayerAttention());
        int currentAttention = attention.attention;
        int clampedLevel = Math.clamp(levelValue, 0, ATTENTION_THRESHOLD);
        if (!hordesEnabled(level) && clampedLevel > currentAttention) {
            return currentAttention;
        }
        attention.attention = clampedLevel;
        attention.areaKey = areaKey(player.blockPosition());
        attention.lastSeenGameTime = level.getGameTime();
        if (attention.attention < ATTENTION_THRESHOLD) {
            data.encounters.removeIf(encounter -> encounter.center.distSqr(player.blockPosition()) <= GROUP_RADIUS_BLOCKS * GROUP_RADIUS_BLOCKS);
        }
        data.setDirty();
        AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(attention.attention / (float) ATTENTION_THRESHOLD));
        return attention.attention;
    }

    private static void tickPlayers(ServerLevel level, HordeData data, long gameTime) {
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(0.0F));
                PlayerAttention attention = data.players.get(player.getUUID());
                if (attention != null && attention.attention > 0) {
                    attention.fade(10);
                    data.setDirty();
                }
                continue;
            }

            UUID uuid = player.getUUID();
            seen.add(uuid);
            PlayerAttention attention = data.players.computeIfAbsent(uuid, ignored -> new PlayerAttention());
            if (!player.isAlive()) {
                attention.fade(10);
                data.setDirty();
                AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(0.0F));
                continue;
            }

            boolean inHordeBiome = isHordeBiome(level, player.blockPosition());
            if (!inHordeBiome) {
                attention.fade(10);
                data.setDirty();
                AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(0.0F));
                continue;
            }

            attention.lastSeenGameTime = gameTime;
            if (antzillaFight(level, player.blockPosition())) {
                attention.fade(10);
                data.encounters.removeIf(encounter -> encounter.center.distSqr(player.blockPosition()) <= GROUP_RADIUS_BLOCKS * GROUP_RADIUS_BLOCKS);
                data.setDirty();
                AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(0.0F));
                continue;
            }
            boolean recentlyDisturbed = gameTime - attention.lastDisturbanceGameTime < DISTURBANCE_HOLD_TICKS;
            BlockPos pos = player.blockPosition();
            long currentArea = areaKey(pos);
            if (attention.areaKey != currentArea) {
                attention.areaKey = currentArea;
                if (!recentlyDisturbed) {
                    attention.fade(8);
                }
                data.setDirty();
            } else if (!isPlayerInActiveEncounter(level, player)
                    && !recentlyDisturbed && gameTime % DORMANT_ATTENTION_DECAY_INTERVAL == 0L) {
                attention.fade(1);
                data.setDirty();
            }

            Encounter encounter = findNearbyEncounter(data, player.blockPosition());
            boolean broodSuppressed = BroodEncounterManager.get(level).suppresses(level, player);
            if (!broodSuppressed && encounter == null && attention.attention >= ATTENTION_THRESHOLD) {
                startEncounter(level, data, player);
                encounter = findNearbyEncounter(data, player.blockPosition());
            }
            if (!broodSuppressed && encounter == null) {
                tickDormantPressure(level, data, player, attention, currentArea, gameTime);
                updateStage(player, attention);
            }
            AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(attention.attention / (float) ATTENTION_THRESHOLD));
        }

        for (Map.Entry<UUID, PlayerAttention> entry : data.players.entrySet()) {
            if (!seen.contains(entry.getKey())) {
                entry.getValue().fade(4);
            }
        }
    }

    private static void tickEncounters(ServerLevel level, HordeData data, long gameTime) {
        Iterator<Encounter> iterator = data.encounters.iterator();
        while (iterator.hasNext()) {
            Encounter encounter = iterator.next();
            List<ServerPlayer> targets = targetsFor(level, encounter);
            if (targets.isEmpty()) {
                if (encounter.abandonedSince < 0L) {
                    encounter.abandonedSince = gameTime;
                }
                if (gameTime - encounter.abandonedSince >= ABANDON_TIMEOUT_TICKS) {
                    iterator.remove();
                    data.setDirty();
                }
                continue;
            }
            encounter.abandonedSince = -1L;
            encounter.center = averageBlockPos(targets);

            if (encounter.phase == Phase.AWAKENING && gameTime >= encounter.nextSkirmishTime) {
                spawnAwakeningSkirmish(level, encounter, targets);
                encounter.nextSkirmishTime = gameTime + AWAKENING_SKIRMISH_INTERVAL;
                data.setDirty();
            }
            if (encounter.phase == Phase.AWAKENING && gameTime >= encounter.nextPulseTime) {
                encounter.phase = Phase.SWARMING;
                encounter.nextPulseTime = gameTime;
            }
            if (encounter.phase == Phase.SWARMING && gameTime >= encounter.nextPulseTime) {
                spawnPulse(level, encounter, targets);
                encounter.wave++;
                encounter.nextPulseTime = gameTime + PULSE_INTERVAL_TICKS;
                if (encounter.wave >= 4) {
                    encounter.phase = Phase.HERCULES;
                }
                data.setDirty();
            }
            if (encounter.phase == Phase.HERCULES && herculesCleared(level, encounter, gameTime)) {
                boolean defeated = herculesDefeated(level, encounter);
                for (ServerPlayer player : targetsFor(level, encounter)) {
                    if (defeated) {
                        AntarchyAdvancementTriggers.hordePhaseChanged(player, "completed");
                    }
                    if (defeated || encounter.herculesIds.isEmpty()) {
                        playHiveCue(player, AntarchySoundEvents.CAVARYN_HIVE_RETREAT.get(), 1.0F);
                    }
                }
                encounter.phase = Phase.RECOVERY;
                encounter.recoveryEndsAt = gameTime + RECOVERY_TICKS;
                data.setDirty();
            }
            if (encounter.phase == Phase.RECOVERY && gameTime >= encounter.recoveryEndsAt) {
                fadeAttentionNear(level, data, encounter.center, 70);
                iterator.remove();
                data.setDirty();
            }
        }
    }

    private static void tickDormantPressure(ServerLevel level, HordeData data, ServerPlayer player, PlayerAttention attention, long areaKey, long gameTime) {
        long nextSpawnTime = data.areaSpawnCooldowns.getOrDefault(areaKey, 0L);
        if (gameTime < nextSpawnTime || level.getDifficulty() == Difficulty.PEACEFUL || !mobSpawningEnabled(level)) {
            return;
        }

        CavarynHordeDefinitions.Definition definition = CavarynHordeDefinitions.get(level, hordeForPosition(level, player.blockPosition(), DORMANT_HORDE));
        int existing = countNearbyDirectHordeMobs(level, player.blockPosition(), 48.0D);
        if (existing >= definition.resolvedMaxActive(level, scaleSpawnCount(level, MAX_DORMANT_MOBS_PER_AREA))) {
            data.areaSpawnCooldowns.put(areaKey, gameTime + DORMANT_MIN_SPAWN_INTERVAL);
            data.setDirty();
            return;
        }

        boolean highAttention = attention.attention >= ATTENTION_THRESHOLD * 2 / 3;
        List<CavarynHordeDefinitions.SpawnChoice> choices = definition.buildSpawnList(level, 1, highAttention, level.getRandom());
        int spawned = 0;
        for (CavarynHordeDefinitions.SpawnChoice choice : choices) {
            if (spawnDirectMob(level, null, choice, player)) {
                spawned++;
            }
        }
        long delay = spawned > 0 || choices.isEmpty()
                ? dormantMinInterval(attention.attention) + level.getRandom().nextInt(dormantRandomInterval(attention.attention))
                : DORMANT_RETRY_TICKS;
        data.areaSpawnCooldowns.put(areaKey, gameTime + delay);
        data.setDirty();
    }

    private static int dormantMinInterval(int attention) {
        float pressure = Math.clamp(attention / (float) ATTENTION_THRESHOLD, 0.0F, 1.0F);
        return Mth.floor(Mth.lerp(pressure, (float) DORMANT_MIN_SPAWN_INTERVAL, (float) DORMANT_PEAK_MIN_SPAWN_INTERVAL));
    }

    private static int dormantRandomInterval(int attention) {
        float pressure = Math.clamp(attention / (float) ATTENTION_THRESHOLD, 0.0F, 1.0F);
        return Math.max(1, Mth.floor(Mth.lerp(pressure, (float) DORMANT_RANDOM_SPAWN_INTERVAL, (float) DORMANT_PEAK_RANDOM_SPAWN_INTERVAL)));
    }

    private static boolean herculesCleared(ServerLevel level, Encounter encounter, long gameTime) {
        if (encounter.herculesIds.isEmpty() || gameTime >= encounter.herculesTimeoutAt) {
            return true;
        }
        for (UUID uuid : encounter.herculesIds) {
            if (herculesFate(level, encounter, uuid) == HerculesFate.ALIVE_OR_UNKNOWN) {
                return false;
            }
        }
        return true;
    }

    private static boolean herculesDefeated(ServerLevel level, Encounter encounter) {
        if (encounter.herculesIds.isEmpty()) {
            return false;
        }
        for (UUID uuid : encounter.herculesIds) {
            if (herculesFate(level, encounter, uuid) != HerculesFate.KILLED) {
                return false;
            }
        }
        return true;
    }

    private static HerculesFate herculesFate(ServerLevel level, Encounter encounter, UUID uuid) {
        if (encounter.herculesLeft.contains(uuid)) {
            return HerculesFate.LEFT;
        }
        Entity entity = level.getEntity(uuid);
        if (entity instanceof LivingEntity living && living.isAlive() && !living.isRemoved()) {
            long seen = living.blockPosition().asLong();
            Long previous = encounter.herculesLastSeen.put(uuid, seen);
            if (previous == null || previous != seen) {
                get(level).setDirty();
            }
            return HerculesFate.ALIVE_OR_UNKNOWN;
        }
        if (entity != null) {
            return HerculesFate.KILLED;
        }
        long lastSeen = encounter.herculesLastSeen.getOrDefault(uuid, encounter.center.asLong());
        return level.areEntitiesLoaded(ChunkPos.pack(BlockPos.of(lastSeen))) ? HerculesFate.KILLED : HerculesFate.ALIVE_OR_UNKNOWN;
    }

    public static void herculesLeft(ServerLevel level, UUID uuid) {
        HordeData data = get(level);
        for (Encounter encounter : data.encounters) {
            if (encounter.herculesIds.contains(uuid) && encounter.herculesLeft.add(uuid)) {
                data.setDirty();
            }
        }
    }

    private enum HerculesFate {
        ALIVE_OR_UNKNOWN,
        KILLED,
        LEFT
    }

    private static void addAttention(ServerLevel level, ServerPlayer player, int amount) {
        HordeData data = get(level);
        if (level.getGameTime() < data.quietUntil || antzillaFight(level, player.blockPosition())) {
            return;
        }
        PlayerAttention attention = data.players.computeIfAbsent(player.getUUID(), ignored -> new PlayerAttention());
        attention.lastSeenGameTime = level.getGameTime();
        attention.areaKey = areaKey(player.blockPosition());
        attention.lastDisturbanceGameTime = level.getGameTime();
        attention.add(amount);
        long latestNextSpawn = level.getGameTime() + dormantMinInterval(attention.attention);
        data.areaSpawnCooldowns.computeIfPresent(attention.areaKey, (area, nextSpawn) -> Math.min(nextSpawn, latestNextSpawn));
        if (!updateStage(player, attention)) {
            answer(level, player, attention);
        }
        data.setDirty();
    }

    private static int stageFor(int attentionValue) {
        if (attentionValue >= ATTENTION_THRESHOLD) {
            return STAGE_SWARMING;
        }
        if (attentionValue >= HUNTING_LEVEL) {
            return STAGE_HUNTING;
        }
        return attentionValue >= STIRRING_LEVEL ? STAGE_STIRRING : STAGE_CALM;
    }

    private static int stageFloor(int stage) {
        return switch (stage) {
            case STAGE_SWARMING -> ATTENTION_THRESHOLD;
            case STAGE_HUNTING -> HUNTING_LEVEL;
            case STAGE_STIRRING -> STIRRING_LEVEL;
            default -> 0;
        };
    }

    private static boolean updateStage(ServerPlayer player, PlayerAttention attention) {
        int stage = Math.min(stageFor(attention.attention), STAGE_HUNTING);
        if (stage > attention.announcedStage) {
            attention.announcedStage = stage;
            if (stage == STAGE_HUNTING) {
                playHiveCue(player, AntarchySoundEvents.CAVARYN_HIVE_HUNT.get(), 1.0F);
            } else {
                playHiveCue(player, AntarchySoundEvents.CAVARYN_HIVE_STIR.get(), 1.0F);
            }
            return true;
        }
        while (attention.announcedStage > STAGE_CALM
                && attention.attention < stageFloor(attention.announcedStage) - STAGE_DROP_MARGIN) {
            attention.announcedStage--;
        }
        return false;
    }

    private static void answer(ServerLevel level, ServerPlayer player, PlayerAttention attention) {
        long gameTime = level.getGameTime();
        if (gameTime - attention.lastAnswerGameTime < ANSWER_COOLDOWN_TICKS) {
            return;
        }
        attention.lastAnswerGameTime = gameTime;
        float volume = Mth.lerp(attention.attention / (float) ATTENTION_THRESHOLD, 0.55F, 0.9F);
        sendHiveSound(player, AntarchySoundEvents.CAVARYN_HIVE_ANSWER.get(), volume, 0.9F + level.getRandom().nextFloat() * 0.2F);
    }

    private static void playHiveCue(ServerPlayer player, SoundEvent sound, float volume) {
        sendHiveSound(player, sound, volume, 1.0F);
    }

    private static void sendHiveSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.HOSTILE,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    private static int scaleActionAttention(ServerLevel level, int amount) {
        if (amount <= 0) {
            return 0;
        }
        float multiplier = switch (level.getDifficulty()) {
            case HARD -> 1.5F;
            case EASY -> 0.75F;
            default -> 1.0F;
        };
        return Math.max(1, Math.round(amount * multiplier));
    }

    private static void startEncounter(ServerLevel level, HordeData data, ServerPlayer seedPlayer) {
        Encounter existing = findNearbyEncounter(data, seedPlayer.blockPosition());
        if (existing != null) {
            return;
        }

        Encounter encounter = new Encounter();
        encounter.id = UUID.randomUUID();
        encounter.center = seedPlayer.blockPosition();
        encounter.phase = Phase.AWAKENING;
        encounter.startedAt = level.getGameTime();
        encounter.nextPulseTime = level.getGameTime() + AWAKENING_TICKS;
        encounter.nextSkirmishTime = level.getGameTime() + AWAKENING_SKIRMISH_INTERVAL;
        encounter.recoveryEndsAt = -1L;
        encounter.abandonedSince = -1L;
        encounter.herculesTimeoutAt = level.getGameTime() + AWAKENING_TICKS + PULSE_INTERVAL_TICKS * 4L + HERCULES_TIMEOUT_TICKS;
        for (ServerPlayer player : targetsFor(level, encounter)) {
            encounter.targets.add(player.getUUID());
        }
        if (encounter.targets.isEmpty()) {
            encounter.targets.add(seedPlayer.getUUID());
        }
        data.encounters.add(encounter);
        data.setDirty();
        for (ServerPlayer player : targetsFor(level, encounter)) {
            AntarchyAdvancementTriggers.hordePhaseChanged(player, "awakening");
            playHiveCue(player, AntarchySoundEvents.CAVARYN_HIVE_SWARM.get(), 1.0F);
            PlayerAttention attention = data.players.computeIfAbsent(player.getUUID(), ignored -> new PlayerAttention());
            attention.announcedStage = STAGE_SWARMING;
        }
    }

    private static List<TargetedSpawnChoice> buildTargetedSpawnList(ServerLevel level, Identifier horde, List<ServerPlayer> targets, int players, boolean highAttention) {
        Map<Identifier, List<ServerPlayer>> targetsByHorde = new HashMap<>();
        for (ServerPlayer target : targets) {
            Identifier targetHorde = hordeForPosition(level, target.blockPosition(), horde);
            targetsByHorde.computeIfAbsent(targetHorde, ignored -> new ArrayList<>()).add(target);
        }

        List<TargetedSpawnChoice> choices = new ArrayList<>();
        for (Map.Entry<Identifier, List<ServerPlayer>> entry : targetsByHorde.entrySet()) {
            List<ServerPlayer> groupTargets = entry.getValue();
            int groupPlayers = Math.max(1, Math.min(players, groupTargets.size()));
            List<CavarynHordeDefinitions.SpawnChoice> groupChoices = CavarynHordeDefinitions.get(level, entry.getKey())
                    .buildSpawnList(level, groupPlayers, highAttention, level.getRandom());
            for (CavarynHordeDefinitions.SpawnChoice choice : groupChoices) {
                ServerPlayer target = groupTargets.get(level.getRandom().nextInt(groupTargets.size()));
                choices.add(new TargetedSpawnChoice(choice, target));
            }
        }
        Collections.shuffle(choices);
        return choices;
    }

    private static boolean shouldWarnForTargets(ServerLevel level, Identifier horde, List<ServerPlayer> targets) {
        for (ServerPlayer target : targets) {
            if (CavarynHordeDefinitions.get(level, hordeForPosition(level, target.blockPosition(), horde)).shouldWarn()) {
                return true;
            }
        }
        return false;
    }

    private static void spawnAwakeningSkirmish(ServerLevel level, Encounter encounter, List<ServerPlayer> targets) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !mobSpawningEnabled(level)) {
            return;
        }
        int players = Math.max(1, targets.size());
        int capacity = Math.max(0, scaleSpawnCount(level, MAX_HORDE_MOBS_PER_ENCOUNTER) - encounter.hordeMobIds.size());
        if (capacity <= 0) {
            return;
        }

        List<TargetedSpawnChoice> choices = buildTargetedSpawnList(level, AWAKENING_HORDE, targets, players, false);
        int spawned = 0;
        for (TargetedSpawnChoice choice : choices) {
            if (spawned >= capacity) {
                break;
            }
            if (spawnDirectMob(level, encounter, choice.choice(), choice.target())) {
                spawned++;
            }
        }
    }

    private static void spawnPulse(ServerLevel level, Encounter encounter, List<ServerPlayer> targets) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !mobSpawningEnabled(level)) {
            return;
        }

        int players = Math.max(1, targets.size());
        int capacity = Math.max(0, scaleSpawnCount(level, MAX_HORDE_MOBS_PER_ENCOUNTER) - encounter.hordeMobIds.size());

        Identifier horde = hordeForWave(encounter.wave);
        if (shouldWarnForTargets(level, horde, targets)) {
            warnHercules(level, encounter.center, targets);
        }

        AntzillaEntity antzilla = FINAL_HORDE.equals(horde) ? AntzillaHordeVisit.roll(level, encounter.center) : null;
        if (antzilla != null) {
            encounter.herculesIds.add(antzilla.getUUID());
            encounter.herculesTimeoutAt = Math.max(encounter.herculesTimeoutAt, level.getGameTime() + AntzillaHordeVisit.timeoutTicks());
        }

        List<TargetedSpawnChoice> choices = buildTargetedSpawnList(level, horde, targets, players, false);
        int spawned = 0;
        for (TargetedSpawnChoice choice : choices) {
            boolean tracked = choice.choice().trackCompletion();
            if (tracked && antzilla != null || !tracked && spawned >= capacity) {
                continue;
            }
            int rounds = tracked ? TRACKED_SPAWN_ROUNDS : 1;
            for (int round = 0; round < rounds; round++) {
                if (spawnDirectMob(level, encounter, choice.choice(), choice.target())) {
                    spawned++;
                    break;
                }
            }
        }
    }

    private static boolean spawnDirectMob(ServerLevel level, @Nullable Encounter encounter, CavarynHordeDefinitions.SpawnChoice choice, ServerPlayer target) {
        if (!mobSpawningEnabled(level)) {
            return false;
        }
        EntityType<?> type = choice.type();
        BlockPos spawnPos = findSpawnPos(level, target, type, level.getRandom());
        if (spawnPos == null) {
            return false;
        }
        Entity entity = type.create(level, EntitySpawnReason.EVENT);
        if (!(entity instanceof Mob mob)) {
            return false;
        }
        mob.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.EVENT, null);
        extendFollowRange(mob);
        applyJerryStage(mob, choice.jerryStage(), level.getRandom());
        if (mob.canAttack(target)) {
            mob.setTarget(target);
        }
        if (!level.addFreshEntity(mob)) {
            return false;
        }
        if (encounter != null) {
            encounter.hordeMobIds.add(mob.getUUID());
        }
        if (choice.trackCompletion()) {
            if (encounter != null) {
                encounter.herculesIds.add(mob.getUUID());
            }
        }
        if (choice.heavyArrivalEffect()) {
            level.playSound(null, spawnPos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.65F);
            AntarchyNetwork.sendToPlayer(target, new HerculesBeetleImpactShakePayload(28));
        } else {
            level.playSound(null, spawnPos, BlockSounds.vanilla("block.gravel.break"), SoundSource.HOSTILE, 0.7F, 0.75F + level.getRandom().nextFloat() * 0.25F);
        }
        level.sendParticles(ParticleTypes.POOF, spawnPos.getX() + 0.5D, spawnPos.getY() + 0.2D, spawnPos.getZ() + 0.5D, 8, 0.4D, 0.2D, 0.4D, 0.03D);
        return true;
    }

    private static void extendFollowRange(Mob mob) {
        AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null && followRange.getBaseValue() < HORDE_FOLLOW_RANGE) {
            followRange.setBaseValue(HORDE_FOLLOW_RANGE);
        }
    }

    private static void applyJerryStage(Mob mob, String stageName, RandomSource random) {
        if (!(mob instanceof JerryEntity jerry) || stageName == null || stageName.isBlank()) {
            return;
        }

        JerryEntity.Stage stage = switch (stageName) {
            case "random" -> JerryEntity.Stage.values()[random.nextInt(JerryEntity.Stage.values().length)];
            case "random_young" -> random.nextBoolean() ? JerryEntity.Stage.INFANT : JerryEntity.Stage.MATURE;
            case "random_adult" -> random.nextBoolean() ? JerryEntity.Stage.ALPHA : JerryEntity.Stage.GAMMA;
            default -> JerryEntity.Stage.byName(stageName);
        };
        jerry.setStage(stage);
    }

    private static Identifier hordeForPosition(ServerLevel level, BlockPos pos, Identifier horde) {
        if (level.getBiome(pos).is(BIOWART_CAVES)) {
            return Identifier.fromNamespaceAndPath(horde.getNamespace(), "biowart_caves/" + horde.getPath());
        }
        if (level.getBiome(pos).is(CAVARYN_MOLEWORM_CAVES)) {
            return Identifier.fromNamespaceAndPath(horde.getNamespace(), "cavaryn_moleworm_caves/" + horde.getPath());
        }
        return horde;
    }

    private static int countNearbyDirectHordeMobs(ServerLevel level, BlockPos center, double radius) {
        AABB box = new AABB(center).inflate(radius);
        return level.getEntitiesOfClass(Mob.class, box, mob -> CavarynHordeDefinitions.isConfiguredHordeType(level, mob.getType())).size();
    }

    @Nullable
    private static BlockPos findSpawnPos(ServerLevel level, ServerPlayer target, EntityType<?> type, RandomSource random) {
        BlockPos origin = target.blockPosition();
        for (int attempt = 0; attempt < MAX_SPAWN_ATTEMPTS_PER_MOB; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = MIN_SPAWN_DISTANCE + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
            BlockPos base = origin.offset(Mth.floor(Math.cos(angle) * distance), random.nextInt(13) - 6, Mth.floor(Math.sin(angle) * distance));
            if (!level.hasChunkAt(base) || !isHordeBiome(level, base)) {
                continue;
            }
            BlockPos candidate = findFloor(level, base);
            if (candidate == null || !level.hasChunkAt(candidate) || !isHordeBiome(level, candidate)) {
                continue;
            }
            if (candidate.distSqr(target.blockPosition()) < MIN_SPAWN_DISTANCE * MIN_SPAWN_DISTANCE) {
                continue;
            }
            if (!level.noCollision(type.getSpawnAABB(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D))) {
                continue;
            }
            if (target.hasLineOfSight(new ItemEntity(level, candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D, ItemStack.EMPTY))) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    @Nullable
    private static BlockPos findFloor(ServerLevel level, BlockPos start) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        for (int dy = 0; dy <= 8; dy++) {
            cursor.set(start.getX(), start.getY() - dy, start.getZ());
            if (isValidFloorSpawn(level, cursor)) {
                return cursor.immutable();
            }
            cursor.set(start.getX(), start.getY() + dy, start.getZ());
            if (isValidFloorSpawn(level, cursor)) {
                return cursor.immutable();
            }
        }
        return null;
    }

    private static boolean isValidFloorSpawn(ServerLevel level, BlockPos pos) {
        if (pos.getY() >= level.getMaxY() + 1 - ROOF_BEDROCK_LAYERS) {
            return false;
        }
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.above());
    }

    private static int scaleSpawnCount(ServerLevel level, int baseCount) {
        if (baseCount <= 0 || level.getDifficulty() == Difficulty.PEACEFUL) {
            return 0;
        }
        float multiplier = switch (level.getDifficulty()) {
            case PEACEFUL -> 0.0F;
            case EASY -> 0.65F;
            case NORMAL -> 1.0F;
            case HARD -> 1.35F;
        };
        return Math.max(1, Mth.ceil(baseCount * multiplier));
    }

    private static Identifier hordeForWave(int wave) {
        return switch (wave) {
            case 0 -> WAVE_ONE_HORDE;
            case 1 -> WAVE_TWO_HORDE;
            case 2 -> WAVE_THREE_HORDE;
            default -> FINAL_HORDE;
        };
    }

    private static void warnHercules(ServerLevel level, BlockPos center, List<ServerPlayer> targets) {
        level.playSound(null, center, AntarchySoundEvents.HERCULES_BEETLE_CRY.get(), SoundSource.HOSTILE, 2.0F, 0.65F);
        for (ServerPlayer player : targets) {
            AntarchyNetwork.sendToPlayer(player, new HerculesBeetleImpactShakePayload(35));
        }
    }

    private static boolean hordesEnabled(ServerLevel level) {
        return level.getGameRules().get(AntarchyGameRules.RULE_DO_CAVARYN_HORDES);
    }

    private static boolean mobSpawningEnabled(ServerLevel level) {
        return level.getGameRules().get(GameRules.SPAWN_MOBS);
    }

    private static void clearDisabledState(ServerLevel level, HordeData data) {
        boolean dirty = false;
        if (!data.encounters.isEmpty()) {
            data.encounters.clear();
            dirty = true;
        }
        if (dirty || level.getGameTime() % PLAYER_CHECK_INTERVAL == 0L) {
            for (ServerPlayer player : level.players()) {
                AntarchyNetwork.sendToPlayer(player, new HordeIntensityPayload(0.0F));
            }
        }
        if (dirty) {
            data.setDirty();
        }
    }

    public static boolean isPlayerInActiveEncounter(ServerLevel level, ServerPlayer player) {
        HordeData data = get(level);
        Encounter encounter = findNearbyEncounter(data, player.blockPosition());
        return encounter != null && encounter.phase != Phase.RECOVERY;
    }

    @Nullable
    private static Encounter findNearbyEncounter(HordeData data, BlockPos pos) {
        for (Encounter encounter : data.encounters) {
            if (encounter.center.distSqr(pos) <= GROUP_RADIUS_BLOCKS * GROUP_RADIUS_BLOCKS) {
                return encounter;
            }
        }
        return null;
    }

    private static List<ServerPlayer> targetsFor(ServerLevel level, Encounter encounter) {
        List<ServerPlayer> targets = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!isValidHordeTarget(player) || !isHordeBiome(level, player.blockPosition())) {
                continue;
            }
            if (player.blockPosition().distSqr(encounter.center) <= GROUP_RADIUS_BLOCKS * GROUP_RADIUS_BLOCKS) {
                targets.add(player);
                encounter.targets.add(player.getUUID());
            }
        }
        return targets;
    }

    private static boolean isValidHordeTarget(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static BlockPos averageBlockPos(List<ServerPlayer> players) {
        int x = 0;
        int y = 0;
        int z = 0;
        for (ServerPlayer player : players) {
            x += player.blockPosition().getX();
            y += player.blockPosition().getY();
            z += player.blockPosition().getZ();
        }
        int count = Math.max(1, players.size());
        return new BlockPos(x / count, y / count, z / count);
    }

    private static void fadeAttentionNear(ServerLevel level, HordeData data, BlockPos center, int amount) {
        for (Map.Entry<UUID, PlayerAttention> entry : data.players.entrySet()) {
            PlayerAttention attention = entry.getValue();
            var player = level.getPlayerByUUID(entry.getKey());
            BlockPos pos = player != null ? player.blockPosition() : BlockPos.of(attention.areaKey);
            if (pos.distSqr(center) <= GROUP_RADIUS_BLOCKS * GROUP_RADIUS_BLOCKS) {
                attention.attention = Math.max(0, attention.attention - amount);
            }
        }
    }

    private static long areaKey(BlockPos pos) {
        return BlockPos.asLong(
                Math.floorDiv(pos.getX(), GROUP_RADIUS_BLOCKS) * GROUP_RADIUS_BLOCKS,
                Math.floorDiv(pos.getY(), GROUP_RADIUS_BLOCKS) * GROUP_RADIUS_BLOCKS,
                Math.floorDiv(pos.getZ(), GROUP_RADIUS_BLOCKS) * GROUP_RADIUS_BLOCKS
        );
    }

    private static boolean isEggOrNest(BlockState state) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath();
        return id.getNamespace().equals(Antarchy.MODID) && (path.contains("egg") || path.contains("nest"));
    }

    private static HordeData get(ServerLevel level) {
        return LegacySavedDataFiles.computeIfAbsent(level, HordeData.TYPE, DATA_ID);
    }

    private enum Phase {
        AWAKENING,
        SWARMING,
        HERCULES,
        RECOVERY
    }

    private record TargetedSpawnChoice(CavarynHordeDefinitions.SpawnChoice choice, ServerPlayer target) {
    }

    public static final class HordeData extends SavedData {
        private static final String PLAYERS_KEY = "Players";
        private static final String ENCOUNTERS_KEY = "Encounters";
        private static final String AREA_SPAWN_COOLDOWNS_KEY = "AreaSpawnCooldowns";

        private static final Codec<HordeData> CODEC = CompoundTag.CODEC.xmap(HordeData::load, HordeData::save);
        private static final SavedDataType<HordeData> TYPE = new SavedDataType<>(Antarchy.id(DATA_ID), HordeData::create, CODEC, null);

        private final Map<UUID, PlayerAttention> players = new HashMap<>();
        private final List<Encounter> encounters = new ArrayList<>();
        private final Map<Long, Long> areaSpawnCooldowns = new HashMap<>();
        private long quietUntil;

        static HordeData create() {
            return new HordeData();
        }

        static HordeData load(CompoundTag tag) {
            HordeData data = new HordeData();
            data.quietUntil = tag.getLongOr("QuietUntil", 0L);
            for (Tag rawEntry : tag.getListOrEmpty(PLAYERS_KEY)) {
                if (!(rawEntry instanceof CompoundTag entry)) {
                    continue;
                }
                data.players.put(entry.read("Player", UUIDUtil.CODEC).orElseThrow(), PlayerAttention.load(entry));
            }
            for (Tag rawEntry : tag.getListOrEmpty(ENCOUNTERS_KEY)) {
                if (!(rawEntry instanceof CompoundTag entry)) {
                    continue;
                }
                data.encounters.add(Encounter.load(entry));
            }
            for (Tag rawEntry : tag.getListOrEmpty(AREA_SPAWN_COOLDOWNS_KEY)) {
                if (!(rawEntry instanceof CompoundTag entry)) {
                    continue;
                }
                data.areaSpawnCooldowns.put(entry.getLongOr("Area", 0L), entry.getLongOr("NextSpawnTime", 0L));
            }
            return data;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            ListTag playerList = new ListTag();
            for (Map.Entry<UUID, PlayerAttention> entry : this.players.entrySet()) {
                CompoundTag playerTag = entry.getValue().save();
                playerTag.store("Player", UUIDUtil.CODEC, entry.getKey());
                playerList.add(playerTag);
            }
            tag.put(PLAYERS_KEY, playerList);

            ListTag encounterList = new ListTag();
            for (Encounter encounter : this.encounters) {
                encounterList.add(encounter.save());
            }
            tag.put(ENCOUNTERS_KEY, encounterList);

            ListTag areaCooldownList = new ListTag();
            for (Map.Entry<Long, Long> entry : this.areaSpawnCooldowns.entrySet()) {
                CompoundTag areaTag = new CompoundTag();
                areaTag.putLong("Area", entry.getKey());
                areaTag.putLong("NextSpawnTime", entry.getValue());
                areaCooldownList.add(areaTag);
            }
            tag.put(AREA_SPAWN_COOLDOWNS_KEY, areaCooldownList);
            tag.putLong("QuietUntil", this.quietUntil);
            return tag;
        }

        private void prune(ServerLevel level, long gameTime) {
            this.players.values().removeIf(attention -> attention.attention <= 0 && gameTime - attention.lastSeenGameTime > STALE_ATTENTION_PRUNE_TICKS);
            this.areaSpawnCooldowns.entrySet().removeIf(entry -> gameTime - entry.getValue() > STALE_ATTENTION_PRUNE_TICKS);
            for (Encounter encounter : this.encounters) {
                encounter.hordeMobIds.removeIf(uuid -> {
                    Entity entity = level.getEntity(uuid);
                    return entity == null || entity.isRemoved();
                });
            }
            this.setDirty();
        }
    }

    private static final class PlayerAttention {
        private int attention;
        private long areaKey;
        private long lastSeenGameTime;
        private long lastDisturbanceGameTime;
        private int announcedStage;
        private long lastAnswerGameTime;

        private void add(int amount) {
            this.attention = Math.clamp(this.attention + amount, 0, ATTENTION_THRESHOLD);
        }

        private void fade(int amount) {
            this.attention = Math.max(0, this.attention - amount);
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Attention", this.attention);
            tag.putLong("AreaKey", this.areaKey);
            tag.putLong("LastSeenGameTime", this.lastSeenGameTime);
            tag.putLong("LastDisturbanceGameTime", this.lastDisturbanceGameTime);
            tag.putInt("AnnouncedStage", this.announcedStage);
            return tag;
        }

        private static PlayerAttention load(CompoundTag tag) {
            PlayerAttention attention = new PlayerAttention();
            attention.attention = tag.getIntOr("Attention", 0);
            attention.areaKey = tag.getLongOr("AreaKey", 0L);
            attention.lastSeenGameTime = tag.getLongOr("LastSeenGameTime", 0L);
            attention.lastDisturbanceGameTime = tag.getLongOr("LastDisturbanceGameTime", 0L);
            attention.announcedStage = tag.getIntOr("AnnouncedStage", 0);
            return attention;
        }
    }

    private static final class Encounter {
        private UUID id = UUID.randomUUID();
        private Phase phase = Phase.AWAKENING;
        private BlockPos center = BlockPos.ZERO;
        private int wave;
        private long startedAt;
        private long nextPulseTime;
        private long recoveryEndsAt;
        private long abandonedSince;
        private long herculesTimeoutAt;
        private long nextSkirmishTime;
        private final Set<UUID> targets = new HashSet<>();
        private final Set<UUID> hordeMobIds = new HashSet<>();
        private final Set<UUID> herculesIds = new HashSet<>();
        private final Set<UUID> herculesLeft = new HashSet<>();
        private final Map<UUID, Long> herculesLastSeen = new HashMap<>();

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.store("Id", UUIDUtil.CODEC, this.id);
            tag.putString("Phase", this.phase.name());
            tag.putLong("Center", this.center.asLong());
            tag.putInt("Wave", this.wave);
            tag.putLong("StartedAt", this.startedAt);
            tag.putLong("NextPulseTime", this.nextPulseTime);
            tag.putLong("RecoveryEndsAt", this.recoveryEndsAt);
            tag.putLong("AbandonedSince", this.abandonedSince);
            tag.putLong("HerculesTimeoutAt", this.herculesTimeoutAt);
            tag.putLong("NextSkirmishTime", this.nextSkirmishTime);
            tag.put("Targets", uuidList(this.targets));
            tag.put("HordeMobs", uuidList(this.hordeMobIds));
            tag.put("Hercules", uuidList(this.herculesIds));
            tag.put("HerculesLeft", uuidList(this.herculesLeft));
            ListTag lastSeen = new ListTag();
            this.herculesLastSeen.forEach((uuid, pos) -> {
                CompoundTag entry = new CompoundTag();
                entry.store("Id", UUIDUtil.CODEC, uuid);
                entry.putLong("Pos", pos);
                lastSeen.add(entry);
            });
            tag.put("HerculesLastSeen", lastSeen);
            return tag;
        }

        private static Encounter load(CompoundTag tag) {
            Encounter encounter = new Encounter();
            encounter.id = tag.read("Id", UUIDUtil.CODEC).orElseThrow();
            encounter.phase = Phase.valueOf(tag.getStringOr("Phase", ""));
            encounter.center = BlockPos.of(tag.getLongOr("Center", 0L));
            encounter.wave = tag.getIntOr("Wave", 0);
            encounter.startedAt = tag.getLongOr("StartedAt", 0L);
            encounter.nextPulseTime = tag.getLongOr("NextPulseTime", 0L);
            encounter.recoveryEndsAt = tag.getLongOr("RecoveryEndsAt", 0L);
            encounter.abandonedSince = tag.getLongOr("AbandonedSince", 0L);
            encounter.herculesTimeoutAt = tag.getLongOr("HerculesTimeoutAt", 0L);
            encounter.nextSkirmishTime = tag.getLongOr("NextSkirmishTime", 0L);
            readUuidList(tag.getListOrEmpty("Targets"), encounter.targets);
            readUuidList(tag.getListOrEmpty("HordeMobs"), encounter.hordeMobIds);
            readUuidList(tag.getListOrEmpty("Hercules"), encounter.herculesIds);
            readUuidList(tag.getListOrEmpty("HerculesLeft"), encounter.herculesLeft);
            for (Tag rawEntry : tag.getListOrEmpty("HerculesLastSeen")) {
                CompoundTag entry = (CompoundTag) rawEntry;
                encounter.herculesLastSeen.put(entry.read("Id", UUIDUtil.CODEC).orElseThrow(), entry.getLongOr("Pos", 0L));
            }
            return encounter;
        }

        private static ListTag uuidList(Set<UUID> uuids) {
            ListTag list = new ListTag();
            for (UUID uuid : uuids) {
                CompoundTag tag = new CompoundTag();
                tag.store("Id", UUIDUtil.CODEC, uuid);
                list.add(tag);
            }
            return list;
        }

        private static void readUuidList(ListTag list, Set<UUID> uuids) {
            for (Tag rawEntry : list) {
                uuids.add(((CompoundTag) rawEntry).read("Id", UUIDUtil.CODEC).orElseThrow());
            }
        }
    }
}
