package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.vfx.QueenChargePainting;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

public class QueenBeamRenderer extends EntityRenderer<QueenBeamEntity> {
    private static final int SIDES = 14;
    private static final ResourceLocation IMPACT_GEOMETRY = Antarchy.id("geo/beam_impact.geo.json");
    private static final Map<ResourceLocation, RenderType> SWIRLS = new HashMap<>();

    public QueenBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(QueenBeamEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(QueenBeamEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        QueenChargePainting.open(entity);
    }

    static RenderType swirl(ResourceLocation texture) {
        return SWIRLS.computeIfAbsent(texture, location -> RenderType.energySwirl(location, 0.0F, 0.0F));
    }

    static void drawTube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll,
                                 float[] color, float strength) {
        float endV = scroll + length / repeat;
        for (int i = 0; i < SIDES; i++) {
            float a = Mth.TWO_PI * i / SIDES;
            float b = Mth.TWO_PI * (i + 1) / SIDES;
            float ax = Mth.cos(a) * radius;
            float ay = Mth.sin(a) * radius;
            float bx = Mth.cos(b) * radius;
            float by = Mth.sin(b) * radius;
            float u0 = (float) i / SIDES;
            float u1 = (float) (i + 1) / SIDES;
            vertex(buffer, pose, ax, ay, 0.0F, u0, scroll, color, strength);
            vertex(buffer, pose, ax, ay, length, u0, endV, color, strength);
            vertex(buffer, pose, bx, by, length, u1, endV, color, strength);
            vertex(buffer, pose, bx, by, 0.0F, u1, scroll, color, strength);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, float z, float u, float v, float[] color, float strength) {
        buffer.vertex(pose, x, y, z).color(color[0] * strength, color[1] * strength, color[2] * strength, 1.0F).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0.0F, 1.0F, 0.0F).endVertex();
    }

    static void drawBeamImpact(VertexConsumer vertices, Matrix4f pose, float z, float size) {
        BakedGeoModel impact = GeckoLibCache.getBakedModels().get(IMPACT_GEOMETRY);
        if (impact == null) {
            return;
        }
        PoseStack endpoint = new PoseStack();
        endpoint.last().pose().set(pose);
        endpoint.translate(0.0D, 0.0D, z);
        endpoint.mulPose(Axis.ZP.rotationDegrees(45.0F));
        endpoint.mulPose(Axis.XP.rotationDegrees(90.0F));
        endpoint.scale(size, size, size);
        for (GeoBone bone : impact.topLevelBones()) {
            drawImpactBone(vertices, endpoint, bone);
        }
    }

    private static void drawImpactBone(VertexConsumer vertices, PoseStack poseStack, GeoBone bone) {
        poseStack.pushPose();
        RenderUtils.prepMatrixForBone(poseStack, bone);
        for (GeoCube cube : bone.getCubes()) {
            poseStack.pushPose();
            RenderUtils.translateToPivotPoint(poseStack, cube);
            RenderUtils.rotateMatrixAroundCube(poseStack, cube);
            RenderUtils.translateAwayFromPivotPoint(poseStack, cube);
            Matrix4f pose = poseStack.last().pose();
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                for (GeoVertex corner : quad.vertices()) {
                    impactVertex(vertices, pose, corner);
                }
            }
            poseStack.popPose();
        }
        for (GeoBone child : bone.getChildBones()) {
            drawImpactBone(vertices, poseStack, child);
        }
        poseStack.popPose();
    }

    private static void impactVertex(VertexConsumer vertices, Matrix4f pose, GeoVertex corner) {
        vertices.vertex(pose, corner.position().x(), corner.position().y(), corner.position().z())
                .color(1.0F, 1.0F, 1.0F, 1.0F).uv(corner.texU(), corner.texV())
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(240)
                .normal(0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(QueenBeamEntity entity) {
        return TextureAtlas.LOCATION_PARTICLES;
    }
}
