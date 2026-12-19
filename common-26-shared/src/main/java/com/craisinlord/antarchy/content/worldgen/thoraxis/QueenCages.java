package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class QueenCages extends SavedData {
    private static final String ID = "antarchy_queen_cages";
    private static final Codec<QueenCages> CODEC = CompoundTag.CODEC.xmap(QueenCages::load, data -> data.save(new CompoundTag()));
    private static final SavedDataType<QueenCages> TYPE = new SavedDataType<>(Antarchy.id(ID), QueenCages::new, CODEC, null);
    private static final int CELL_BITS = 7;
    private final List<QueenCageLayout> known = new ArrayList<>();
    private final List<QueenCageLayout> knownView = Collections.unmodifiableList(this.known);
    private final Map<Long, List<QueenCageLayout>> cells = new HashMap<>();
    private final Map<Long, List<LivingEntity>> guests = new HashMap<>();
    private final Map<Long, QueenCagePlates> plateManagers = new HashMap<>();
    private final Map<ServerPlayer, List<Integer>> sent = new HashMap<>();
    private final Map<Long, Set<Integer>> broken = new HashMap<>();
    private final Map<Long, Integer> entranceTiles = new HashMap<>();
    private final Set<Long> opened = new HashSet<>();
    private final Set<Long> unsealed = new HashSet<>();
    private final Set<Long> fighting = new HashSet<>();

    public static QueenCages get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public List<QueenCageLayout> known() {
        return this.knownView;
    }

    List<QueenCageLayout> around(double x, double z) {
        return this.cells.getOrDefault(cell(Mth.floor(x) >> CELL_BITS, Mth.floor(z) >> CELL_BITS), List.of());
    }

    private static long cell(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private void index(QueenCageLayout cage) {
        this.known.add(cage);
        int toX = Mth.floor(cage.centerX() + QueenCageLayout.CAGE_HALF) >> CELL_BITS;
        int toZ = Mth.floor(cage.centerZ() + QueenCageLayout.CAGE_HALF) >> CELL_BITS;
        for (int x = Mth.floor(cage.centerX() - QueenCageLayout.CAGE_HALF) >> CELL_BITS; x <= toX; x++) {
            for (int z = Mth.floor(cage.centerZ() - QueenCageLayout.CAGE_HALF) >> CELL_BITS; z <= toZ; z++) {
                this.cells.computeIfAbsent(cell(x, z), ignored -> new ArrayList<>(1)).add(cage);
            }
        }
    }

    Map<Long, List<LivingEntity>> guests() {
        return this.guests;
    }

    Map<Long, QueenCagePlates> plateManagers() {
        return this.plateManagers;
    }

    Map<ServerPlayer, List<Integer>> sent() {
        return this.sent;
    }

    public void remember(QueenCageLayout cage) {
        for (QueenCageLayout existing : this.known) {
            if (existing.id() == cage.id()) {
                return;
            }
        }
        this.index(cage);
        this.setDirty();
    }

    public int entranceTiles(long id) {
        return this.entranceTiles.getOrDefault(id, -1);
    }

    public void setEntranceTiles(long id, int pending) {
        if (!Integer.valueOf(pending).equals(this.entranceTiles.put(id, pending))) {
            this.setDirty();
        }
    }

    public void resetEntrance(long id) {
        if (this.entranceTiles.remove(id) != null) {
            this.setDirty();
        }
    }

    public boolean isOpened(long id) {
        return this.opened.contains(id);
    }

    public void setOpened(long id, boolean open) {
        if (open ? this.opened.add(id) : this.opened.remove(id)) {
            this.setDirty();
        }
    }

    boolean isUnsealed(long id) {
        return this.unsealed.contains(id);
    }

    void setUnsealed(long id, boolean open) {
        if (open ? this.unsealed.add(id) : this.unsealed.remove(id)) {
            this.setDirty();
        }
    }

    boolean isActive(long id) {
        return !this.opened.contains(id) || this.fighting.contains(id);
    }

    void setFighting(long id, boolean busy) {
        if (busy) {
            this.fighting.add(id);
        } else {
            this.fighting.remove(id);
        }
    }

    public boolean isBroken(QueenCageLayout cage, int plate) {
        Set<Integer> plates = this.broken.get(cage.id());
        return plates != null && plates.contains(plate);
    }

    public void breakPlate(QueenCageLayout cage, int plate) {
        if (this.broken.computeIfAbsent(cage.id(), ignored -> new HashSet<>()).add(plate)) {
            this.setDirty();
        }
    }

    public void turnOver(QueenCageLayout cage, int middle) {
        Set<Integer> plates = this.broken.get(cage.id());
        if (plates == null || plates.isEmpty()) {
            return;
        }
        List<Integer> block = QueenCageLayout.block(middle);
        Set<Integer> turned = new HashSet<>();
        for (int plate : plates) {
            turned.add(block.contains(plate) ? QueenCageLayout.turnedOver(plate, middle) : plate);
        }
        if (!turned.equals(plates)) {
            this.broken.put(cage.id(), turned);
            this.setDirty();
        }
    }

    public static QueenCages load(CompoundTag tag) {
        QueenCages cages = new QueenCages();
        for (Tag entry : tag.getListOrEmpty("Known")) {
            CompoundTag cage = (CompoundTag) entry;
            cages.index(new QueenCageLayout(cage.getLongOr("Id", 0L), cage.getIntOr("X", 0), cage.getIntOr("Z", 0)));
        }
        for (Tag entry : tag.getListOrEmpty("Broken")) {
            CompoundTag cage = (CompoundTag) entry;
            Set<Integer> plates = new HashSet<>();
            for (int plate : cage.getIntArray("Plates").orElseGet(() -> new int[0])) {
                plates.add(plate);
            }
            cages.broken.put(cage.getLongOr("Id", 0L), plates);
        }
        for (Tag entry : tag.getListOrEmpty("Entrances")) {
            CompoundTag entrance = (CompoundTag) entry;
            cages.entranceTiles.put(entrance.getLongOr("Id", 0L), entrance.getIntOr("Tiles", 0));
        }
        for (long id : tag.getLongArray("Opened").orElseGet(() -> new long[0])) {
            cages.opened.add(id);
        }
        for (long id : tag.getLongArray("Unsealed").orElseGet(() -> new long[0])) {
            cages.unsealed.add(id);
        }
        return cages;
    }

    private CompoundTag save(CompoundTag tag) {
        ListTag known = new ListTag();
        for (QueenCageLayout cage : this.known) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Id", cage.id());
            entry.putInt("X", cage.centerX());
            entry.putInt("Z", cage.centerZ());
            known.add(entry);
        }
        tag.put("Known", known);
        ListTag broken = new ListTag();
        for (Map.Entry<Long, Set<Integer>> cage : this.broken.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Id", cage.getKey());
            entry.putIntArray("Plates", cage.getValue().stream().mapToInt(Integer::intValue).toArray());
            broken.add(entry);
        }
        tag.put("Broken", broken);
        ListTag entrances = new ListTag();
        this.entranceTiles.forEach((id, tiles) -> {
            CompoundTag entrance = new CompoundTag();
            entrance.putLong("Id", id);
            entrance.putInt("Tiles", tiles);
            entrances.add(entrance);
        });
        tag.put("Entrances", entrances);
        tag.putLongArray("Opened", this.opened.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("Unsealed", this.unsealed.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
}
