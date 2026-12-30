package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

public final class StatueStoneTextures {
    public static final ResourceLocation STONE_OVERLAY = Antarchy.id("textures/misc/statue_stone.png");

    private static final long MAX_DOWNLOAD_PIXELS = 4096L * 4096L;
    private static final float BASE_SHADE = 0.45F;
    private static final float DETAIL_SHADE = 0.8F;
    private static final Map<ResourceLocation, Optional<ResourceLocation>> CACHE = new HashMap<>();

    @Nullable
    private static NativeImage stoneImage;
    private static boolean stoneMissing;

    private StatueStoneTextures() {
    }

    public static Optional<ResourceLocation> petrified(ResourceLocation source) {
        Optional<ResourceLocation> cached = CACHE.get(source);
        if (cached != null) {
            return cached;
        }
        Optional<ResourceLocation> created = Optional.ofNullable(create(source));
        CACHE.put(source, created);
        return created;
    }

    @Nullable
    private static ResourceLocation create(ResourceLocation source) {
        NativeImage stone = stone();
        if (stone == null) {
            return null;
        }
        NativeImage sourceImage = read(source);
        if (sourceImage == null) {
            sourceImage = download(source);
        }
        if (sourceImage == null) {
            return null;
        }

        int width = sourceImage.getWidth();
        int height = sourceImage.getHeight();
        NativeImage result = new NativeImage(width, height, true);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = sourceImage.getPixelRGBA(x, y);
                int alpha = FastColor.ABGR32.alpha(pixel);
                if (alpha == 0) {
                    result.setPixelRGBA(x, y, 0);
                    continue;
                }
                int stonePixel = stone.getPixelRGBA(x % stone.getWidth(), y % stone.getHeight());
                float luminance = luminance(FastColor.ABGR32.red(pixel), FastColor.ABGR32.green(pixel), FastColor.ABGR32.blue(pixel)) / 255.0F;
                float shade = BASE_SHADE + DETAIL_SHADE * luminance;
                result.setPixelRGBA(x, y, FastColor.ABGR32.color(
                        alpha,
                        shade(FastColor.ABGR32.blue(stonePixel), shade),
                        shade(FastColor.ABGR32.green(stonePixel), shade),
                        shade(FastColor.ABGR32.red(stonePixel), shade)
                ));
            }
        }
        sourceImage.close();

        ResourceLocation id = Antarchy.id("statue_stone/" + source.getNamespace() + "/" + source.getPath());
        Minecraft.getInstance().getTextureManager().register(id, new PetrifiedTexture(result));
        return id;
    }

    public static int luminance(int red, int green, int blue) {
        return (red * 299 + green * 587 + blue * 114) / 1000;
    }

    private static int shade(int channel, float shade) {
        return Mth.clamp(Math.round(channel * shade), 0, 255);
    }

    public static void forget() {
        CACHE.clear();
        StatueStoneBufferSource.forget();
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
    private static NativeImage download(ResourceLocation location) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(location, null);
        if (texture == null) {
            return null;
        }
        RenderSystem.assertOnRenderThread();
        GlStateManager._bindTexture(texture.getId());
        int width = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0 || (long) width * height > MAX_DOWNLOAD_PIXELS) {
            return null;
        }
        NativeImage image = new NativeImage(width, height, false);
        image.downloadTexture(0, false);
        return image;
    }

    @Nullable
    private static NativeImage read(ResourceLocation location) {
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
        private PetrifiedTexture(NativeImage image) {
            TextureUtil.prepareImage(this.getId(), image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, true);
        }

        @Override
        public void load(ResourceManager resourceManager) {
        }
    }
}
