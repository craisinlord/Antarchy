package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;

final class CloudBlocks {
    static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/king/cloud.png");

    private final List<Face> faces = new ArrayList<>();

    private CloudBlocks(Set<BlockPos> cells) {
        for (BlockPos cell : cells) {
            for (Direction side : Direction.values()) {
                if (!cells.contains(cell.relative(side))) {
                    this.faces.add(new Face(cell, side));
                }
            }
        }
    }

    private record Face(BlockPos cell, Direction side) {
    }

    static CloudBlocks heap(double... radii) {
        Set<BlockPos> cells = new HashSet<>();
        for (int y = 0; y < radii.length; y++) {
            int reach = (int) Math.ceil(radii[y]);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (x * x + z * z <= radii[y] * radii[y]) {
                        cells.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return new CloudBlocks(cells);
    }

    void draw(VertexConsumer buffer, PoseStack.Pose pose, float red, float green, float blue, float alpha, int light) {
        for (Face face : this.faces) {
            Vec3i out = face.side().getNormal();
            Vec3i across = face.side().getAxis() == Direction.Axis.X ? new Vec3i(0, 0, 1) : new Vec3i(1, 0, 0);
            Vec3i up = face.side().getAxis() == Direction.Axis.Y ? new Vec3i(0, 0, 1) : new Vec3i(0, 1, 0);
            for (int corner = 0; corner < 4; corner++) {
                int u = corner == 1 || corner == 2 ? 1 : 0;
                int v = corner >= 2 ? 1 : 0;
                float x = face.cell().getX() + Math.max(0, out.getX()) + across.getX() * u + up.getX() * v;
                float y = face.cell().getY() + Math.max(0, out.getY()) + across.getY() * u + up.getY() * v;
                float z = face.cell().getZ() + Math.max(0, out.getZ()) + across.getZ() * u + up.getZ() * v;
                buffer.vertex(pose.pose(), x, y, z).color(red, green, blue, alpha).uv(u, 1 - v).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light).normal(pose.normal(), out.getX(), out.getY(), out.getZ()).endVertex();
            }
        }
    }
}
