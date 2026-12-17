package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class MolevoreStreakRenderer extends MolevoreRenderer {
    public MolevoreStreakRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.addRenderLayer(BladeStreaks.molevore(this));
    }
}
