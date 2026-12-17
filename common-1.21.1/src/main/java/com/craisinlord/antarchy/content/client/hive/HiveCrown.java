package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

final class HiveCrown {
    static final int LENGTH = 12;
    private static final double WIDEST = 5.6D;
    private static final int DROPS = 9;
    private static final float CLEAR = 1.003F;
    private static final float BELOW = 0.004F;
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/block/crystallized_amber.png");
    private static final float[][] CORNERS = {{0.0F, 0.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}};
    private static final List<Side> SIDES = build();

    private HiveCrown() {
    }

    static double radius(double drop) {
        return WIDEST * Math.pow(Math.max(0.0D, 1.0D - drop / LENGTH), 0.85D);
    }

    private static List<Side> build() {
        Set<BlockPos> blocks = new HashSet<>();
        int reach = Mth.ceil(WIDEST);
        for (int drop = 0; drop < LENGTH; drop++) {
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    double ragged = Math.abs(Math.sin(x * 12.9D + z * 78.2D)) * 1.2D;
                    if (Math.sqrt(x * x + z * z) <= radius(drop) - ragged + 0.4D) {
                        blocks.add(new BlockPos(x, -drop, z));
                    }
                }
            }
        }
        for (int i = 0; i < DROPS; i++) {
            double angle = i * Math.PI * 2.0D / DROPS;
            int x = Mth.floor(Math.sin(angle) * (WIDEST + 1.2D) + 0.5D);
            int z = Mth.floor(Math.cos(angle) * (WIDEST + 1.2D) + 0.5D);
            for (int drop = 0; drop < 2 + i * 5 % 4; drop++) {
                blocks.add(new BlockPos(x, -drop, z));
            }
        }
        List<Side> sides = new ArrayList<>();
        for (BlockPos block : blocks) {
            for (Direction side : Direction.values()) {
                if (side != Direction.UP && !blocks.contains(block.relative(side))) {
                    sides.add(new Side(block, side));
                }
            }
        }
        return sides;
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, float grown, float lamp, float pulse) {
        draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), grown, lamp, pulse);
    }

    static void draw(PoseStack pose, VertexConsumer out, float grown, float lamp, float pulse) {
        float glow = Mth.clamp(0.16F + lamp * (0.5F + 0.34F * pulse), 0.0F, 1.0F);
        int color = FastColor.ARGB32.colorFromFloat(1.0F, glow, glow * 0.94F, glow * 0.8F);
        pose.pushPose();
        pose.translate(0.0F, -BELOW, 0.0F);
        pose.scale(CLEAR, Math.max(0.02F, grown), CLEAR);
        PoseStack.Pose at = pose.last();
        for (Side side : SIDES) {
            for (int i = 0; i < CORNERS.length; i++) {
                out.addVertex(at, side.x(i), side.y(i), side.z(i)).setColor(color).setUv(CORNERS[i][0], CORNERS[i][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                        .setNormal(at, side.side.getStepX(), side.side.getStepY(), side.side.getStepZ());
            }
        }
        pose.popPose();
    }

    private record Side(BlockPos block, Direction side) {
        private float x(int corner) {
            float at = this.side.getAxis() == Direction.Axis.X ? Math.max(0, this.side.getStepX()) : CORNERS[corner][0];
            return this.block.getX() - 0.5F + at;
        }

        private float y(int corner) {
            return this.block.getY() - 1.0F + (this.side.getAxis() == Direction.Axis.Y ? 0.0F : 1.0F - CORNERS[corner][1]);
        }

        private float z(int corner) {
            float at = switch (this.side.getAxis()) {
                case X -> CORNERS[corner][0];
                case Y -> CORNERS[corner][1];
                case Z -> Math.max(0, this.side.getStepZ());
            };
            return this.block.getZ() - 0.5F + at;
        }
    }
}
