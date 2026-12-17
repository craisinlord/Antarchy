package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class KrakenSite {
    static final double SEA_FEET = -14.0D;
    static final double SKY_FEET = 8.0D;
    static final double POOL_HEIGHT = 29.0D;
    private static final double ARM_TIPS_BELOW_FEET = 1.5D;
    private static final double UNKNOWN_FLOOR_DEPTH = 40.0D;

    private final ServerLevel level;
    private double seaY = Double.NaN;
    private boolean sea;
    private Vec3 origin = Vec3.ZERO;

    KrakenSite(ServerLevel level) {
        this.level = level;
    }

    boolean known() {
        return !Double.isNaN(this.seaY);
    }

    void settle(Vec3 at) {
        if (this.known()) {
            return;
        }
        this.origin = at;
        BlockPos column = BlockPos.containing(at);
        if (!this.level.hasChunkAt(column)) {
            this.seaY = at.y - SEA_FEET;
            this.sea = true;
            return;
        }
        int surface = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        this.sea = this.level.getFluidState(new BlockPos(column.getX(), surface - 1, column.getZ())).is(FluidTags.WATER);
        this.seaY = this.sea ? surface - 0.1D : this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
    }

    boolean sea() {
        return this.sea;
    }

    double seaY() {
        return this.known() ? this.seaY : 0.0D;
    }

    Vec3 origin() {
        return this.origin;
    }

    double floor(double x, double z) {
        BlockPos column = BlockPos.containing(x, this.seaY(), z);
        if (!this.level.hasChunkAt(column)) {
            return this.seaY() - UNKNOWN_FLOOR_DEPTH;
        }
        Heightmap.Types type = this.water(x, z) ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        return this.level.getHeight(type, column.getX(), column.getZ());
    }

    boolean water(double x, double z) {
        BlockPos column = BlockPos.containing(x, this.seaY(), z);
        if (!this.level.hasChunkAt(column)) {
            return false;
        }
        int surface = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        return this.level.getFluidState(new BlockPos(column.getX(), surface - 1, column.getZ())).is(FluidTags.WATER);
    }

    double surface(double x, double z) {
        return this.water(x, z) ? this.seaY() : Math.max(this.seaY(), this.floor(x, z));
    }

    double seaFeet(double x, double z) {
        return Math.max(this.seaY() + SEA_FEET, this.floor(x, z) + ARM_TIPS_BELOW_FEET);
    }

    double sunk(double x, double z, double depth) {
        return Math.max(this.seaY() + depth, this.floor(x, z) + ARM_TIPS_BELOW_FEET);
    }

    double skyFeet() {
        return this.seaY() + SKY_FEET;
    }

    double poolY() {
        return this.seaY() + POOL_HEIGHT;
    }

    Vec3 onSea(Vec3 at) {
        return new Vec3(at.x, this.surface(at.x, at.z), at.z);
    }

    void save(CompoundTag tag) {
        if (this.known()) {
            tag.putDouble("SeaY", this.seaY);
            tag.putBoolean("Sea", this.sea);
            tag.putDouble("OriginX", this.origin.x);
            tag.putDouble("OriginY", this.origin.y);
            tag.putDouble("OriginZ", this.origin.z);
        }
    }

    void load(CompoundTag tag) {
        if (tag.contains("SeaY")) {
            this.seaY = tag.getDoubleOr("SeaY", 0.0D);
            this.sea = tag.getBooleanOr("Sea", false);
            this.origin = new Vec3(tag.getDoubleOr("OriginX", 0.0D), tag.getDoubleOr("OriginY", 0.0D), tag.getDoubleOr("OriginZ", 0.0D));
        }
    }
}
