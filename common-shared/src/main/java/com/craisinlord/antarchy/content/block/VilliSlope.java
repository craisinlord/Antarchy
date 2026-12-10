package com.craisinlord.antarchy.content.block;

import net.minecraft.util.StringRepresentable;

public enum VilliSlope implements StringRepresentable {
    FLAT("flat"), UP("up"), DOWN("down");

    private final String name;

    VilliSlope(String name) { this.name = name; }

    @Override
    public String getSerializedName() { return name; }
}
