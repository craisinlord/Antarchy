package com.craisinlord.antarchy.content.client.vfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class VfxGroundSheet extends AbstractTexture {
    private static final int SMALLEST = 4;

    private final ResourceLocation location;

    VfxGroundSheet(ResourceLocation location) {
        this.location = location;
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        NativeImage image;
        try (InputStream stream = resources.getResourceOrThrow(this.location).open()) {
            image = NativeImage.read(stream);
        }
        TextureUtil.prepareImage(this.getId(), SMALLEST, image.getWidth(), image.getHeight());
        for (int level = 0; level <= SMALLEST; level++) {
            NativeImage next = level == SMALLEST ? null : halve(image);
            image.upload(level, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, true, true, true);
            image = next;
        }
    }

    private static NativeImage halve(NativeImage from) {
        NativeImage half = new NativeImage(from.getWidth() / 2, from.getHeight() / 2, false);
        for (int y = 0; y < half.getHeight(); y++) {
            for (int x = 0; x < half.getWidth(); x++) {
                int alpha = 0;
                int[] sums = new int[3];
                for (int i = 0; i < 4; i++) {
                    int pixel = from.getPixelRGBA(x * 2 + (i & 1), y * 2 + (i >> 1));
                    int weight = pixel >>> 24;
                    alpha += weight;
                    for (int channel = 0; channel < 3; channel++) {
                        sums[channel] += (pixel >> channel * 8 & 255) * weight;
                    }
                }
                int blended = alpha / 4 << 24;
                for (int channel = 0; alpha > 0 && channel < 3; channel++) {
                    blended |= sums[channel] / alpha << channel * 8;
                }
                half.setPixelRGBA(x, y, blended);
            }
        }
        return half;
    }
}
