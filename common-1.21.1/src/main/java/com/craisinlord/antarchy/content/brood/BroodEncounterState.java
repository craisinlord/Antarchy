package com.craisinlord.antarchy.content.brood;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class BroodEncounterState {
    public enum Phase {
        SEALED, WAKING, DEFENDERS, RUPTURING, FINISHER, CLEARED, EXTRACTED, COOLDOWN
    }

    private final UUID id;
    private Phase phase = Phase.SEALED;
    private final Map<UUID, Integer> required = new HashMap<>();
    private final Set<Integer> defeated = new HashSet<>();
    private final Set<UUID> bonus = new HashSet<>();
    private final Set<UUID> fighters = new HashSet<>();
    public static final int EXTRA_SLOT_BASE = 129;
    private int extra;
    private long cooldownUntil;
    private int group;
    private int foodConsumed;
    private int alarmBirths;
    private int foodBirths;
    private int pendingBonus;
    private int pendingAlarm;
    private int groupPressure;
    private net.minecraft.resources.ResourceLocation queuedType;
    private net.minecraft.core.BlockPos queuedPosition;
    private int queuedSlot;
    private long lastAlarm = -1000;
    private net.minecraft.core.BlockPos reportedAntenna;
    private boolean rewardClaimed;
    private long abandonedSince = -1;
    private long nextBirth;

    public BroodEncounterState() {
        this(UUID.randomUUID());
    }

    private BroodEncounterState(UUID id) {
        this.id = id;
    }

    public UUID id() { return id; }
    public Phase phase() { return phase; }
    public void phase(Phase phase) { this.phase = phase; }
    public int group() { return group; }
    public void group(int group) { this.group = group; }
    public int foodConsumed() { return foodConsumed; }
    public int alarmBirths() { return alarmBirths; }
    public int pendingBonus() { return pendingBonus; }
    public int pendingAlarm() { return pendingAlarm; }
    public int groupPressure() { return groupPressure; }
    public net.minecraft.resources.ResourceLocation queuedType() { return queuedType; }
    public net.minecraft.core.BlockPos queuedPosition() { return queuedPosition; }
    public int queuedSlot() { return queuedSlot; }
    public void queueBirth(net.minecraft.resources.ResourceLocation type, int slot, net.minecraft.core.BlockPos pos, long when) {
        queuedType = type;
        queuedSlot = slot;
        queuedPosition = pos.immutable();
        nextBirth = when;
    }
    public void clearBirth() { queuedType = null; queuedPosition = null; }
    public void groupPressure(int pressure) { groupPressure = Math.clamp(pressure, 0, 100); }
    public void cancelAlarm() {
        if (pendingAlarm > 0 && queuedSlot < 0) {
            clearBirth();
        }
        pendingBonus = Math.max(0, pendingBonus - pendingAlarm);
        pendingAlarm = 0;
    }
    public long lastAlarm() { return lastAlarm; }
    public net.minecraft.core.BlockPos reportedAntenna() { return reportedAntenna; }
    public void reportedAntenna(net.minecraft.core.BlockPos pos) { reportedAntenna = pos.immutable(); }
    public void lastAlarm(long time) { lastAlarm = time; }
    public void deliveredBonus() {
        pendingBonus = Math.max(0, pendingBonus - 1);
        pendingAlarm = Math.max(0, pendingAlarm - 1);
    }
    public void armFoodBirth() {
        if (foodBirths < foodConsumed / 2) {
            foodBirths++;
            pendingBonus++;
        }
    }
    public int extra() { return extra; }
    public void extra(int extra) { this.extra = Math.clamp(extra, 0, 7); }
    public static int extraSlot(int group, int index) { return EXTRA_SLOT_BASE + group * 8 + index; }
    public long cooldownUntil() { return cooldownUntil; }
    public void cooldownUntil(long time) { cooldownUntil = time; }
    public Set<UUID> fighters() { return Set.copyOf(fighters); }
    public boolean addFighter(UUID player) { return fighters.add(player); }
    public long abandonedSince() { return abandonedSince; }
    public void abandonedSince(long time) { abandonedSince = time; }
    public long nextBirth() { return nextBirth; }
    public void nextBirth(long time) { nextBirth = time; }
    public Map<UUID, Integer> required() { return Map.copyOf(required); }
    public Set<UUID> bonus() { return Set.copyOf(bonus); }
    public int aliveCount() { return required.size() + bonus.size(); }
    public boolean hasRequiredSlot(int slot) { return required.containsValue(slot); }
    public int defeatedCount() { return defeated.size(); }
    public boolean defeated(int slot) { return defeated.contains(slot); }

    public boolean trackRequired(UUID entity, int slot) {
        if (slot < 0 || defeated.contains(slot) || required.containsValue(slot)) {
            return false;
        }
        return required.putIfAbsent(entity, slot) == null;
    }

    public boolean recordDeath(UUID entity) {
        Integer slot = required.remove(entity);
        bonus.remove(entity);
        return slot != null && defeated.add(slot);
    }

    public void forgetMissing(UUID entity) {
        required.remove(entity);
        bonus.remove(entity);
    }

    public void trackBonus(UUID entity) { bonus.add(entity); }

    public boolean consumeFood() {
        if (foodConsumed >= 4 || phase != Phase.DEFENDERS) {
            return false;
        }
        foodConsumed++;
        return true;
    }

    public boolean claimAlarmBirth() {
        if (alarmBirths >= 2 || phase != Phase.DEFENDERS) {
            return false;
        }
        alarmBirths++;
        pendingBonus++;
        pendingAlarm++;
        return true;
    }

    public boolean claimReward() {
        if (rewardClaimed || phase != Phase.CLEARED) {
            return false;
        }
        rewardClaimed = true;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Phase", phase.name());
        tag.putInt("Group", group);
        tag.putInt("FoodConsumed", foodConsumed);
        tag.putInt("AlarmBirths", alarmBirths);
        tag.putInt("FoodBirths", foodBirths);
        tag.putInt("PendingBonus", pendingBonus);
        tag.putInt("PendingAlarm", pendingAlarm);
        tag.putInt("GroupPressure", groupPressure);
        if (queuedType != null && queuedPosition != null) {
            tag.putString("QueuedType", queuedType.toString());
            tag.putLong("QueuedPosition", queuedPosition.asLong());
            tag.putInt("QueuedSlot", queuedSlot);
        }
        tag.putLong("LastAlarm", lastAlarm);
        if (reportedAntenna != null) {
            tag.putLong("ReportedAntenna", reportedAntenna.asLong());
        }
        tag.putBoolean("RewardClaimed", rewardClaimed);
        tag.putLong("AbandonedSince", abandonedSince);
        tag.putLong("NextBirth", nextBirth);
        tag.putInt("Extra", extra);
        tag.putLong("CooldownUntil", cooldownUntil);
        tag.putIntArray("Defeated", defeated.stream().mapToInt(Integer::intValue).sorted().toArray());
        ListTag owned = new ListTag();
        required.forEach((entity, slot) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Entity", entity);
            entry.putInt("Slot", slot);
            owned.add(entry);
        });
        tag.put("Required", owned);
        ListTag extras = new ListTag();
        bonus.forEach(entity -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Entity", entity);
            extras.add(entry);
        });
        tag.put("Bonus", extras);
        ListTag fought = new ListTag();
        fighters.forEach(entity -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Entity", entity);
            fought.add(entry);
        });
        tag.put("Fighters", fought);
        return tag;
    }

    public static BroodEncounterState load(CompoundTag tag) {
        BroodEncounterState state = new BroodEncounterState(tag.getUUID("Id"));
        state.phase = Phase.valueOf(tag.getString("Phase"));
        state.group = Math.max(0, tag.getInt("Group"));
        state.foodConsumed = Math.clamp(tag.getInt("FoodConsumed"), 0, 4);
        state.alarmBirths = Math.clamp(tag.getInt("AlarmBirths"), 0, 2);
        state.foodBirths = Math.clamp(tag.getInt("FoodBirths"), 0, 2);
        state.pendingBonus = Math.clamp(tag.getInt("PendingBonus"), 0, 4);
        state.pendingAlarm = Math.clamp(tag.getInt("PendingAlarm"), 0, Math.min(2, state.pendingBonus));
        state.groupPressure = Math.clamp(tag.getInt("GroupPressure"), 0, 100);
        if (tag.contains("QueuedType")) {
            state.queuedType = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("QueuedType"));
            state.queuedPosition = net.minecraft.core.BlockPos.of(tag.getLong("QueuedPosition"));
            state.queuedSlot = tag.getInt("QueuedSlot");
        }
        state.reportedAntenna = tag.contains("ReportedAntenna") ? net.minecraft.core.BlockPos.of(tag.getLong("ReportedAntenna")) : null;
        state.lastAlarm = tag.contains("LastAlarm") ? tag.getLong("LastAlarm") : -1000;
        state.rewardClaimed = tag.getBoolean("RewardClaimed");
        state.abandonedSince = tag.contains("AbandonedSince") ? tag.getLong("AbandonedSince") : -1;
        state.nextBirth = tag.getLong("NextBirth");
        for (int slot : tag.getIntArray("Defeated")) {
            if (slot >= 0 && slot < EXTRA_SLOT_BASE + 64) {
                state.defeated.add(slot);
            }
        }
        ListTag owned = tag.getList("Required", Tag.TAG_COMPOUND);
        for (int i = 0; i < owned.size(); i++) {
            CompoundTag entry = owned.getCompound(i);
            state.trackRequired(entry.getUUID("Entity"), entry.getInt("Slot"));
        }
        ListTag extras = tag.getList("Bonus", Tag.TAG_COMPOUND);
        for (int i = 0; i < extras.size(); i++) {
            state.bonus.add(extras.getCompound(i).getUUID("Entity"));
        }
        state.extra(tag.getInt("Extra"));
        state.cooldownUntil = tag.getLong("CooldownUntil");
        ListTag fought = tag.getList("Fighters", Tag.TAG_COMPOUND);
        for (int i = 0; i < fought.size(); i++) {
            state.fighters.add(fought.getCompound(i).getUUID("Entity"));
        }
        return state;
    }
}
