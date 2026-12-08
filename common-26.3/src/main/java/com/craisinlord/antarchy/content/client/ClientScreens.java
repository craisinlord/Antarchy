package com.craisinlord.antarchy.content.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static Screen current(Minecraft minecraft) {
        return minecraft.gui.screen();
    }
}
