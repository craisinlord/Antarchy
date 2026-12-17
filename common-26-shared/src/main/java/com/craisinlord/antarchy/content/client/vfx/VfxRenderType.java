package com.craisinlord.antarchy.content.client.vfx;

final class VfxRenderType {
    static final int DIMMEST = 9;
    static final Layer CRATER = Layer.CRATER;
    static final Layer POOLS = Layer.POOLS;
    static final Layer SOLID = Layer.SOLID;
    static final Layer SOFT = Layer.SOFT;
    static final Layer GLOW = Layer.GLOW;

    enum Layer {
        CRATER,
        POOLS,
        VENOM,
        VENOM_GLIMMER,
        SOLID,
        SOFT,
        GLOW
    }

    private VfxRenderType() {
    }

    static Layer ground(String texture) {
        return switch (texture) {
            case "crater" -> Layer.CRATER;
            case "venom_pool" -> Layer.VENOM;
            case "venom_pool_glimmer" -> Layer.VENOM_GLIMMER;
            default -> Layer.POOLS;
        };
    }

    static Layer of(String texture, boolean additive) {
        if (additive) {
            return Layer.GLOW;
        }
        return texture.contains("ring") || texture.contains("wave") || texture.contains("wind") || texture.contains("glow")
                ? Layer.SOFT : Layer.SOLID;
    }

    static boolean lit(String texture, Layer layer) {
        return layer != Layer.GLOW && !texture.equals("hot") && !texture.equals("green");
    }
}
