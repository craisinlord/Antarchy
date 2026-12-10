package com.craisinlord.antarchy.content.client.renderer;

public final class BroodWombPalette {
    private BroodWombPalette() {}

    public static int green(int argb, int x, int y, int width, int height) {
        int atlasX = x * 128 / width;
        int atlasY = y * 128 / height;
        int red = argb >>> 16 & 255;
        int green = argb >>> 8 & 255;
        int blue = argb & 255;
        if (atlasX >= 40 || atlasY < 10 || atlasY >= 41 || (argb >>> 24) == 0
                || red <= green || red <= blue) {
            return argb;
        }
        int brightness = (int) Math.round(Math.sqrt(red / 255.0) * 255);
        return argb & 0xFF000000 | brightness * 9 / 25 << 16 | brightness << 8 | brightness / 10;
    }
}
