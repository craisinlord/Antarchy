package com.craisinlord.antarchy.content.client.ground;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.util.Mth;

final class GroundMarkPaint {
    static final float RING_HALF_WIDTH = 0.8F;
    private static final int PINK = 0xD61660;
    private static final int PINK_EDGE = 0xE11765;
    private static final int PALE = 0xFFBED6;
    private static final int SHADOW = 0x120A2B;
    private static final int GOLD = 0xFFD45E;
    private static final int RING_DARK = 0x214D70;
    private static final int RING_MID = 0x60B6BF;
    private static final int RING_LIGHT = 0xE2FFFB;
    private static final int ACID_DARK = 0x2F5A10;
    private static final int ACID_MID = 0x9AD13A;
    private static final int ACID_LIGHT = 0xF0F8A8;
    private static final int SWEEP_LIGHT = 0xCCFFF5;
    private static final int SWEEP_DARK = 0x1A425C;

    private GroundMarkPaint() {
    }

    static int color(GroundMark.Shape shape, float dx, float dz, float first, float second, float fill, float angle) {
        float radius = Mth.sqrt(dx * dx + dz * dz);
        if (shape == GroundMark.Shape.SHADOW) {
            return radius < first ? argb(SHADOW, radius < first * 0.72F ? 0.8F : 0.5F) : 0;
        }
        if (shape == GroundMark.Shape.RING) {
            float height = (radius - first + RING_HALF_WIDTH) / (2.0F * RING_HALF_WIDTH);
            if (height <= 0.0F || height >= 1.0F) {
                return 0;
            }
            if (second > 0.5F) {
                return argb(height > 0.86F || height < 0.28F ? ACID_DARK : height > 0.5F ? ACID_LIGHT : ACID_MID, 1.0F);
            }
            return argb(height > 0.86F || height < 0.28F ? RING_DARK : height > 0.5F ? RING_LIGHT : RING_MID, 1.0F);
        }
        if (shape == GroundMark.Shape.TRAP) {
            return Math.abs(radius - first * 0.95F) < Math.max(0.14F, first * 0.06F) ? argb(GOLD, 0.45F + 0.55F * fill) : 0;
        }
        if (shape == GroundMark.Shape.SWEEP) {
            float rim = first - radius;
            if (rim <= 0.0F) {
                return 0;
            }
            if (rim < 0.18F) {
                return argb(SWEEP_LIGHT, 0.95F);
            }
            if (rim < 0.34F) {
                return argb(SWEEP_DARK, 0.8F);
            }
            if (second > 0.5F) {
                float ahead = dx * Mth.sin(angle) + dz * Mth.cos(angle);
                float side = Math.abs(dx * Mth.cos(angle) - dz * Mth.sin(angle));
                return argb(SWEEP_LIGHT, ahead > 0.0F && side < 0.55F ? side < 0.3F ? 1.0F : 0.6F : 0.08F);
            }
            return argb(SWEEP_LIGHT, Mth.positiveModulo((float) Math.atan2(dx, dz) - angle, Mth.TWO_PI) < fill * Mth.TWO_PI ? 0.34F : 0.1F);
        }
        float edge;
        float filled;
        boolean stripe;
        boolean aim = shape == GroundMark.Shape.AIM_CIRCLE || shape == GroundMark.Shape.AIM_LANE;
        if (shape == GroundMark.Shape.LANE || shape == GroundMark.Shape.AIM_LANE) {
            float sin = Mth.sin(angle);
            float cos = Mth.cos(angle);
            float along = dx * sin + dz * cos;
            float across = Math.abs(dx * cos - dz * sin);
            edge = Math.min(first - across, Math.min(along, second - along));
            filled = second * fill - along;
            stripe = Mth.frac((along + across) / 3.0F - fill * 3.0F) >= 0.34F;
        } else if (shape == GroundMark.Shape.WEDGE) {
            float ahead = dx * Mth.sin(angle) + dz * Mth.cos(angle);
            float side = Math.abs(dx * Mth.cos(angle) - dz * Mth.sin(angle));
            edge = Math.min(first - radius, ahead * Mth.sin(second) - side * Mth.cos(second));
            filled = first * fill - radius;
            stripe = Mth.frac(radius / 3.0F - fill * 3.0F) >= 0.34F;
        } else {
            boolean band = shape == GroundMark.Shape.BAND;
            edge = band ? Math.min(radius - first, second - radius) : first - radius;
            filled = band ? first + (second - first) * fill - radius : first * fill - radius;
            stripe = Mth.frac((dx + dz) * 0.5F) >= 0.42F;
        }
        if (edge <= 0.0F) {
            return 0;
        }
        if (edge < 0.2F) {
            return argb(PALE, 1.0F);
        }
        if (edge < 0.4F) {
            return argb(PINK_EDGE, 1.0F);
        }
        if (aim) {
            return 0;
        }
        if (Math.abs(filled) < 0.13F) {
            return argb(PALE, 1.0F);
        }
        return argb(PINK, filled > 0.0F ? (stripe ? 0.62F : 0.82F) : stripe ? 0.3F : 0.5F);
    }

    private static int argb(int rgb, float alpha) {
        return Math.round(alpha * 255.0F) << 24 | rgb;
    }
}
