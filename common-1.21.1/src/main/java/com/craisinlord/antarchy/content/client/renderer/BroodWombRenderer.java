package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity> {
    private boolean elder;
    private boolean fillPass;
    private float fillHeight;
    private org.joml.Matrix4f blockInverse;
    private static final net.minecraft.resources.ResourceLocation FILL_TEXTURE = com.craisinlord.antarchy.Antarchy.id("textures/block/brood_womb_ready.png");
    private static final float INNER_WIDTH = 0.55F;
    private static final float INNER_HEIGHT = 1.6F;

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(new BroodWombModel());
    }

    public AABB getRenderBoundingBox(BroodWombBlockEntity womb) {
        BlockPos pos = womb.getBlockPos();
        return new AABB(pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D, pos.getX() + 1.25D, pos.getY() + 2.25D, pos.getZ() + 1.25D);
    }

    @Override
    public RenderType getRenderType(BroodWombBlockEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    public void render(BroodWombBlockEntity womb, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        this.elder = BroodWombTextures.elder(womb);
        this.blockInverse = new org.joml.Matrix4f(poseStack.last().pose()).invert();
        this.fillHeight = womb.renderedProgress(partialTick) * 22F / 16F;
        super.render(womb, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, BroodWombBlockEntity womb,
            software.bernie.geckolib.cache.object.BakedGeoModel model, @Nullable RenderType renderType,
            MultiBufferSource buffers, @Nullable com.mojang.blaze3d.vertex.VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.actuallyRender(poseStack, womb, model, renderType, buffers, buffer, isReRender,
                partialTick, packedLight, packedOverlay, colour);
        if (!isReRender && this.fillHeight > 0) {
            RenderType fillType = RenderType.entityTranslucent(this.elder ? BroodWombTextures.texture(true) : FILL_TEXTURE);
            this.fillPass = true;
            try {
                super.actuallyRender(poseStack, womb, model, fillType, buffers, buffers.getBuffer(fillType), true,
                        partialTick, LightTexture.FULL_BRIGHT, packedOverlay, 0xFFFFFFFF);
            } finally {
                this.fillPass = false;
            }
        }
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, software.bernie.geckolib.cache.object.GeoBone bone,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        if (this.fillPass && !bone.getName().equals("inside")) { return; }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
    }

    @Override
    public void createVerticesOfQuad(software.bernie.geckolib.cache.object.GeoQuad quad,
            org.joml.Matrix4f pose, org.joml.Vector3f normal, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int packedLight, int packedOverlay, int colour) {
        if (!this.fillPass) {
            super.createVerticesOfQuad(quad, pose, normal, buffer, packedLight, packedOverlay,
                    colour);
            return;
        }
        float u = 0;
        float v = 0;
        for (var vertex : quad.vertices()) {
            u += vertex.texU();
            v += vertex.texV();
        }
        if (!BroodWombTint.isMembrane(u / quad.vertices().length, v / quad.vertices().length)) {
            return;
        }
        java.util.List<BroodWombFillClipper.Vertex> vertices = new java.util.ArrayList<>(4);
        for (var vertex : quad.vertices()) {
            var position = pose.transformPosition(new org.joml.Vector3f(vertex.position()));
            float height = this.blockInverse.transformPosition(new org.joml.Vector3f(position)).y();
            vertices.add(new BroodWombFillClipper.Vertex(position.x(), position.y(), position.z(),
                    vertex.texU(), vertex.texV(), height));
        }
        var clipped = BroodWombFillClipper.below(vertices, this.fillHeight);
        if (clipped.size() == 4) {
            clipped.forEach(vertex -> emit(buffer, vertex, normal, packedOverlay));
            return;
        }
        for (int i = 1; i + 1 < clipped.size(); i++) {
            emit(buffer, clipped.getFirst(), normal, packedOverlay);
            emit(buffer, clipped.get(i), normal, packedOverlay);
            emit(buffer, clipped.get(i + 1), normal, packedOverlay);
            emit(buffer, clipped.get(i + 1), normal, packedOverlay);
        }
    }

    private void emit(com.mojang.blaze3d.vertex.VertexConsumer buffer, BroodWombFillClipper.Vertex vertex,
            org.joml.Vector3f normal, int overlay) {
        buffer.addVertex(vertex.x() + normal.x() * 0.0005F, vertex.y() + normal.y() * 0.0005F, vertex.z() + normal.z() * 0.0005F, -1, vertex.u(), vertex.v(), overlay,
                LightTexture.FULL_BRIGHT, normal.x(), normal.y(), normal.z());
    }

}
