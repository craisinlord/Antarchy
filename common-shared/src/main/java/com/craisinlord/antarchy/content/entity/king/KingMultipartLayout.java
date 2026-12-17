package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;

public final class KingMultipartLayout implements MultipartLayout {
    public static final KingMultipartLayout INSTANCE = new KingMultipartLayout();

    public static final MultipartPartDefinition BODY = new MultipartPartDefinition(
            "body", 11.0F, 16.0F, 1.00F, 0.0D, 0.0D, 0.0D, true);
    public static final MultipartPartDefinition FIRE_HEAD = new MultipartPartDefinition(
            "fire_head", 6.0F, 5.0F, 1.30F, 19.8D, 4.7D, 10.2D, true);
    public static final MultipartPartDefinition CROWN_HEAD = new MultipartPartDefinition(
            "crown_head", 6.5F, 8.0F, 1.20F, 18.8D, 6.0D, 0.0D, true);
    public static final MultipartPartDefinition ICE_HEAD = new MultipartPartDefinition(
            "ice_head", 6.0F, 5.0F, 1.30F, 19.8D, 4.7D, -10.2D, true);
    public static final MultipartPartDefinition LEFT_WING = new MultipartPartDefinition(
            "left_wing", 13.0F, 18.0F, 0.85F, 0.5D, 2.0D, 10.5D, true);
    public static final MultipartPartDefinition RIGHT_WING = new MultipartPartDefinition(
            "right_wing", 13.0F, 18.0F, 0.85F, 0.5D, 2.0D, -10.5D, true);
    public static final MultipartPartDefinition NECKS = new MultipartPartDefinition(
            "necks", 9.0F, 9.0F, 1.00F, 11.5D, 9.0D, 0.0D, true);
    public static final MultipartPartDefinition TAIL = new MultipartPartDefinition(
            "tail", 5.0F, 10.0F, 1.00F, -17.0D, 6.0D, 0.0D, true);

    private static final MultipartPartDefinition[] PARTS = {
            BODY,
            FIRE_HEAD,
            CROWN_HEAD,
            ICE_HEAD,
            LEFT_WING,
            RIGHT_WING,
            NECKS,
            TAIL
    };

    private KingMultipartLayout() {
    }

    @Override
    public MultipartPartDefinition[] parts() {
        return PARTS;
    }
}
