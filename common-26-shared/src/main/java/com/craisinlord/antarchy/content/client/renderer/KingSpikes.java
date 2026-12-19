package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

final class KingSpikes {
    private static final Identifier GEOMETRY = Antarchy.id("ice_spike");
    private static final Identifier TEXTURE = Antarchy.id("textures/entity/king/ice_spike.png");
    private static final String BONE = "ice_spike";
    private static final int CUBES = 5;
    private static final int PER_VERTEX = 8;
    private static BakedGeoModel baked;
    private static float[] mesh = {};

    private final List<Spike> spikes = new ArrayList<>();
    private final int light;

    private record Spike(float x, float y, float z, float wide, float tall) {
    }

    KingSpikes(int light) {
        this.light = light;
        BakedGeoModel model = GeckoLibResources.getBakedModels().getModel(GEOMETRY);
        if (model != null && model != baked) {
            baked = model;
            mesh = model.getBone(BONE).map(KingSpikes::bake).orElse(new float[0]);
        }
    }

    void put(double x, double y, double z, double wide, double tall) {
        this.spikes.add(new Spike((float) x, (float) y, (float) z, (float) wide, (float) tall));
    }

    void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        if (!this.spikes.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), this::draw);
        }
    }

    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (Spike spike : this.spikes) {
            for (int i = 0; i < mesh.length; i += PER_VERTEX) {
                buffer.addVertex(pose, spike.x() + mesh[i] * spike.wide(), spike.y() + mesh[i + 1] * spike.tall(), spike.z() + mesh[i + 2] * spike.wide())
                        .setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(mesh[i + 3], mesh[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(this.light)
                        .setNormal(pose, mesh[i + 5], mesh[i + 6], mesh[i + 7]);
            }
        }
    }

    private static float[] bake(GeoBone bone) {
        if (!(bone instanceof CuboidGeoBone cuboid)) {
            return new float[0];
        }
        List<GeoCube> cubes = new ArrayList<>(List.of(cuboid.cubes));
        cubes.sort(Comparator.comparingDouble(cube -> -cube.size().x * cube.size().y * cube.size().z));
        List<Float> values = new ArrayList<>();
        for (GeoCube cube : cubes.subList(0, Math.min(CUBES, cubes.size()))) {
            PoseStack stack = new PoseStack();
            cube.translateToPivotPoint(stack);
            cube.rotate(stack);
            cube.translateAwayFromPivotPoint(stack);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                Vector3f normal = stack.last().transformNormal(quad.normalX(), quad.normalY(), quad.normalZ(), new Vector3f());
                for (GeoVertex corner : quad.vertices()) {
                    Vector3f at = stack.last().pose().transformPosition(corner.posX(), corner.posY(), corner.posZ(), new Vector3f());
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
