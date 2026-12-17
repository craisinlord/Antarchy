package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class AntzillaRenderTypes {
    private AntzillaRenderTypes() {
    }

    public static RenderType glow(Identifier texture) {
        return RenderTypes.eyes(texture);
    }

    public static RenderType blast(Identifier texture) {
        return AntarchySkyDraw.additiveTexture(texture);
    }
}
