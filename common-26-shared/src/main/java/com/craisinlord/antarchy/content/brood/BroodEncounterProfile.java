package com.craisinlord.antarchy.content.brood;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public record BroodEncounterProfile(Identifier id, List<List<Identifier>> groups,
        Identifier finisher, Identifier reward, AABB bounds, List<BlockPos> antennae,
        List<BlockPos> entrances, int aliveLimit) {
    public BroodEncounterProfile {
        groups = groups.stream().map(List::copyOf).toList();
        antennae = List.copyOf(antennae);
        entrances = List.copyOf(entrances);
        if (groups.isEmpty() || groups.size() > 8 || groups.stream().anyMatch(List::isEmpty)
                || groups.stream().mapToInt(List::size).sum() > 128) {
            throw new IllegalArgumentException("Invalid brood encounter groups");
        }
        if (aliveLimit < 1 || aliveLimit > 8 || antennae.size() > 16 || entrances.size() > 32) {
            throw new IllegalArgumentException("Invalid brood encounter limits");
        }
    }

    public static BroodEncounterProfile standard(boolean armored) {
        Identifier blight = Identifier.parse("antarchy:crawling_blight");
        Identifier spring = Identifier.parse("antarchy:springbug");
        Identifier spit = Identifier.parse("antarchy:spit_bug");
        Identifier fright = Identifier.parse("antarchy:skulking_fright");
        return new BroodEncounterProfile(Identifier.parse(armored ? "antarchy:armored" : "antarchy:standard"),
                List.of(List.of(blight, blight), List.of(blight, spring, spit), List.of(fright, spring, spit)),
                armored ? Identifier.parse("antarchy:molevore") : fright,
                Identifier.parse("antarchy:brood_wombs/brood_cathedral/" + (armored ? "base_reward_boss" : "base_reward")),
                new AABB(-14, -3, -14, 15, 7, 15), List.of(), List.of(), 4);
    }

    public AABB worldBounds(BlockPos origin, net.minecraft.world.level.block.Rotation rotation) {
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
        savePositions(tag, "Antennae", antennae);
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
                loadPositions(tag, "Antennae"), loadPositions(tag, "Entrances"), tag.getIntOr("AliveLimit", 0));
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
