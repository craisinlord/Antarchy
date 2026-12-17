package com.craisinlord.antarchy.content.entity.queen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record QueenCut(Vec3 point, Vec3 normal, long from, long until) {
    public boolean active(double time) {
        return time >= this.from && time <= this.until;
    }

    public boolean hides(Vec3 at) {
        return at.subtract(this.point).dot(this.normal) > 0.0D;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("X", this.point.x);
        tag.putDouble("Y", this.point.y);
        tag.putDouble("Z", this.point.z);
        tag.putDouble("NX", this.normal.x);
        tag.putDouble("NY", this.normal.y);
        tag.putDouble("NZ", this.normal.z);
        tag.putLong("From", this.from);
        tag.putLong("Until", this.until);
        return tag;
    }

    @Nullable
    public static QueenCut load(CompoundTag tag) {
        if (!tag.contains("From")) {
            return null;
        }
        return new QueenCut(new Vec3(tag.getDoubleOr("X", 0.0D), tag.getDoubleOr("Y", 0.0D), tag.getDoubleOr("Z", 0.0D)),
                new Vec3(tag.getDoubleOr("NX", 0.0D), tag.getDoubleOr("NY", 0.0D), tag.getDoubleOr("NZ", 0.0D)), tag.getLongOr("From", 0L), tag.getLongOr("Until", 0L));
    }
}
