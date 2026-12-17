package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.Antarchy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;

public record BroodEncounterProfile(Identifier id, List<List<Identifier>> groups,
        Identifier finisher, Identifier reward, AABB bounds,
        List<BlockPos> entrances, int aliveLimit) {
    private static final Identifier WILD = Antarchy.id("wild");
    private static final AABB WILD_BOUNDS = new AABB(-12, -4, -12, 13, 8, 13);

    public BroodEncounterProfile {
        groups = groups.stream().map(List::copyOf).toList();
        entrances = List.copyOf(entrances);
        if (groups.isEmpty() || groups.size() > 8 || groups.stream().anyMatch(List::isEmpty)
                || groups.stream().mapToInt(List::size).sum() > 128) {
            throw new IllegalArgumentException("Invalid brood encounter groups");
        }
        if (aliveLimit < 1 || aliveLimit > 8 || entrances.size() > 32) {
            throw new IllegalArgumentException("Invalid brood encounter limits");
        }
    }

    public static BroodEncounterProfile wild(List<Identifier> natives, RandomSource random) {
        return new BroodEncounterProfile(WILD,
                List.of(List.of(pick(natives, random), pick(natives, random)), List.of(pick(natives, random))),
                pick(natives, random), Antarchy.id("brood_wombs/reward_ordinary"), WILD_BOUNDS, List.of(), 3);
    }

    private static Identifier pick(List<Identifier> natives, RandomSource random) {
        return natives.get(random.nextInt(natives.size()));
    }

    public boolean isWild() {
        return this.id.equals(WILD);
    }

    public AABB worldBounds(BlockPos origin, Rotation rotation) {
        AABB local = switch (rotation) {
            case CLOCKWISE_90 -> new AABB(1 - bounds.maxZ, bounds.minY, bounds.minX, 1 - bounds.minZ, bounds.maxY, bounds.maxX);
            case CLOCKWISE_180 -> new AABB(1 - bounds.maxX, bounds.minY, 1 - bounds.maxZ, 1 - bounds.minX, bounds.maxY, 1 - bounds.minZ);
            case COUNTERCLOCKWISE_90 -> new AABB(bounds.minZ, bounds.minY, 1 - bounds.maxX, bounds.maxZ, bounds.maxY, 1 - bounds.minX);
            case NONE -> bounds;
        };
        return local.move(origin);
    }

    public int requiredCount() {
        return groups.stream().mapToInt(List::size).sum();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id.toString());
        tag.putString("Finisher", finisher.toString());
        tag.putString("Reward", reward.toString());
        tag.putInt("AliveLimit", aliveLimit);
        ListTag waves = new ListTag();
        for (List<Identifier> group : groups) {
            ListTag members = new ListTag();
            for (Identifier type : group) {
                CompoundTag member = new CompoundTag();
                member.putString("Type", type.toString());
                members.add(member);
            }
            CompoundTag wave = new CompoundTag();
            wave.put("Members", members);
            waves.add(wave);
        }
        tag.put("Groups", waves);
        tag.putDouble("MinX", bounds.minX);
        tag.putDouble("MinY", bounds.minY);
        tag.putDouble("MinZ", bounds.minZ);
        tag.putDouble("MaxX", bounds.maxX);
        tag.putDouble("MaxY", bounds.maxY);
        tag.putDouble("MaxZ", bounds.maxZ);
        savePositions(tag, "Entrances", entrances);
        return tag;
    }

    public static BroodEncounterProfile load(CompoundTag tag) {
        List<List<Identifier>> groups = new ArrayList<>();
        ListTag waves = tag.getListOrEmpty("Groups");
        for (int i = 0; i < waves.size(); i++) {
            List<Identifier> group = new ArrayList<>();
            ListTag members = waves.getCompound(i).orElseThrow().getListOrEmpty("Members");
            for (int j = 0; j < members.size(); j++) {
                group.add(Identifier.parse(members.getCompound(j).orElseThrow().getStringOr("Type", "")));
            }
            groups.add(group);
        }
        return new BroodEncounterProfile(Identifier.parse(tag.getStringOr("Id", "")), groups,
                Identifier.parse(tag.getStringOr("Finisher", "")), Identifier.parse(tag.getStringOr("Reward", "")),
                new AABB(tag.getDoubleOr("MinX", 0.0D), tag.getDoubleOr("MinY", 0.0D), tag.getDoubleOr("MinZ", 0.0D),
                        tag.getDoubleOr("MaxX", 0.0D), tag.getDoubleOr("MaxY", 0.0D), tag.getDoubleOr("MaxZ", 0.0D)),
                loadPositions(tag, "Entrances"), tag.getIntOr("AliveLimit", 0));
    }

    private static void savePositions(CompoundTag tag, String name, List<BlockPos> positions) {
        ListTag list = new ListTag();
        for (BlockPos position : positions) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("X", position.getX());
            entry.putInt("Y", position.getY());
            entry.putInt("Z", position.getZ());
            list.add(entry);
        }
        tag.put(name, list);
    }

    private static List<BlockPos> loadPositions(CompoundTag tag, String name) {
        List<BlockPos> positions = new ArrayList<>();
        ListTag list = tag.getListOrEmpty(name);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i).orElseThrow();
            positions.add(new BlockPos(entry.getIntOr("X", 0), entry.getIntOr("Y", 0), entry.getIntOr("Z", 0)));
        }
        return positions;
    }
}
