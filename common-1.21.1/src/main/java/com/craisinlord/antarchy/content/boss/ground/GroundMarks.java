package com.craisinlord.antarchy.content.boss.ground;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class GroundMarks {
    private static final String KEY = "Marks";

    private GroundMarks() {
    }

    public static CompoundTag save(List<GroundMark> marks) {
        CompoundTag tag = new CompoundTag();
        if (marks.isEmpty()) {
            return tag;
        }
        ListTag list = new ListTag();
        for (GroundMark mark : marks) {
            list.add(mark.save());
        }
        tag.put(KEY, list);
        return tag;
    }

    public static List<GroundMark> load(CompoundTag tag) {
        ListTag list = tag.getList(KEY, Tag.TAG_COMPOUND);
        List<GroundMark> marks = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            marks.add(GroundMark.load(list.getCompound(i)));
        }
        return List.copyOf(marks);
    }
}
