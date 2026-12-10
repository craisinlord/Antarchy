package com.craisinlord.antarchy.content.brood;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public record BroodEncounterProfile(ResourceLocation id, List<List<ResourceLocation>> groups,
        ResourceLocation finisher, ResourceLocation reward, AABB bounds, List<BlockPos> antennae,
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
        ResourceLocation blight = ResourceLocation.parse("antarchy:crawling_blight");
        ResourceLocation spring = ResourceLocation.parse("antarchy:springbug");
        ResourceLocation spit = ResourceLocation.parse("antarchy:spit_bug");
        ResourceLocation fright = ResourceLocation.parse("antarchy:skulking_fright");
        return new BroodEncounterProfile(ResourceLocation.parse(armored ? "antarchy:armored" : "antarchy:standard"),
                List.of(List.of(blight, blight), List.of(blight, spring, spit), List.of(fright, spring, spit)),
                armored ? ResourceLocation.parse("antarchy:molevore") : fright,
                ResourceLocation.parse("antarchy:brood_wombs/brood_cathedral/" + (armored ? "base_reward_boss" : "base_reward")),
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
        for (List<ResourceLocation> group : groups) {
            ListTag members = new ListTag();
            for (ResourceLocation type : group) {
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
        List<List<ResourceLocation>> groups = new ArrayList<>();
        ListTag waves = tag.getList("Groups", Tag.TAG_COMPOUND);
        for (int i = 0; i < waves.size(); i++) {
            List<ResourceLocation> group = new ArrayList<>();
            ListTag members = waves.getCompound(i).getList("Members", Tag.TAG_COMPOUND);
            for (int j = 0; j < members.size(); j++) {
                group.add(ResourceLocation.parse(members.getCompound(j).getString("Type")));
            }
            groups.add(group);
        }
        return new BroodEncounterProfile(ResourceLocation.parse(tag.getString("Id")), groups,
                ResourceLocation.parse(tag.getString("Finisher")), ResourceLocation.parse(tag.getString("Reward")),
                new AABB(tag.getDouble("MinX"), tag.getDouble("MinY"), tag.getDouble("MinZ"),
                        tag.getDouble("MaxX"), tag.getDouble("MaxY"), tag.getDouble("MaxZ")),
                loadPositions(tag, "Antennae"), loadPositions(tag, "Entrances"), tag.getInt("AliveLimit"));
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
        ListTag list = tag.getList(name, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            positions.add(new BlockPos(entry.getInt("X"), entry.getInt("Y"), entry.getInt("Z")));
        }
        return positions;
    }
}
