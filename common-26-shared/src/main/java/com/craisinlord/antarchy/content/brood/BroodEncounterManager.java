package com.craisinlord.antarchy.content.brood;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;

public final class BroodEncounterManager extends SavedData {
    private static final com.mojang.serialization.Codec<BroodEncounterManager> CODEC = CompoundTag.CODEC.xmap(BroodEncounterManager::load, BroodEncounterManager::save);
    private static final net.minecraft.world.level.saveddata.SavedDataType<BroodEncounterManager> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(com.craisinlord.antarchy.Antarchy.id("antarchy_brood_encounters"), BroodEncounterManager::new, CODEC, null);
    private final Map<UUID, Long> relief = new HashMap<>();
    private final Map<BlockPos, BroodEncounterController> loaded = new HashMap<>();
    private final Map<BlockPos, BroodEncounterController> antennaLinks = new HashMap<>();
    private final Map<BlockPos, net.minecraft.world.level.block.Rotation> orientations = new HashMap<>();

    public void relief(UUID player, long until) {
        relief.merge(player, until, Math::max);
        setDirty();
    }

    public boolean suppresses(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        if (relief.getOrDefault(player.getUUID(), 0L) > level.getGameTime()) {
            return true;
        }
        return loaded.values().stream().anyMatch(controller -> valid(level, controller) && controller.active()
                && controller.worldBounds().contains(player.position()));
    }

    public boolean canWake(ServerLevel level, BroodEncounterController candidate) {
        for (var player : level.players()) {
            if (candidate.worldBounds().contains(player.position())
                    && com.craisinlord.antarchy.content.horde.CavarynHordeManager.isPlayerInActiveEncounter(level, player)) {
                return false;
            }
        }
        return loaded.values().stream().noneMatch(other -> other != candidate && valid(level, other) && other.active()
                && other.worldBounds().intersects(candidate.worldBounds()));
    }

    private static boolean valid(ServerLevel level, BroodEncounterController controller) {
        return level.hasChunkAt(controller.position())
                && level.getBlockEntity(controller.position()) instanceof com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity entity
                && entity.encounter() == controller;
    }

    public void register(BlockPos pos, BroodEncounterController controller) {
        if (loaded.get(pos) == controller && orientations.get(pos) == controller.rotation()) {
            return;
        }
        unregister(pos);
        loaded.put(pos.immutable(), controller);
        orientations.put(pos.immutable(), controller.rotation());
        controller.profile().antennae().forEach(offset -> antennaLinks.put(controller.worldPosition(offset), controller));
    }

    public void unregister(BlockPos pos) {
        var previous = loaded.remove(pos);
        orientations.remove(pos);
        if (previous != null) {
            antennaLinks.values().removeIf(controller -> controller == previous);
        }
    }

    public enum Report { UNLINKED, COOLDOWN, ACCEPTED }

    private static final int HEARING_RANGE = 8;

    public Report report(ServerLevel level, BlockPos antenna) {
        var controller = antennaLinks.get(antenna);
        if (controller != null && !valid(level, controller)) {
            unregister(controller.position());
            controller = null;
        }
        if (controller != null) {
            return controller.report(level, antenna) ? Report.ACCEPTED : Report.COOLDOWN;
        }
        var womb = nearestListeningWomb(level, antenna);
        if (womb == null) {
            return Report.UNLINKED;
        }
        if (womb.encounter() != null) {
            return womb.encounter().report(level, antenna) ? Report.ACCEPTED : Report.COOLDOWN;
        }
        return womb.hear(level, antenna) ? Report.ACCEPTED : Report.COOLDOWN;
    }

    private static com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity nearestListeningWomb(ServerLevel level, BlockPos antenna) {
        com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity best = null;
        double bestDistance = HEARING_RANGE * HEARING_RANGE + 1;
        for (int chunkX = (antenna.getX() - HEARING_RANGE) >> 4; chunkX <= (antenna.getX() + HEARING_RANGE) >> 4; chunkX++) {
            for (int chunkZ = (antenna.getZ() - HEARING_RANGE) >> 4; chunkZ <= (antenna.getZ() + HEARING_RANGE) >> 4; chunkZ++) {
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (var entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity womb) || !womb.listening()) {
                        continue;
                    }
                    double distance = womb.getBlockPos().distSqr(antenna);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = womb;
                    }
                }
            }
        }
        return best;
    }

    private final Map<UUID, Burst> bursts = new HashMap<>();
    private final Map<UUID, Ownership> entities = new HashMap<>();
    private final java.util.Set<UUID> retired = new java.util.HashSet<>();
    private final java.util.ArrayDeque<UUID> retirementQueue = new java.util.ArrayDeque<>();

    public static BroodEncounterManager get(ServerLevel level) {
        return com.craisinlord.antarchy.content.util.LegacySavedDataFiles.computeIfAbsent(level, TYPE, "antarchy_brood_encounters");
    }

    public void track(UUID entity, UUID encounter, BlockPos womb, BlockPos lastPosition) {
        entities.put(entity, new Ownership(encounter, womb.immutable(), lastPosition.immutable(), false));
        setDirty();
    }

    public void rupture(UUID encounter, BlockPos pos, BroodEncounterProfile profile) {
        bursts.putIfAbsent(encounter, new Burst(pos.immutable(), profile, 3));
        setDirty();
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        BroodEncounterManager manager = get(level);
        int retirementBudget = Math.min(32, manager.retirementQueue.size());
        for (int i = 0; i < retirementBudget; i++) {
            UUID id = manager.retirementQueue.removeFirst();
            boolean found = false;
            for (ServerLevel dimension : level.getServer().getAllLevels()) {
                var entity = dimension.getEntity(id);
                if (entity != null) {
                    entity.discard();
                    manager.retired.remove(id);
                    manager.setDirty();
                    found = true;
                    break;
                }
            }
            if (!found) {
                manager.retirementQueue.addLast(id);
            }
        }
        for (var controller : java.util.List.copyOf(manager.loaded.values())) {
            if (!valid(level, controller)) {
                manager.unregister(controller.position());
            }
        }
        manager.relief.values().removeIf(until -> until <= level.getGameTime());
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS)) {
            return;
        }
        for (UUID id : java.util.List.copyOf(manager.bursts.keySet())) {
            Burst burst = manager.bursts.get(id);
            if (!level.hasChunkAt(burst.pos)) {
                continue;
            }
            long living = manager.entities.entrySet().stream().filter(entry -> entry.getValue().encounter.equals(id)
                    && !entry.getValue().dead).count();
            if (living >= 8) {
                continue;
            }
            var group = burst.profile.groups().getFirst();
            var type = group.get(level.getRandom().nextInt(group.size()));
            var entity = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(type)
                    .map(value -> value.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD)).orElse(null);
            if (!(entity instanceof net.minecraft.world.entity.Mob mob)) {
                continue;
            }
            boolean placed = false;
            for (int attempt = 0; attempt < 18; attempt++) {
                BlockPos at = burst.pos.offset(level.getRandom().nextInt(9) - 4, 0, level.getRandom().nextInt(9) - 4);
                if (!level.hasChunkAt(at)) {
                    continue;
                }
                mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
                if (!level.noCollision(mob) || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
                    continue;
                }
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED, null);
                mob.setPersistenceRequired();
                var target = level.getNearestPlayer(mob, 32);
                if (target != null && !target.isCreative() && !target.isSpectator()) {
                    mob.setTarget(target);
                }
                if (level.addFreshEntity(mob)) {
                    manager.track(mob.getUUID(), id, burst.pos, at);
                    placed = true;
                    break;
                }
            }
            if (placed) {
                if (burst.remaining <= 1) {
                    manager.bursts.remove(id);
                    manager.entities.values().removeIf(owner -> owner.encounter.equals(id));
                } else {
                    manager.bursts.put(id, new Burst(burst.pos, burst.profile, burst.remaining - 1));
                }
                manager.setDirty();
            }
        }
    }

    public boolean confirmedDead(UUID entity, UUID encounter) {
        Ownership owner = entities.get(entity);
        return owner != null && owner.encounter.equals(encounter) && owner.dead;
    }

    public void retire(UUID entity) {
        entities.remove(entity);
        if (retired.add(entity)) {
            retirementQueue.addLast(entity);
        }
        setDirty();
    }

    public void forget(UUID entity) {
        if (entities.remove(entity) != null) {
            setDirty();
        }
    }

    public static void recordDeath(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isDeadOrDying()) {
            return;
        }
        BroodEncounterManager manager = get(level);
        Ownership owner = manager.entities.get(entity.getUUID());
        if (owner != null) {
            manager.entities.put(entity.getUUID(), new Ownership(owner.encounter, owner.womb,
                    entity.blockPosition(), true));
            manager.setDirty();
        }
    }

    private static BroodEncounterManager load(CompoundTag tag) {
        BroodEncounterManager manager = new BroodEncounterManager();
        ListTag retiredTags = tag.getListOrEmpty("Retired");
        for (int i = 0; i < retiredTags.size(); i++) {
            retiredTags.getCompound(i).orElseThrow().read("Entity", net.minecraft.core.UUIDUtil.CODEC)
                    .ifPresent(manager.retired::add);
        }
        ListTag list = tag.getListOrEmpty("Entities");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i).orElseThrow();
            manager.entities.put(entry.read("Entity", net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), new Ownership(entry.read("Encounter", net.minecraft.core.UUIDUtil.CODEC).orElseThrow(),
                    BlockPos.of(entry.getLongOr("Womb", 0L)), BlockPos.of(entry.getLongOr("LastPosition", 0L)), entry.getBooleanOr("Dead", false)));
        }
        ListTag pending = tag.getListOrEmpty("Bursts");
        for (int i = 0; i < pending.size(); i++) {
            CompoundTag entry = pending.getCompound(i).orElseThrow();
            manager.bursts.put(entry.read("Encounter", net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), new Burst(BlockPos.of(entry.getLongOr("Position", 0L)),
                    BroodEncounterProfile.load(entry.getCompound("Profile").orElseThrow()), Math.clamp(entry.getIntOr("Remaining", 0), 1, 3)));
        }
        ListTag reliefTags = tag.getListOrEmpty("Relief");
        for (int i = 0; i < reliefTags.size(); i++) {
            CompoundTag entry = reliefTags.getCompound(i).orElseThrow();
            manager.relief.put(entry.read("Player", net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), entry.getLongOr("Until", 0L));
        }
        manager.retirementQueue.addAll(manager.retired);
        return manager;
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag retiredTags = new ListTag();
        retired.forEach(id -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Entity", net.minecraft.core.UUIDUtil.CODEC, id);
            retiredTags.add(entry);
        });
        tag.put("Retired", retiredTags);
        ListTag list = new ListTag();
        entities.forEach((id, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Entity", net.minecraft.core.UUIDUtil.CODEC, id);
            entry.store("Encounter", net.minecraft.core.UUIDUtil.CODEC, owner.encounter);
            entry.putLong("Womb", owner.womb.asLong());
            entry.putLong("LastPosition", owner.lastPosition.asLong());
            entry.putBoolean("Dead", owner.dead);
            list.add(entry);
        });
        tag.put("Entities", list);
        ListTag reliefTags = new ListTag();
        relief.forEach((player, until) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Player", net.minecraft.core.UUIDUtil.CODEC, player);
            entry.putLong("Until", until);
            reliefTags.add(entry);
        });
        tag.put("Relief", reliefTags);
        ListTag pending = new ListTag();
        bursts.forEach((id, burst) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Encounter", net.minecraft.core.UUIDUtil.CODEC, id);
            entry.putLong("Position", burst.pos.asLong());
            entry.put("Profile", burst.profile.save());
            entry.putInt("Remaining", burst.remaining);
            pending.add(entry);
        });
        tag.put("Bursts", pending);
        return tag;
    }

    private record Burst(BlockPos pos, BroodEncounterProfile profile, int remaining) {}

    private record Ownership(UUID encounter, BlockPos womb, BlockPos lastPosition, boolean dead) {}
}
