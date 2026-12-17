package com.craisinlord.antarchy.content.entity.hercules;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public enum HerculesRockShape {
    SLAB(1.0F) {
        @Override
        void fill(List<Vec3> cells) {
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 4; x++) {
                    if (y < 2 || x < 3) {
                        cells.add(new Vec3(x - 2.0D, y - 1.5D, -0.5D));
                    }
                }
            }
        }
    },
    LEDGE(1.0F) {
        @Override
        void fill(List<Vec3> cells) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 5; x++) {
                    cells.add(new Vec3(x - 2.5D, -1.0D, z - 3.0D));
                }
            }
        }
    },
    PLATE(1.0F) {
        @Override
        void fill(List<Vec3> cells) {
            for (int y = 0; y >= -1; y--) {
                double radius = y == 0 ? PLATE_RADIUS : PLATE_RADIUS - 1.2D;
                for (int x = -5; x < 5; x++) {
                    for (int z = -5; z < 5; z++) {
                        if (Math.hypot(x + 0.5D, z + 0.5D) < radius) {
                            cells.add(new Vec3(x, y, z));
                        }
                    }
                }
            }
        }
    },
    SHARD(0.55F) {
        @Override
        void fill(List<Vec3> cells) {
            cells.add(new Vec3(-1.0D, -0.5D, -0.5D));
            cells.add(new Vec3(0.0D, -0.5D, -0.5D));
            cells.add(new Vec3(-0.4D, 0.5D, -0.6D));
            cells.add(new Vec3(-0.6D, -0.5D, 0.5D));
        }
    };

    public static final double PLATE_RADIUS = 4.5D;
    private static final HerculesRockShape[] VALUES = values();

    private final float scale;
    private final List<Vec3> cells;

    HerculesRockShape(float scale) {
        this.scale = scale;
        List<Vec3> filled = new ArrayList<>();
        this.fill(filled);
        this.cells = List.copyOf(filled);
    }

    abstract void fill(List<Vec3> cells);

    static HerculesRockShape byId(int id) {
        return VALUES[Math.floorMod(id, VALUES.length)];
    }

    public float scale() {
        return this.scale;
    }

    public List<Vec3> cells() {
        return this.cells;
    }
}
