package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;
import java.util.ArrayList;
import java.util.List;

// keep boxes under 5 tall and 6 wide or arrows go through the ends
public final class KrakenMultipartLayout implements MultipartLayout {
    public static final KrakenMultipartLayout INSTANCE = new KrakenMultipartLayout();
    private static final float ARM_DAMAGE = 0.75F;
    private static final float SOFT_SPOT = 1.25F;
    private static final String[] LIMBS = {"left_arm", "right_arm", "front", "back", "left_back", "right_back", "left", "right"};
    private static final int ARMS = 2;
    private static final float[] ARM_SIZES = {3.6F, 3.6F, 3.4F, 3.4F, 3.4F, 3.4F, 3.2F, 3.4F, 3.4F};
    private static final float[] TENTACLE_SIZES = {3.6F, 3.4F, 3.4F, 3.2F, 3.2F, 3.0F, 2.8F};
    private static final int BODY_PARTS = 23;

    private static final MultipartPartDefinition[] PARTS = build();

    private KrakenMultipartLayout() {
    }

    static int firstPart(int limb) {
        return BODY_PARTS + Math.min(limb, ARMS) * ARM_SIZES.length + Math.max(0, limb - ARMS) * TENTACLE_SIZES.length;
    }

    static int limbParts(int limb) {
        return sizes(limb).length;
    }

    private static float[] sizes(int limb) {
        return limb < ARMS ? ARM_SIZES : TENTACLE_SIZES;
    }

    private static MultipartPartDefinition[] build() {
        List<MultipartPartDefinition> parts = new ArrayList<>();
        for (String height : new String[]{"low", "high"}) {
            for (String side : new String[]{"right", "left"}) {
                parts.add(part("head_" + height + "_back_" + side, 4.1F, 4.65F, 1.0F));
                parts.add(part("head_" + height + "_front_" + side, 4.1F, 4.65F, 1.0F));
            }
        }
        for (String side : new String[]{"right", "left"}) {
            parts.add(part("body_back_" + side, 3.6F, 2.8F, 1.0F));
            parts.add(part("body_front_" + side, 3.6F, 2.8F, 1.0F));
        }
        parts.add(part("snout", 3.2F, 3.2F, 1.0F));
        parts.add(part("crest", 4.5F, 4.6F, 1.1F));
        parts.add(part("beak", 3.0F, 3.2F, SOFT_SPOT));
        parts.add(part("left_eye", 3.0F, 3.0F, SOFT_SPOT));
        parts.add(part("right_eye", 3.0F, 3.0F, SOFT_SPOT));
        for (String side : new String[]{"right", "left"}) {
            parts.add(part("fin_low_" + side, 2.8F, 4.4F, 1.0F));
            parts.add(part("fin_middle_" + side, 2.8F, 4.4F, 1.0F));
            parts.add(part("fin_high_" + side, 2.8F, 4.4F, 1.0F));
        }
        for (int limb = 0; limb < LIMBS.length; limb++) {
            float[] sizes = sizes(limb);
            for (int i = 0; i < sizes.length; i++) {
                parts.add(part(LIMBS[limb] + "_" + i, sizes[i], sizes[i], ARM_DAMAGE));
            }
        }
        return parts.toArray(new MultipartPartDefinition[0]);
    }

    private static MultipartPartDefinition part(String name, float width, float height, float damage) {
        return new MultipartPartDefinition(name, width, height, damage, 0.0D, 0.0D, 0.0D, false);
    }

    @Override
    public MultipartPartDefinition[] parts() {
        return PARTS;
    }
}
