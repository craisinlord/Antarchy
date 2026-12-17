package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.world.phys.Vec3;

interface VfxPainting {
    Vec3 center();

    void tick();

    boolean over();

    void paint(VfxPen pen, float partialTick);
}
