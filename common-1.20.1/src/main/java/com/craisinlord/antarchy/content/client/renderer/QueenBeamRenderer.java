package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.vfx.QueenChargePainting;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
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
    private static final float CORE_RADIUS = 0.42F;
    private static final float CORE_REPEAT = 4.0F;
    private static final float GLOW_REPEAT = 6.0F;
    private static final float CORE_SCROLL = 0.2F;
    private static final float GLOW_SCROLL = 0.15F;
    private static final float END_SIZE = 1.5F;
    private static final float END_BACK = 1.5F;
    private static final ResourceLocation IMPACT_GEOMETRY = Antarchy.id("geo/beam_impact.geo.json");
    private static final Look RED = new Look("red", new float[]{1.0F, 0.94F, 0.86F}, new float[]{1.0F, 0.23F, 0.14F});
    private static final Look PURPLE = new Look("purple", new float[]{0.94F, 0.85F, 1.0F}, new float[]{0.65F, 0.3F, 1.0F});
    private static final Look BLACK = new Look("black", new float[]{1.0F, 0.89F, 0.93F}, new float[]{0.64F, 0.07F, 0.18F});
    private static final float[] GLIMMER_CORE = {0.3F, 0.82F, 0.84F};
    private static final float[] GLIMMER_GLOW = {0.06F, 0.46F, 0.52F};
    private static final Look GLIMMER_RED = Look.glimmer("red");
    private static final Look GLIMMER_PURPLE = Look.glimmer("purple");
    private static final Look GLIMMER_BLACK = Look.glimmer("black");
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
        double time = BossClock.renderTime(partialTick);
        float width = entity.width(time);
        if (width <= 0.01F) {
            return;
        }
        Vec3 at = entity.getPosition(partialTick);
        Vec3 throat = QueenRenderer.throat(entity.head(), at.add(entity.start(partialTick)), time);
        Vec3 start = throat == null ? entity.start(partialTick) : throat.subtract(at);
        Vec3 axis = entity.end(partialTick).subtract(start);
        double length = axis.length();
        if (length < 0.05D) {
            return;
        }
        Vec3 direction = axis.scale(1.0D / length);
        Look look = look(entity);
        float yaw = (float) Math.atan2(direction.z, direction.x);
        float pitch = (float) Math.acos(Mth.clamp(direction.y, -1.0D, 1.0D));
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - yaw));
        poseStack.mulPose(Axis.XP.rotation(-Mth.HALF_PI + pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
        Matrix4f pose = poseStack.last().pose();
        float scroll = (float) time;
        drawTube(bufferSource.getBuffer(swirl(look.inner())), pose, (float) length,
                CORE_RADIUS * entity.radius() * width, CORE_REPEAT, -scroll * CORE_SCROLL, look.core(), width);
        drawTube(bufferSource.getBuffer(swirl(look.outer())), pose, (float) length,
                entity.radius() * width, GLOW_REPEAT, -scroll * GLOW_SCROLL, look.glow(), width);
        ResourceLocation end = (Mth.floor(time) / 2) % 2 == 0 ? look.endFirst() : look.endSecond();
        drawBeamImpact(bufferSource.getBuffer(BeamRenderTypes.beam(end)), pose, (float) length - END_BACK, END_SIZE * width);
        poseStack.popPose();
    }

    private static RenderType swirl(ResourceLocation texture) {
        return SWIRLS.computeIfAbsent(texture, location -> RenderType.energySwirl(location, 0.0F, 0.0F));
    }

    private static Look look(QueenBeamEntity entity) {
        boolean glimmer = entity.isGlimmerEcho();
        return switch (entity.head()) {
            case RIGHT -> glimmer ? GLIMMER_RED : RED;
            case LEFT -> glimmer ? GLIMMER_PURPLE : PURPLE;
            case CENTER -> glimmer ? GLIMMER_BLACK : BLACK;
        };
    }

    private static void drawTube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll,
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
        return look(entity).inner();
    }

    private record Look(ResourceLocation inner, ResourceLocation outer, ResourceLocation endFirst, ResourceLocation endSecond,
                        float[] core, float[] glow) {
        private Look(String colour, float[] core, float[] glow) {
            this(texture(colour, "inner"), texture(colour, "outer"), texture(colour, "end_1"), texture(colour, "end_2"), core, glow);
        }

        private static Look glimmer(String colour) {
            return new Look(glimmerTexture(colour, "inner"), glimmerTexture(colour, "outer"), glimmerTexture(colour, "end_1"),
                    glimmerTexture(colour, "end_2"), GLIMMER_CORE, GLIMMER_GLOW);
        }

        private static ResourceLocation texture(String colour, String part) {
            return Antarchy.id("textures/entity/queen/queen_" + colour + "_beam_" + part + ".png");
        }

        private static ResourceLocation glimmerTexture(String colour, String part) {
            return GlimmerEchoRendering.texture("queen_" + colour + "_beam_" + part);
        }
    }
}
