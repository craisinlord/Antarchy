package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

public final class StatueStoneTextures {
    public static final Identifier STONE_OVERLAY = Antarchy.id("textures/misc/statue_stone.png");

    private static final float BASE_SHADE = 0.45F;
    private static final float DETAIL_SHADE = 0.8F;
    private static final Map<Identifier, Optional<Identifier>> CACHE = new HashMap<>();

    @Nullable
    private static NativeImage stoneImage;
    private static boolean stoneMissing;

    private StatueStoneTextures() {
    }

    public static Optional<Identifier> petrified(Identifier source) {
        Optional<Identifier> cached = CACHE.get(source);
        if (cached != null) {
            return cached;
        }
        Optional<Identifier> created = Optional.ofNullable(create(source));
        CACHE.put(source, created);
        return created;
    }

    @Nullable
    private static Identifier create(Identifier source) {
        NativeImage stone = stone();
        if (stone == null) {
            return null;
        }
        NativeImage sourceImage = read(source);
        if (sourceImage == null) {
            return null;
        }

        int width = sourceImage.getWidth();
        int height = sourceImage.getHeight();
        NativeImage result = new NativeImage(width, height, true);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = sourceImage.getPixel(x, y);
                int alpha = ARGB.alpha(pixel);
                if (alpha == 0) {
                    result.setPixel(x, y, 0);
                    continue;
                }
                int stonePixel = stone.getPixel(x % stone.getWidth(), y % stone.getHeight());
                float luminance = luminance(ARGB.red(pixel), ARGB.green(pixel), ARGB.blue(pixel)) / 255.0F;
                float shade = BASE_SHADE + DETAIL_SHADE * luminance;
                result.setPixel(x, y, ARGB.color(
                        alpha,
                        shade(ARGB.red(stonePixel), shade),
                        shade(ARGB.green(stonePixel), shade),
                        shade(ARGB.blue(stonePixel), shade)
                ));
            }
        }
        sourceImage.close();

        Identifier id = Antarchy.id("statue_stone/" + source.getNamespace() + "/" + source.getPath());
        Minecraft.getInstance().getTextureManager().register(id, new PetrifiedTexture(id.toString(), result));
        return id;
    }

    public static int luminance(int red, int green, int blue) {
        return (red * 299 + green * 587 + blue * 114) / 1000;
    }

    public static int greyscale(int argb) {
        int grey = luminance(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb));
        return ARGB.color(ARGB.alpha(argb), grey, grey, grey);
    }

    private static int shade(int channel, float shade) {
        return Math.clamp(Math.round(channel * shade), 0, 255);
    }

    public static void forget() {
        CACHE.clear();
        StatueStoneCollector.forget();
        if (stoneImage != null) {
            stoneImage.close();
            stoneImage = null;
        }
        stoneMissing = false;
    }

    @Nullable
    private static NativeImage stone() {
        if (stoneImage == null && !stoneMissing) {
            stoneImage = read(STONE_OVERLAY);
            stoneMissing = stoneImage == null;
        }
        return stoneImage;
    }

    @Nullable
    private static NativeImage read(Identifier location) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Optional<Resource> resource = resourceManager.getResource(location);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream stream = resource.get().open()) {
            return NativeImage.read(stream);
        } catch (IOException | RuntimeException exception) {
            Antarchy.LOGGER.warn("Could not read {}", location, exception);
            return null;
        }
    }

    private static final class PetrifiedTexture extends AbstractTexture {
        private PetrifiedTexture(String label, NativeImage image) {
            GpuDevice device = RenderSystem.getDevice();
            this.texture = device.createTexture(() -> label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, image.getWidth(), image.getHeight(), 1, 1);
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
            this.textureView = device.createTextureView(this.texture);
            device.createCommandEncoder().writeToTexture(this.texture, image);
            image.close();
        }
    }
}
