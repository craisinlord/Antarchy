package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.client.multiplayer.ClientLevel;

interface VfxKeyed {
    void moveTo(double x, double y, double z);

    void stop();

    void fade(double seconds);

    boolean livesIn(ClientLevel level);
}
