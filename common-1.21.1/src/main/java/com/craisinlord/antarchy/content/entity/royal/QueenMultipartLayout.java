package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import org.jetbrains.annotations.Nullable;

public final class QueenMultipartLayout implements MultipartLayout {
    public static final QueenMultipartLayout INSTANCE = new QueenMultipartLayout();
    private static final double SKULL = 0.85D;
    private static final double NECK = 0.4D;
    private static final int FIRST_HEAD = 4;
    private static final QueenHead[] HEADS = {QueenHead.LEFT, QueenHead.CENTER, QueenHead.RIGHT};

    private static final MultipartPartDefinition[] PARTS = {
            part("body", 13.0F, 10.0F, 1.0F, 3.0D, 4.5D, 0.0D),
            part("left_wing", 14.0F, 5.0F, 0.85F, 0.5D, 9.5D, -13.5D),
            part("right_wing", 14.0F, 5.0F, 0.85F, 0.5D, 9.5D, 13.5D),
            part("tail", 8.0F, 6.0F, 0.85F, -12.0D, 7.5D, 0.0D),
            part("left_head", 5.5F, 5.0F, 1.3F, 20.0D, 6.0D, -9.5D),
            part("center_head", 5.5F, 5.0F, 1.2F, 21.0D, 10.0D, 0.0D),
            part("right_head", 5.5F, 5.0F, 1.3F, 20.0D, 6.0D, 9.5D),
            part("left_neck", 4.5F, 5.0F, 1.0F, 15.0D, 8.0D, -7.0D),
            part("center_neck", 4.5F, 5.0F, 1.0F, 15.0D, 11.0D, 0.0D),
            part("right_neck", 4.5F, 5.0F, 1.0F, 15.0D, 8.0D, 7.0D)
    };

    private QueenMultipartLayout() {
    }

    private static MultipartPartDefinition part(String name, float width, float height, float damage, double forward, double up, double out) {
        return new MultipartPartDefinition(name, width, height, damage, forward, up, out, true);
    }

    @Override
    public MultipartPartDefinition[] parts() {
        return PARTS;
    }

    @Nullable
    static QueenHead head(int part) {
        return part < FIRST_HEAD ? null : HEADS[(part - FIRST_HEAD) % HEADS.length];
    }

    static boolean skull(int part) {
        return part >= FIRST_HEAD && part < FIRST_HEAD + HEADS.length;
    }

    static double along(int part) {
        return skull(part) ? SKULL : NECK;
    }
}
