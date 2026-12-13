package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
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

public class QueenBeamRenderer extends EntityRenderer<QueenBeamEntity> {
    private static final int SIDES = 14;
    private static final float CORE_RADIUS = 0.42F;
    private static final float GLOW_RADIUS = 1.0F;
    private static final float CORE_REPEAT = 4.0F;
    private static final float GLOW_REPEAT = 6.0F;
    private static final float CORE_SCROLL = 0.2F;
    private static final float GLOW_SCROLL = 0.15F;
    private static final float END_SIZE = 1.5F;
    private static final float END_BACK = 1.5F;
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
        double time = BossClock.renderTime(partialTick);
        float width = entity.width(time);
        if (width <= 0.01F) {
            return;
        }
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 start = entity.fromAt(time).subtract(origin);
        Vec3 axis = entity.toAt(time).subtract(origin).subtract(start);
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
                CORE_RADIUS * width, CORE_REPEAT, -scroll * CORE_SCROLL, look.core(), width);
        drawTube(bufferSource.getBuffer(swirl(look.outer())), pose, (float) length,
                GLOW_RADIUS * width, GLOW_REPEAT, -scroll * GLOW_SCROLL, look.glow(), width);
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
        buffer.addVertex(pose, x, y, z).setColor(color[0] * strength, color[1] * strength, color[2] * strength, 1.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
    }

    static void drawBeamImpact(VertexConsumer vertices, Matrix4f pose, float z, float size) {
        PoseStack endpoint = new PoseStack();
        endpoint.last().pose().set(pose);
        endpoint.translate(0.0D, 0.0D, z);
        endpoint.mulPose(Axis.ZP.rotationDegrees(45.0F));
        endpoint.mulPose(Axis.XP.rotationDegrees(90.0F));
        endpoint.scale(size / 16.0F, size / 16.0F, size / 16.0F);
        endpoint.translate(0.0D, 24.0D, 0.0D);

        Matrix4f modelPose = endpoint.last().pose();
        emitQuadUv(vertices, modelPose,
                new Vec3(-11.0D, 0.0D, -11.0D), new Vec3(11.0D, 0.0D, -11.0D),
                new Vec3(11.0D, 0.0D, 11.0D), new Vec3(-11.0D, 0.0D, 11.0D),
                0.0F, 0.0F, 22.0F / 128.0F, 22.0F / 128.0F);

        endpoint.pushPose();
        endpoint.translate(0.0D, 0.0D, -11.0D);
        endpoint.mulPose(Axis.XP.rotation(0.3927F));
        drawModelPlane(vertices, endpoint.last().pose(), -12, -24, 0, 24, 24, 3, 38);
        endpoint.popPose();
        endpoint.pushPose();
        endpoint.translate(0.0D, 0.0D, -11.0D);
        endpoint.mulPose(Axis.XP.rotation(0.7854F));
        drawModelPlane(vertices, endpoint.last().pose(), -15, -16, 0, 30, 16, 0, 22);
        endpoint.popPose();

        endpoint.pushPose();
        endpoint.translate(0.0D, 0.0D, 11.0D);
        endpoint.mulPose(Axis.XP.rotation(-0.3927F));
        drawModelPlane(vertices, endpoint.last().pose(), -12, -24, 0, 24, 24, 3, 38);
        endpoint.popPose();
        endpoint.pushPose();
        endpoint.translate(0.0D, 0.0D, 11.0D);
        endpoint.mulPose(Axis.XP.rotation(-0.7854F));
        drawModelPlane(vertices, endpoint.last().pose(), -15, -16, 0, 30, 16, 0, 22);
        endpoint.popPose();

        endpoint.pushPose();
        endpoint.translate(11.0D, 0.0D, 0.0D);
        endpoint.mulPose(Axis.ZP.rotation(0.3927F));
        drawModelPlane(vertices, endpoint.last().pose(), 0, -24, -13, 24, 24, 3, 14);
        endpoint.popPose();
        endpoint.pushPose();
        endpoint.translate(11.0D, 0.0D, 0.0D);
        endpoint.mulPose(Axis.ZP.rotation(0.7854F));
        drawModelPlane(vertices, endpoint.last().pose(), 0, -16, -15, 16, 30, 0, -8);
        endpoint.popPose();

        endpoint.pushPose();
        endpoint.translate(-11.0D, 0.0D, 0.0D);
        endpoint.mulPose(Axis.ZP.rotation(-0.3927F));
        drawModelPlane(vertices, endpoint.last().pose(), 0, -24, -12, 24, 24, 3, 14);
        endpoint.popPose();
        endpoint.pushPose();
        endpoint.translate(-11.0D, 0.0D, 0.0D);
        endpoint.mulPose(Axis.ZP.rotation(-0.7854F));
        drawModelPlane(vertices, endpoint.last().pose(), 0, -16, -15, 16, 30, 0, -8);
        endpoint.popPose();
    }

    private static void drawModelPlane(VertexConsumer vertices, Matrix4f pose,
                                       int x, int y, int z, int width, int height, int u, int v) {
        emitQuadUv(vertices, pose,
                new Vec3(x + width, y, z), new Vec3(x, y, z),
                new Vec3(x, y + height, z), new Vec3(x + width, y + height, z),
                (u + width) / 128.0F, v / 128.0F, u / 128.0F, (v + height) / 128.0F);
    }

    private static void emitQuadUv(VertexConsumer vertices, Matrix4f pose,
                                   Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                   float minU, float minV, float maxU, float maxV) {
        impactVertex(vertices, pose, a, minU, minV);
        impactVertex(vertices, pose, b, maxU, minV);
        impactVertex(vertices, pose, c, maxU, maxV);
        impactVertex(vertices, pose, d, minU, maxV);
    }

    private static void impactVertex(VertexConsumer vertices, Matrix4f pose, Vec3 pos, float u, float v) {
        vertices.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(240)
                .setNormal(0.0F, 1.0F, 0.0F);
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
