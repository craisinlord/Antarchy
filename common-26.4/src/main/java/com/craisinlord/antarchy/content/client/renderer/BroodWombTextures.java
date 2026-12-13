package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureProvider2d;

public final class BroodWombTextures extends TextureProvider2d {
    private static final Identifier EMPTY = Antarchy.id("runtime/elder_brood_womb_empty");
    private static final Identifier READY = Antarchy.id("runtime/elder_brood_womb_ready");
    private static boolean registered;

    private final Identifier original;

    private BroodWombTextures(Identifier original) {
        this.original = original;
    }

    public static boolean elder(com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity womb) {
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(womb.getBlockState().getBlock()).getPath();
        return id.equals("elder_brood_womb");
    }

    public static Identifier texture(boolean ready) {
        if (!registered) {
            var textures = Minecraft.getInstance().getTextureManager();
            textures.registerProvider(EMPTY, new BroodWombTextures(Antarchy.id("textures/block/brood_womb_empty.png")));
            textures.registerProvider(READY, new BroodWombTextures(Antarchy.id("textures/block/brood_womb_ready.png")));
            registered = true;
        }
        return ready ? READY : EMPTY;
    }

    @Override
    public net.minecraft.client.renderer.texture.TextureContents loadContents(
            net.minecraft.server.packs.resources.ResourceManager resources, Identifier identifier) throws java.io.IOException {
        var contents = super.loadContents(resources, original);
        var image = contents.image();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixel(x, y, BroodWombPalette.green(image.getPixel(x, y), x, y, image.getWidth(), image.getHeight()));
            }
        }
        return contents;
    }
}
