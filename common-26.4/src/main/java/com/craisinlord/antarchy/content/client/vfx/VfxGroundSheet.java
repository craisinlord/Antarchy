package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.client.renderer.texture.TextureProviderMipped2d;

final class VfxGroundSheet extends TextureProviderMipped2d {
    private static final int SMALLEST = 4;

    VfxGroundSheet() {
        super(SMALLEST);
    }
}
