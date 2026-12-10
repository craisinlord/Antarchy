package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;

public final class BroodWombTextures extends SimpleTexture {
    private static final ResourceLocation EMPTY = Antarchy.id("runtime/elder_brood_womb_empty");
    private static final ResourceLocation READY = Antarchy.id("runtime/elder_brood_womb_ready");
    private static boolean registered;

    private BroodWombTextures(ResourceLocation original) {
        super(original);
    }

    public static boolean elder(com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity womb) {
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(womb.getBlockState().getBlock()).getPath();
        return id.equals("elder_brood_womb") || id.equals("armored_womb");
    }

    public static ResourceLocation texture(boolean ready) {
        if (!registered) {
            var textures = Minecraft.getInstance().getTextureManager();
            textures.register(EMPTY, new BroodWombTextures(Antarchy.id("textures/block/brood_womb_empty.png")));
            textures.register(READY, new BroodWombTextures(Antarchy.id("textures/block/brood_womb_ready.png")));
            registered = true;
        }
        return ready ? READY : EMPTY;
    }

    @Override
    protected TextureImage getTextureImage(net.minecraft.server.packs.resources.ResourceManager resources) {
        TextureImage contents = super.getTextureImage(resources);
        try {
            var image = contents.getImage();
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int argb = swapRedBlue(abgr);
                    image.setPixelRGBA(x, y, swapRedBlue(BroodWombPalette.green(argb, x, y, image.getWidth(), image.getHeight())));
                }
            }
            return contents;
        } catch (java.io.IOException exception) {
            return new TextureImage(exception);
        }
    }

    private static int swapRedBlue(int color) {
        return color & 0xFF00FF00 | (color & 255) << 16 | color >>> 16 & 255;
    }
}
