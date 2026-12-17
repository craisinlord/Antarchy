package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.client.Camera;

interface VfxRenderable {
    void extract(VfxRenderState state, Camera camera, float partialTick);
}
