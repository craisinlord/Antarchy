package com.craisinlord.antarchy.content.client.vfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.IOException;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

final class VfxGroundSheet extends ReloadableTexture {
    private static final int SIZES = 5;

    VfxGroundSheet(Identifier location) {
        super(location);
    }

    @Override
    public TextureContents loadContents(ResourceManager resources) throws IOException {
        return TextureContents.load(resources, this.resourceId());
    }

    @Override
    protected void doLoad(NativeImage image) {
        GpuDevice device = RenderSystem.getDevice();
        this.close();
        int sizes = Math.min(SIZES, 32 - Integer.numberOfLeadingZeros(Math.min(image.getWidth(), image.getHeight())));
        this.texture = device.createTexture(this.resourceId()::toString, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                TextureFormat.RGBA8, image.getWidth(), image.getHeight(), 1, sizes);
        this.textureView = device.createTextureView(this.texture);
        this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true);
        CommandEncoder encoder = device.createCommandEncoder();
        NativeImage level = image;
        for (int i = 0; i < sizes; i++) {
            encoder.writeToTexture(this.texture, level, i, 0, 0, 0, level.getWidth(), level.getHeight(), 0, 0);
            NativeImage next = i + 1 < sizes ? halve(level) : null;
            if (level != image) {
                level.close();
            }
            level = next;
        }
    }

    private static NativeImage halve(NativeImage from) {
        NativeImage half = new NativeImage(from.getWidth() / 2, from.getHeight() / 2, false);
        for (int y = 0; y < half.getHeight(); y++) {
            for (int x = 0; x < half.getWidth(); x++) {
                int alpha = 0;
                int[] sums = new int[3];
                for (int i = 0; i < 4; i++) {
                    int pixel = from.getPixel(x * 2 + (i & 1), y * 2 + (i >> 1));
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
                half.setPixel(x, y, blended);
            }
        }
        return half;
    }
}
