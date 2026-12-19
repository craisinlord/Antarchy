package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.brood.BroodBirth;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity> {
    private boolean hostile;
    private int eggs;
    private boolean fillPass;
    private float fillHeight;
    private Matrix4f blockInverse;
    private final BroodWombUnborn unborn = new BroodWombUnborn();
    private boolean hollow;
    private boolean core;
    private float eggSwell;
    private static final ResourceLocation RED_FILL = Antarchy.id("textures/block/brood_womb_ready.png");
    private static final ResourceLocation GREEN_FILL = Antarchy.id("textures/block/brood_womb_green_ready.png");

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(new BroodWombModel());
    }

    public AABB getRenderBoundingBox(BroodWombBlockEntity womb) {
        BlockPos pos = womb.getBlockPos();
        if (womb.birth(0.0F) != null) {
            return new AABB(pos).inflate(12.0D, 8.0D, 12.0D);
        }
        return new AABB(pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D, pos.getX() + 1.25D, pos.getY() + 2.85D, pos.getZ() + 1.25D);
    }

    @Override
    public RenderType getRenderType(BroodWombBlockEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    public void defaultRender(PoseStack poseStack, BroodWombBlockEntity womb, MultiBufferSource bufferSource, @Nullable RenderType renderType,
            @Nullable VertexConsumer buffer, float yaw, float partialTick, int packedLight) {
        BroodBirth birth = womb.birth(partialTick);
        if (birth != null) {
            this.unborn.draw(womb, birth, partialTick, poseStack, bufferSource, packedLight);
        }
        super.defaultRender(poseStack, womb, bufferSource, renderType, buffer, yaw, partialTick, packedLight);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, BroodWombBlockEntity womb,
            BakedGeoModel model, @Nullable RenderType renderType,
            MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay,
            float red, float green, float blue, float alpha) {
        if (!isReRender) {
            this.hostile = womb.hostile();
            BroodBirth birth = womb.birth(partialTick);
            this.hollow = birth != null && birth.insideSac();
            this.eggs = womb.eggs() - (birth != null && birth.fromEgg() && birth.flying() ? 1 : 0);
            this.eggSwell = birth == null ? 1.0F : birth.eggSwell();
            this.blockInverse = new Matrix4f(poseStack.last().pose()).invert();
            this.fillHeight = womb.renderedProgress(partialTick) * 22F / 16F;
        }
        super.actuallyRender(poseStack, womb, model, renderType, buffers, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender && this.fillHeight > 0) {
            RenderType fillType = RenderType.entityTranslucent(this.hostile ? RED_FILL : GREEN_FILL);
            this.fillPass = true;
            try {
                super.actuallyRender(poseStack, womb, model, fillType, buffers, buffers.getBuffer(fillType), true,
                        partialTick, LightTexture.FULL_BRIGHT, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
            } finally {
                this.fillPass = false;
            }
        }
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone,
            VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (this.fillPass && !bone.getName().equals("inside")) { return; }
        this.core = bone.getName().equals("inside") || bone.getName().equals("inner_mouth");
        int egg = bone.getName().startsWith("egg_") ? bone.getName().charAt(4) - '0' : 0;
        if (egg > this.eggs) { return; }
        boolean swelling = egg > 0 && egg == this.eggs && this.eggSwell != 1.0F;
        if (swelling) {
            poseStack.pushPose();
            poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
            poseStack.scale(this.eggSwell, this.eggSwell, this.eggSwell);
            poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        if (swelling) {
            poseStack.popPose();
        }
    }

    @Override
    public void createVerticesOfQuad(GeoQuad quad,
            Matrix4f pose, Vector3f normal, VertexConsumer buffer,
            int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (this.hollow && this.core
                && pose.transformPosition(new Vector3f(quad.vertices()[0].position())).dot(normal) < 0.0F) {
            return;
        }
        if (!this.fillPass) {
            super.createVerticesOfQuad(quad, pose, normal, buffer, packedLight, packedOverlay,
                    red, green, blue, alpha);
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
        List<BroodWombFillClipper.Vertex> vertices = new ArrayList<>(4);
        for (var vertex : quad.vertices()) {
            var position = pose.transformPosition(new Vector3f(vertex.position()));
            float height = this.blockInverse.transformPosition(new Vector3f(position)).y();
            vertices.add(new BroodWombFillClipper.Vertex(position.x(), position.y(), position.z(),
                    vertex.texU(), vertex.texV(), height));
        }
        var clipped = BroodWombFillClipper.below(vertices, this.fillHeight);
        if (clipped.size() == 4) {
            clipped.forEach(vertex -> emit(buffer, vertex, normal, packedOverlay));
            return;
        }
        for (int i = 1; i + 1 < clipped.size(); i++) {
            emit(buffer, clipped.get(0), normal, packedOverlay);
            emit(buffer, clipped.get(i), normal, packedOverlay);
            emit(buffer, clipped.get(i + 1), normal, packedOverlay);
            emit(buffer, clipped.get(i + 1), normal, packedOverlay);
        }
    }

    private void emit(VertexConsumer buffer, BroodWombFillClipper.Vertex vertex,
            Vector3f normal, int overlay) {
        buffer.vertex(vertex.x() + normal.x() * 0.0005F, vertex.y() + normal.y() * 0.0005F, vertex.z() + normal.z() * 0.0005F)
                .color(255, 255, 255, 255).uv(vertex.u(), vertex.v()).overlayCoords(overlay)
                .uv2(LightTexture.FULL_BRIGHT).normal(normal.x(), normal.y(), normal.z()).endVertex();
    }
}
