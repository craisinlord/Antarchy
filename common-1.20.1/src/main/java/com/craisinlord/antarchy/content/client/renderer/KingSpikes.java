package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

final class KingSpikes {
    private static final ResourceLocation GEOMETRY = Antarchy.id("geo/ice_spike.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/king/ice_spike.png");
    private static final String BONE = "ice_spike";
    private static final int CUBES = 5;
    private static final int PER_VERTEX = 8;
    private static BakedGeoModel baked;
    private static float[] mesh = {};

    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;
    private final int light;

    KingSpikes(PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        this.pose = pose;
        this.buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.light = light;
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(GEOMETRY);
        if (model != null && model != baked) {
            baked = model;
            mesh = model.getBone(BONE).map(KingSpikes::bake).orElse(new float[0]);
        }
    }

    void put(double x, double y, double z, double wide, double tall) {
        for (int i = 0; i < mesh.length; i += PER_VERTEX) {
            this.buffer.vertex(this.pose.pose(), (float) (x + mesh[i] * wide), (float) (y + mesh[i + 1] * tall), (float) (z + mesh[i + 2] * wide))
                    .color(1.0F, 1.0F, 1.0F, 1.0F).uv(mesh[i + 3], mesh[i + 4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(this.light)
                    .normal(this.pose.normal(), mesh[i + 5], mesh[i + 6], mesh[i + 7]).endVertex();
        }
    }

    private static float[] bake(GeoBone bone) {
        List<GeoCube> cubes = new ArrayList<>(bone.getCubes());
        cubes.sort(Comparator.comparingDouble(cube -> -cube.size().x * cube.size().y * cube.size().z));
        List<Float> values = new ArrayList<>();
        for (GeoCube cube : cubes.subList(0, Math.min(CUBES, cubes.size()))) {
            PoseStack stack = new PoseStack();
            RenderUtils.translateToPivotPoint(stack, cube);
            RenderUtils.rotateMatrixAroundCube(stack, cube);
            RenderUtils.translateAwayFromPivotPoint(stack, cube);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                Vector3f normal = stack.last().normal().transform(quad.normal(), new Vector3f());
                for (GeoVertex corner : quad.vertices()) {
                    Vector3f at = stack.last().pose().transformPosition(corner.position(), new Vector3f());
                    values.addAll(List.of(at.x, at.y, at.z, corner.texU(), corner.texV(), normal.x, normal.y, normal.z));
                }
            }
        }
        float[] mesh = new float[values.size()];
        for (int i = 0; i < mesh.length; i++) {
            mesh[i] = values.get(i);
        }
        return mesh;
    }
}
