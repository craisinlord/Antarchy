package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;

public final class AntzillaMultipartLayout implements MultipartLayout {
    public static final AntzillaMultipartLayout INSTANCE = new AntzillaMultipartLayout();

    private static final MultipartPartDefinition[] PARTS = {
            part("chest", 5.5F, 8.5F, 0.6D, 1.0D, 0.0D),
            part("head", 3.2F, 3.0F, 5.2D, 9.4D, 0.0D),
            part("abdomen", 4.6F, 4.6F, -5.6D, 0.4D, 0.0D),
            part("right_arm", 3.0F, 2.4F, 2.0D, 7.2D, 5.6D),
            part("right_claw", 4.2F, 2.6F, 2.2D, 7.0D, 11.0D),
            part("left_arm", 3.0F, 2.4F, 2.0D, 7.2D, -5.6D),
            part("left_claw", 4.2F, 2.6F, 2.2D, 7.0D, -11.0D),
            part("right_legs", 4.0F, 2.6F, 0.0D, 0.0D, 7.5D),
            part("left_legs", 4.0F, 2.6F, 0.0D, 0.0D, -7.5D)
    };

    private AntzillaMultipartLayout() {
    }

    private static MultipartPartDefinition part(String name, float width, float height, double ahead, double up, double right) {
        return new MultipartPartDefinition(name, width, height, 1.0F, ahead, up, right, false);
    }

    @Override
    public MultipartPartDefinition[] parts() {
        return PARTS;
    }
}
