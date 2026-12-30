package com.craisinlord.antarchy.content.client.renderer.clouds;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.client.ElythiaWind;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

public final class ElythiaCloudRenderer {
    private static final ResourceLocation WHITE_TEXTURE = new ResourceLocation("textures/misc/white.png");
    private static final double DRIFT_PER_TICK = 0.03D;
    private static final float MIN_CLOUD_RANGE = 512.0F;
    private static final float FOG_START_FRACTION = 0.65F;
    private static final float SOFT_PUFF_WIDTH = 13.0F;
    private static final float SOFT_PUFF_HEIGHT = 7.0F;
    private static final float SOFT_VERTICAL_SPREAD = 1.5F;
    private static final int SECTION_CELLS = 32;
    private static final float CLEARING_DIM = 0.3F;
    private static final int SECTION_BATCH = 8;
    private static final ConcurrentLinkedQueue<BufferBuilder> BUILDERS = new ConcurrentLinkedQueue<>();

    private static final Layer[] LAYERS = {
            new Layer(ElythiaCloudField.LOW, 240.0F, 0.8D, 0.0D, 0.8F, true),
            new Layer(ElythiaCloudField.MID, 320.0F, 1.2D, 20.0D, 0.8F, true),
            new Layer(ElythiaCloudField.HIGH, 510.0F, 2.0D, 40.0D, 0.7F, true)
    };

    private ElythiaCloudRenderer() {
    }

    public static void render(
            Minecraft minecraft,
            ClientLevel level,
            PoseStack poseStack,
            Matrix4f projectionMatrix,
            float partialTick,
            double camX,
            double camY,
            double camZ
    ) {
        CloudStatus status = minecraft.options.getCloudsType();
        if (status == CloudStatus.OFF) {
            return;
        }

        boolean anyReady = false;
        for (Layer layer : LAYERS) {
            anyReady |= layer.sections() != null;
        }
        if (!anyReady) {
            return;
        }

        Matrix4f modelViewMatrix = new Matrix4f(poseStack.last().pose());
        Vec3 cloudColor = level.getCloudColor(partialTick);
        double time = level.getGameTime() + (double) partialTick;
        double[] wind = ElythiaWind.displacement(time);
        float terrainFogStart = RenderSystem.getShaderFogStart();
        float terrainFogEnd = RenderSystem.getShaderFogEnd();
        float cloudRange = Math.max(terrainFogEnd, MIN_CLOUD_RANGE);
        float depthFar = minecraft.gameRenderer.getDepthFar();
        FrustumIntersection frustum = new FrustumIntersection(new Matrix4f(projectionMatrix).mul(modelViewMatrix));

        FogRenderer.levelFogColor();
        poseStack.pushPose();
        List<ElythiaSoftCloudPass.Draw> softDraws = new ArrayList<>();
        boolean softEnabled = AntarchySettings.elythiaSoftCloudsEnabled() && ElythiaSoftCloudPass.supported();
        ElythiaGiantCloudRenderer.render(minecraft, poseStack, projectionMatrix, level, cloudColor, status, wind,
                camX, camY, camZ, partialTick, terrainFogEnd, softEnabled, softDraws);
        float clearing = ElythiaGiantCloudRenderer.clearing();

        for (int pass = status == CloudStatus.FANCY ? 0 : 1; pass < 2; pass++) {
            setupCloudPass(pass);
            ShaderInstance shader = RenderSystem.getShader();
            if (shader != null) {
                for (Layer layer : LAYERS) {
                    float visibility = layer.visibility(clearing);
                    if (!layer.soft() && visibility > 0.0F) {
                        RenderSystem.setShaderColor((float) cloudColor.x, (float) cloudColor.y, (float) cloudColor.z, visibility);
                        drawLayerWithFog(layer, poseStack, projectionMatrix, shader, frustum, wind, camX, camY, camZ,
                                terrainFogEnd, cloudRange, depthFar);
                    }
                }
            }
            clearCloudPass();
        }

        for (Layer layer : LAYERS) {
            float visibility = layer.visibility(clearing);
            if (layer.soft() && visibility > 0.0F) {
                collectSoftDraws(layer, softDraws, visibility, frustum, wind, camX, camY, camZ, terrainFogEnd, cloudRange, depthFar);
            }
        }
        if (!softDraws.isEmpty()) {
            float[] shaderFog = RenderSystem.getShaderFogColor();
            double sunAngle = level.getTimeOfDay(partialTick) * Math.PI * 2.0D;
            float sunEast = (float) (0.5D - 0.5D * Math.sin(sunAngle));
            float sunStrength = Mth.clamp((float) Math.cos(sunAngle) * 3.0F + 0.3F, 0.0F, 0.85F);
            ElythiaSoftCloudPass.render(softDraws, modelViewMatrix, projectionMatrix, new ElythiaSoftCloudPass.Frame(
                    cloudColor, new float[]{shaderFog[0], shaderFog[1], shaderFog[2]}, sunEast, sunStrength,
                    ElythiaGiantCloudRenderer.clearingData(), ElythiaGiantCloudRenderer.clearingCount(), clearing));
        }

        RenderSystem.setShaderFogStart(terrainFogStart);
        RenderSystem.setShaderFogEnd(terrainFogEnd);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    static void setupCloudPass(int pass) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorNormalShader);
        RenderSystem.setShaderTexture(0, WHITE_TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA
        );
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        boolean color = pass != 0;
        RenderSystem.colorMask(color, color, color, color);
    }

    static void clearCloudPass() {
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    static BufferBuilder acquireBuilder() {
        BufferBuilder builder = BUILDERS.poll();
        return builder != null ? builder : new BufferBuilder(1 << 16);
    }

    static void releaseBuilder(BufferBuilder builder) {
        if (builder.building()) {
            try {
                BufferBuilder.RenderedBuffer rendered = builder.endOrDiscardIfEmpty();
                if (rendered != null) {
                    rendered.release();
                }
            } catch (RuntimeException exception) {
                return;
            }
        }
        builder.discard();
        BUILDERS.offer(builder);
    }

    private static void drawLayerWithFog(
            Layer layer,
            PoseStack poseStack,
            Matrix4f projectionMatrix,
            ShaderInstance shader,
            FrustumIntersection frustum,
            double[] wind,
            double camX,
            double camY,
            double camZ,
            float terrainFogEnd,
            float cloudRange,
            float depthFar
    ) {
        List<Section> sections = layer.sections();
        if (sections == null) {
            return;
        }
        float vertical = (float) Math.abs(layer.baseY + layer.thickness() * 0.5F - camY);
        float fogEnd = Math.min(Math.max(terrainFogEnd, vertical + cloudRange), horizonLimit(depthFar, vertical));
        RenderSystem.setShaderFogStart(fogEnd * FOG_START_FRACTION);
        RenderSystem.setShaderFogEnd(fogEnd);
        forEachSection(layer, sections, frustum, wind, camX, camY, camZ, Math.min(fogEnd, depthFar),
                (section, originX, originY, originZ) -> {
                    poseStack.pushPose();
                    poseStack.translate(originX, originY, originZ);
                    section.buffer().bind();
                    section.buffer().drawWithShader(poseStack.last().pose(), projectionMatrix, shader);
                    poseStack.popPose();
                });
    }

    private static void collectSoftDraws(
            Layer layer,
            List<ElythiaSoftCloudPass.Draw> draws,
            float visibility,
            FrustumIntersection frustum,
            double[] wind,
            double camX,
            double camY,
            double camZ,
            float terrainFogEnd,
            float cloudRange,
            float depthFar
    ) {
        List<Section> sections = layer.sections();
        if (sections == null) {
            return;
        }
        float vertical = (float) Math.abs(layer.baseY + layer.thickness() * 0.5F - camY);
        float fogEnd = Math.min(Math.max(terrainFogEnd, vertical + cloudRange), horizonLimit(depthFar, vertical));
        forEachSection(layer, sections, frustum, wind, camX, camY, camZ, Math.min(fogEnd, depthFar),
                (section, originX, originY, originZ) -> draws.add(
                        new ElythiaSoftCloudPass.Draw(section.buffer(), originX, originY, originZ, fogEnd, visibility,
                                ElythiaSoftCloudPass.NO_GROWTH_LIMIT, true)));
    }

    private static float horizonLimit(float depthFar, float vertical) {
        float reach = depthFar * 0.9F;
        return (float) Math.sqrt(Math.max(reach * reach - vertical * vertical, reach * reach * 0.04F));
    }

    private interface SectionConsumer {
        void accept(Section section, float originX, float originY, float originZ);
    }

    private record Section(VertexBuffer buffer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    }

    private record SectionMesh(BufferBuilder.RenderedBuffer data, BufferBuilder builder, float minX, float minY, float minZ,
                               float maxX, float maxY, float maxZ) {
    }

    public static void releaseAll() {
        for (Layer layer : LAYERS) {
            layer.release();
        }
        ElythiaGiantCloudRenderer.releaseAll();
    }

    private static void forEachSection(Layer layer, List<Section> sections, FrustumIntersection frustum, double[] wind,
                                       double camX, double camY, double camZ, float range, SectionConsumer consumer) {
        double span = layer.span();
        double cos = Math.cos(layer.windOffset);
        double sin = Math.sin(layer.windOffset);
        double scale = DRIFT_PER_TICK * layer.speed;
        double driftX = ((wind[0] * cos - wind[1] * sin) * scale) % span;
        double driftZ = ((wind[0] * sin + wind[1] * cos) * scale) % span;
        double patternX = camX - driftX;
        double patternZ = camZ - driftZ;
        int tileX = Mth.floor(patternX / span);
        int tileZ = Mth.floor(patternZ / span);
        float offsetY = (float) (layer.baseY - camY);
        double maxDistanceSq = (double) range * range;
        float boundsMinX = Float.MAX_VALUE;
        float boundsMinY = Float.MAX_VALUE;
        float boundsMinZ = Float.MAX_VALUE;
        float boundsMaxX = -Float.MAX_VALUE;
        float boundsMaxY = -Float.MAX_VALUE;
        float boundsMaxZ = -Float.MAX_VALUE;
        for (Section section : sections) {
            boundsMinX = Math.min(boundsMinX, section.minX());
            boundsMinY = Math.min(boundsMinY, section.minY());
            boundsMinZ = Math.min(boundsMinZ, section.minZ());
            boundsMaxX = Math.max(boundsMaxX, section.maxX());
            boundsMaxY = Math.max(boundsMaxY, section.maxY());
            boundsMaxZ = Math.max(boundsMaxZ, section.maxZ());
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                double originX = (tileX + dx) * span - patternX;
                double originZ = (tileZ + dz) * span - patternZ;
                double tileNearX = Mth.clamp(0.0D, originX, originX + span);
                double tileNearZ = Mth.clamp(0.0D, originZ, originZ + span);
                if (tileNearX * tileNearX + tileNearZ * tileNearZ > maxDistanceSq) {
                    continue;
                }
                if (!frustum.testAab((float) (originX + boundsMinX), offsetY + boundsMinY, (float) (originZ + boundsMinZ),
                        (float) (originX + boundsMaxX), offsetY + boundsMaxY, (float) (originZ + boundsMaxZ))) {
                    continue;
                }
                for (Section section : sections) {
                    double minX = originX + section.minX();
                    double maxX = originX + section.maxX();
                    double minZ = originZ + section.minZ();
                    double maxZ = originZ + section.maxZ();
                    double nearX = Mth.clamp(0.0D, minX, maxX);
                    double nearZ = Mth.clamp(0.0D, minZ, maxZ);
                    if (nearX * nearX + nearZ * nearZ > maxDistanceSq) {
                        continue;
                    }
                    if (!frustum.testAab((float) minX, offsetY + section.minY(), (float) minZ, (float) maxX, offsetY + section.maxY(), (float) maxZ)) {
                        continue;
                    }
                    consumer.accept(section, (float) originX, offsetY, (float) originZ);
                }
            }
        }
    }

    private static int sectionCount(ElythiaCloudField field) {
        int columns = (field.size() + SECTION_CELLS - 1) / SECTION_CELLS;
        return columns * columns;
    }

    private static List<SectionMesh> buildSectionMeshes(ElythiaCloudField field, float alpha, boolean soft, int from, int to) {
        int n = field.size();
        int columns = (n + SECTION_CELLS - 1) / SECTION_CELLS;
        float cellWidth = field.spec().cellWidth();
        float cellHeight = field.spec().cellHeight();
        float horizontalPad;
        float minY;
        float maxY;
        if (soft) {
            horizontalPad = SOFT_PUFF_WIDTH * (cellWidth / 6.0F) + cellWidth;
            minY = -SOFT_PUFF_HEIGHT;
            maxY = Math.max(1, field.spec().maxHeight()) * cellHeight * SOFT_VERTICAL_SPREAD + SOFT_PUFF_HEIGHT;
        } else {
            horizontalPad = 0.0F;
            minY = -1.0F;
            maxY = field.spec().maxHeight() * cellHeight + 1.0F;
        }
        List<SectionMesh> meshes = new ArrayList<>();
        try {
            for (int index = from; index < to; index++) {
                int x0 = (index % columns) * SECTION_CELLS;
                int z0 = (index / columns) * SECTION_CELLS;
                int x1 = Math.min(n, x0 + SECTION_CELLS);
                int z1 = Math.min(n, z0 + SECTION_CELLS);
                BufferBuilder builder = acquireBuilder();
                BufferBuilder.RenderedBuffer data;
                try {
                    data = soft ? buildSoftMesh(builder, field, x0, z0, x1, z1) : buildMesh(builder, field, alpha, x0, z0, x1, z1);
                } catch (RuntimeException exception) {
                    releaseBuilder(builder);
                    throw exception;
                }
                if (data == null) {
                    releaseBuilder(builder);
                    continue;
                }
                meshes.add(new SectionMesh(data, builder,
                        x0 * cellWidth - horizontalPad, minY, z0 * cellWidth - horizontalPad,
                        x1 * cellWidth + horizontalPad, maxY, z1 * cellWidth + horizontalPad));
            }
        } catch (RuntimeException exception) {
            releaseMeshes(meshes);
            throw exception;
        }
        return meshes;
    }

    private static List<Section> uploadSections(List<SectionMesh> meshes) {
        List<Section> sections = new ArrayList<>(meshes.size());
        int uploaded = 0;
        try {
            for (SectionMesh mesh : meshes) {
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                sections.add(new Section(buffer, mesh.minX(), mesh.minY(), mesh.minZ(), mesh.maxX(), mesh.maxY(), mesh.maxZ()));
                buffer.bind();
                buffer.upload(mesh.data());
                VertexBuffer.unbind();
                uploaded++;
                releaseBuilder(mesh.builder());
            }
        } catch (RuntimeException exception) {
            closeSections(sections);
            if (uploaded < meshes.size()) {
                releaseBuilder(meshes.get(uploaded).builder());
                releaseMeshes(meshes.subList(uploaded + 1, meshes.size()));
            }
            throw exception;
        }
        return sections;
    }

    private static void releaseMeshes(List<SectionMesh> meshes) {
        for (SectionMesh mesh : meshes) {
            mesh.data().release();
            releaseBuilder(mesh.builder());
        }
    }

    private static void closeSections(@Nullable List<Section> sections) {
        if (sections == null) {
            return;
        }
        for (Section section : sections) {
            section.buffer().close();
        }
    }

    @Nullable
    private static BufferBuilder.RenderedBuffer buildMesh(BufferBuilder builder, ElythiaCloudField field, float alpha, int startX, int startZ, int endX, int endZ) {
        float cellWidth = field.spec().cellWidth();
        float cellHeight = field.spec().cellHeight();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);

        for (int z = startZ; z < endZ; z++) {
            int x = startX;
            while (x < endX) {
                int height = field.height(x, z);
                if (height == 0) {
                    x++;
                    continue;
                }
                int end = x;
                while (end + 1 < endX && field.height(end + 1, z) == height) {
                    end++;
                }
                float x0 = x * cellWidth;
                float x1 = (end + 1) * cellWidth;
                float z0 = z * cellWidth;
                float z1 = z0 + cellWidth;
                float top = height * cellHeight;
                quad(builder, 1.0F, alpha, 0.0F, 1.0F, 0.0F,
                        x0, top, z0, x0, top, z1, x1, top, z1, x1, top, z0);
                quad(builder, 0.7F, alpha, 0.0F, -1.0F, 0.0F,
                        x0, 0.0F, z0, x1, 0.0F, z0, x1, 0.0F, z1, x0, 0.0F, z1);
                x = end + 1;
            }
        }

        for (int z = startZ; z < endZ; z++) {
            for (int x = startX; x < endX; x++) {
                int height = field.height(x, z);
                if (height == 0) {
                    continue;
                }
                float x0 = x * cellWidth;
                float x1 = x0 + cellWidth;
                float z0 = z * cellWidth;
                float z1 = z0 + cellWidth;
                float top = height * cellHeight;

                float west = field.height(x - 1, z) * cellHeight;
                if (west < top) {
                    quad(builder, 0.9F, alpha, -1.0F, 0.0F, 0.0F,
                            x0, west, z0, x0, west, z1, x0, top, z1, x0, top, z0);
                }
                float east = field.height(x + 1, z) * cellHeight;
                if (east < top) {
                    quad(builder, 0.9F, alpha, 1.0F, 0.0F, 0.0F,
                            x1, east, z0, x1, top, z0, x1, top, z1, x1, east, z1);
                }
                float north = field.height(x, z - 1) * cellHeight;
                if (north < top) {
                    quad(builder, 0.8F, alpha, 0.0F, 0.0F, -1.0F,
                            x0, north, z0, x0, top, z0, x1, top, z0, x1, north, z0);
                }
                float south = field.height(x, z + 1) * cellHeight;
                if (south < top) {
                    quad(builder, 0.8F, alpha, 0.0F, 0.0F, 1.0F,
                            x0, south, z1, x1, south, z1, x1, top, z1, x0, top, z1);
                }
            }
        }

        return builder.endOrDiscardIfEmpty();
    }

    @Nullable
    private static BufferBuilder.RenderedBuffer buildSoftMesh(BufferBuilder builder, ElythiaCloudField field, int startX, int startZ, int endX, int endZ) {
        float cellWidth = field.spec().cellWidth();
        float cellHeight = field.spec().cellHeight();
        float maxThickness = Math.max(1, field.spec().maxHeight()) * cellHeight * SOFT_VERTICAL_SPREAD;
        float puffScale = cellWidth / 6.0F;
        float minShape = field.spec().kind() == ElythiaCloudField.Kind.WISP ? 0.7F : 0.0F;
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        for (int z = startZ; z < endZ; z++) {
            for (int x = startX; x < endX; x++) {
                int height = field.height(x, z);
                if (height == 0) {
                    continue;
                }
                float density = neighbourhoodDensity(field, x, z);
                float shapeScale = Math.max(minShape, 0.45F + 0.75F * smoothstep(density));
                float px = (x + cellHash(x, z, 0x51L)) * cellWidth;
                float pz = (z + cellHash(x, z, 0x52L)) * cellWidth;
                float column = height * cellHeight * SOFT_VERTICAL_SPREAD;
                float py = cellHash(x, z, 0x53L) * column * (0.4F + 0.6F * density);
                float sizeVariation = 0.75F + 0.5F * cellHash(x, z, 0x54L);
                float halfWidth = SOFT_PUFF_WIDTH * 0.5F * shapeScale * sizeVariation * puffScale;
                float halfHeight = SOFT_PUFF_HEIGHT * 0.5F * (0.6F + 0.4F * shapeScale) * sizeVariation;
                float heightFactor = Mth.clamp((py + halfHeight * 0.5F) / maxThickness, 0.0F, 1.0F);
                softCube(builder, px - halfWidth, py - halfHeight, pz - halfWidth,
                        px + halfWidth, py + halfHeight, pz + halfWidth, heightFactor);
            }
        }
        return builder.endOrDiscardIfEmpty();
    }

    private static void softCube(BufferBuilder builder, float x0, float y0, float z0, float x1, float y1, float z1, float height) {
        float ambient = 0.5F + 0.5F * height;
        softQuad(builder, ambient, 0.0F, 1.0F, 0.0F, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        softQuad(builder, ambient, 0.0F, -1.0F, 0.0F, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        softQuad(builder, ambient, -1.0F, 0.0F, 0.0F, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        softQuad(builder, ambient, 1.0F, 0.0F, 0.0F, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        softQuad(builder, ambient, 0.0F, 0.0F, -1.0F, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        softQuad(builder, ambient, 0.0F, 0.0F, 1.0F, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void softQuad(BufferBuilder builder, float ambient, float normalX, float normalY, float normalZ,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float dx, float dy, float dz) {
        builder.vertex(ax, ay, az).uv(0.5F, 0.5F).color(ambient, 1.0F, 1.0F, 1.0F).normal(normalX, normalY, normalZ).endVertex();
        builder.vertex(bx, by, bz).uv(0.5F, 0.5F).color(ambient, 1.0F, 1.0F, 1.0F).normal(normalX, normalY, normalZ).endVertex();
        builder.vertex(cx, cy, cz).uv(0.5F, 0.5F).color(ambient, 1.0F, 1.0F, 1.0F).normal(normalX, normalY, normalZ).endVertex();
        builder.vertex(dx, dy, dz).uv(0.5F, 0.5F).color(ambient, 1.0F, 1.0F, 1.0F).normal(normalX, normalY, normalZ).endVertex();
    }

    private static float neighbourhoodDensity(ElythiaCloudField field, int x, int z) {
        int filled = 0;
        int total = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                total++;
                if (field.height(x + dx, z + dz) > 0) {
                    filled++;
                }
            }
        }
        return filled / (float) total;
    }

    private static float smoothstep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float cellHash(int x, int z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 40) * 0x1.0p-24F;
    }

    private static void quad(
            BufferBuilder builder,
            float shade,
            float alpha,
            float normalX,
            float normalY,
            float normalZ,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz
    ) {
        vertex(builder, ax, ay, az, shade, alpha, normalX, normalY, normalZ);
        vertex(builder, bx, by, bz, shade, alpha, normalX, normalY, normalZ);
        vertex(builder, cx, cy, cz, shade, alpha, normalX, normalY, normalZ);
        vertex(builder, dx, dy, dz, shade, alpha, normalX, normalY, normalZ);
    }

    private static void vertex(BufferBuilder builder, float x, float y, float z, float shade, float alpha,
                               float normalX, float normalY, float normalZ) {
        builder.vertex(x, y, z)
                .uv(0.5F, 0.5F)
                .color(shade, shade, shade, alpha)
                .normal(normalX, normalY, normalZ)
                .endVertex();
    }

    private static final class Layer {
        private final ElythiaCloudField.Spec spec;
        private final float baseY;
        private final double speed;
        private final double windOffset;
        private final float alpha;
        private final boolean softCapable;
        @Nullable
        private CompletableFuture<ElythiaCloudField> pending;
        @Nullable
        private ElythiaCloudField field;
        @Nullable
        private List<Section> sections;
        @Nullable
        private CompletableFuture<List<SectionMesh>> pendingMeshes;
        private boolean pendingMeshesSoft;
        private int pendingMeshesNext;
        @Nullable
        private List<Section> stagedSections;
        private boolean built;
        private boolean builtSoft;

        private Layer(ElythiaCloudField.Spec spec, float baseY, double speed, double windOffsetDegrees, float alpha, boolean softCapable) {
            this.spec = spec;
            this.baseY = baseY;
            this.speed = speed;
            this.windOffset = Math.toRadians(windOffsetDegrees);
            this.alpha = alpha;
            this.softCapable = softCapable;
        }

        private double span() {
            return (double) this.spec.size() * this.spec.cellWidth();
        }

        private float thickness() {
            return this.spec.maxHeight() * this.spec.cellHeight();
        }

        private float visibility(float clearing) {
            return 1.0F - CLEARING_DIM * clearing;
        }

        private boolean soft() {
            return this.built && this.builtSoft;
        }

        @Nullable
        private List<Section> sections() {
            boolean wantSoft = this.softCapable && AntarchySettings.elythiaSoftCloudsEnabled() && ElythiaSoftCloudPass.supported();
            if (this.built && this.builtSoft == wantSoft) {
                return this.sections;
            }
            if (this.field == null) {
                if (this.pending == null) {
                    ElythiaCloudField.Spec spec = this.spec;
                    this.pending = CompletableFuture.supplyAsync(() -> ElythiaCloudField.generate(spec));
                }
                if (!this.pending.isDone()) {
                    return null;
                }
                try {
                    this.field = this.pending.join();
                } catch (RuntimeException exception) {
                    Antarchy.LOGGER.error("Failed to generate Elythia cloud layer {}", this.spec.name(), exception);
                    this.built = true;
                    this.builtSoft = wantSoft;
                    this.pending = null;
                    return null;
                }
                this.pending = null;
            }
            if (this.pendingMeshes == null || this.pendingMeshesSoft != wantSoft) {
                this.discardPendingMeshes();
                this.pendingMeshesSoft = wantSoft;
                this.stagedSections = new ArrayList<>();
                this.startMeshBatch(0);
            }
            if (!this.pendingMeshes.isDone()) {
                return this.built ? this.sections : null;
            }
            List<SectionMesh> meshes;
            try {
                meshes = this.pendingMeshes.join();
            } catch (RuntimeException exception) {
                Antarchy.LOGGER.error("Failed to build Elythia cloud layer {}", this.spec.name(), exception);
                meshes = null;
            }
            this.pendingMeshes = null;
            List<Section> staged = this.stagedSections;
            if (meshes == null) {
                closeSections(staged);
                staged = null;
            } else {
                try {
                    staged.addAll(uploadSections(meshes));
                } catch (RuntimeException exception) {
                    Antarchy.LOGGER.error("Failed to upload Elythia cloud layer {}", this.spec.name(), exception);
                    closeSections(staged);
                    staged = null;
                }
                if (staged != null && this.pendingMeshesNext < sectionCount(this.field)) {
                    this.startMeshBatch(this.pendingMeshesNext);
                    return this.built ? this.sections : null;
                }
            }
            this.stagedSections = null;
            closeSections(this.sections);
            this.sections = staged;
            this.built = true;
            this.builtSoft = wantSoft;
            return this.sections;
        }

        private void startMeshBatch(int from) {
            ElythiaCloudField field = this.field;
            float alpha = this.alpha;
            boolean soft = this.pendingMeshesSoft;
            int to = Math.min(sectionCount(field), from + SECTION_BATCH);
            this.pendingMeshesNext = to;
            this.pendingMeshes = CompletableFuture.supplyAsync(() -> buildSectionMeshes(field, alpha, soft, from, to));
        }

        private void discardPendingMeshes() {
            if (this.pendingMeshes != null) {
                this.pendingMeshes.thenAccept(ElythiaCloudRenderer::releaseMeshes);
                this.pendingMeshes = null;
            }
            closeSections(this.stagedSections);
            this.stagedSections = null;
        }

        private void release() {
            this.discardPendingMeshes();
            closeSections(this.sections);
            this.sections = null;
            this.built = false;
            this.builtSoft = false;
        }
    }
}
