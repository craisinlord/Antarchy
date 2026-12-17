package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.AntzillaModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaPart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AntzillaRenderer extends GeoEntityRenderer<AntzillaEntity> {
    private static final int[][] LIGHT_PROBES = {{0, 0, 0}, {0, 3, 0}, {0, 6, 0}, {4, 2, 0}, {-4, 2, 0}, {0, 2, 4}, {0, 2, -4}, {0, 9, 0}};
    private static final ResourceLocation LASER_CORE = Antarchy.id("textures/entity/antzilla/laser_core.png");
    private static final ResourceLocation LASER_OUTER = Antarchy.id("textures/entity/antzilla/laser_outer.png");
    private static final float HAZE_WIDTH = 1.4F;
    private static final float BEAM_SWELL_TICKS = 5.0F;
    private static final float CORE_WIDTH = 0.28F;
    private static final float OUTER_WIDTH = 0.7F;
    private static final float SEGMENT_LENGTH = 3.0F;
    private static final float PULSE = 0.08F;
    private static final float PULSE_SPACING = 0.7F;
    private static final float PULSE_SPEED = 1.3F;
    private static final float GLOW_FADE_V = 0.375F;
    private static final double SCREAM_HOT_FROM = 0.4D;
    private static final double SCREAM_HOT_UNTIL = 14.5D;

    private final BladeStreakLayer<AntzillaEntity> streaks = BladeStreaks.antzilla(this);

    public AntzillaRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaModel());
        this.shadowRadius = 4.0F;
        this.addRenderLayer(new EmissiveLayer(this));
        this.addRenderLayer(new OpeningLayer(this));
        this.addRenderLayer(new CrackLayer(this));
        this.addRenderLayer(this.streaks);
    }

    @Override
    public boolean shouldRender(AntzillaEntity entity, Frustum frustum, double x, double y, double z) {
        if (entity.isBuried()) {
            return false;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && entity.heldId() == player.getId() || entity.storm(0.0F) > 0.0F) {
            return true;
        }
        return this.streaks.isShowing(entity) || super.shouldRender(entity, frustum, x, y, z);
    }

    private static PoseStack.Pose replay(PoseStack replay, Matrix4f pose, Matrix3f normal) {
        PoseStack.Pose last = replay.last();
        last.pose().set(pose);
        last.normal().set(normal);
        return last;
    }

    @Override
    public RenderType getRenderType(AntzillaEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(texture);
    }

    @Override
    protected float getDeathMaxRotation(AntzillaEntity animatable) {
        return 0.0F;
    }

    @Override
    protected int getBlockLightLevel(AntzillaEntity entity, BlockPos pos) {
        return brightest(entity, pos, LightLayer.BLOCK);
    }

    @Override
    protected int getSkyLightLevel(AntzillaEntity entity, BlockPos pos) {
        return brightest(entity, pos, LightLayer.SKY);
    }

    private static int brightest(AntzillaEntity entity, BlockPos pos, LightLayer layer) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int best = 0;
        for (int[] offset : LIGHT_PROBES) {
            best = Math.max(best, entity.level().getBrightness(layer, at.setWithOffset(pos, offset[0], offset[1], offset[2])));
            if (best >= 15) {
                break;
            }
        }
        return best;
    }

    @Override
    public void render(AntzillaEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float storm = entity.storm(partialTick);
        if (storm > 0.0F) {
            AntzillaStormCloud.render(entity, storm, partialTick, poseStack, bufferSource);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.keepInClaw(entity);
        entity.showMouth(new Vec3(this.mouth(entity, entity.facingAngle())));
        if (entity.beam() != null) {
            this.drawBeam(entity, partialTick, poseStack, bufferSource);
        }
    }

    private void keepInClaw(AntzillaEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || entity.heldId() != player.getId()) {
            return;
        }
        GeoBone anchor = this.model.getBone(AntzillaModel.GRAB_ANCHOR).orElse(null);
        if (anchor == null || !anchor.isTrackingMatrices()) {
            return;
        }
        Vector3d grip = anchor.getWorldPosition();
        if (grip.lengthSquared() < 1.0E-6D) {
            return;
        }
        double x = grip.x;
        double y = grip.y - player.getBbHeight() * 0.5D;
        double z = grip.z;
        player.setPos(x, y, z);
        player.xo = player.xOld = x;
        player.yo = player.yOld = y;
        player.zo = player.zOld = z;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private Vector3f mouth(AntzillaEntity entity, double facing) {
        GeoBone tongue = this.model.getBone(AntzillaModel.MOUTH).orElse(null);
        if (tongue != null && tongue.isTrackingMatrices()) {
            Vector3d world = tongue.getWorldPosition();
            if (world.lengthSquared() > 1.0E-6D) {
                return new Vector3f((float) (world.x - entity.getX()), (float) (world.y - entity.getY()), (float) (world.z - entity.getZ()));
            }
        }
        return new Vector3f((float) (Math.sin(facing) * AntzillaEntity.LASER_MOUTH_AHEAD), (float) AntzillaEntity.LASER_MOUTH_UP,
                (float) (Math.cos(facing) * AntzillaEntity.LASER_MOUTH_AHEAD));
    }

    private void drawBeam(AntzillaEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Vector3f start = this.mouth(entity, entity.facingAngle());
        Vector3f end = entity.beamEnd(partialTick).toVector3f();
        float time = entity.tickCount + partialTick;
        float swell = Mth.clamp(entity.beamAge(partialTick) / BEAM_SWELL_TICKS, 0.0F, 1.0F);
        float flicker = 0.9F + 0.1F * Mth.sin(time * 2.3F) + 0.05F * Mth.sin(time * 5.1F);
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = this.entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick)).toVector3f();
        ribbon(bufferSource.getBuffer(AntzillaRenderTypes.blast(LASER_OUTER)), pose, eye, start, end, HAZE_WIDTH * swell * flicker, time, true, 0x50FFFFFF);
        ribbon(bufferSource.getBuffer(AntzillaRenderTypes.blast(LASER_OUTER)), pose, eye, start, end, OUTER_WIDTH * swell * flicker, time, true, 0xC0FFFFFF);
        ribbon(bufferSource.getBuffer(AntzillaRenderTypes.blast(LASER_CORE)), pose, eye, start, end, CORE_WIDTH * swell, time, false, 0xFFFFFFFF);
    }

    private static void ribbon(VertexConsumer consumer, Matrix4f pose, Vector3f eye, Vector3f from, Vector3f to, float width, float time,
                               boolean glow, int color) {
        Vector3f along = new Vector3f(to).sub(from);
        float length = along.length();
        if (length < 1.0E-3F || width <= 0.0F) {
            return;
        }
        along.div(length);
        int segments = Math.max(1, Mth.ceil(length / SEGMENT_LENGTH));
        Vector3f lastPoint = new Vector3f(from);
        Vector3f lastSide = side(along, eye, lastPoint, width, 0.0F, time);
        for (int i = 1; i <= segments; i++) {
            float distance = length * i / segments;
            Vector3f point = new Vector3f(along).mul(distance).add(from);
            Vector3f side = side(along, eye, point, width, distance, time);
            if (glow) {
                strip(consumer, pose, lastPoint, lastSide, point, side, -1.0F, color);
                strip(consumer, pose, lastPoint, lastSide, point, side, 1.0F, color);
            } else {
                vertex(consumer, pose, lastPoint.x - lastSide.x, lastPoint.y - lastSide.y, lastPoint.z - lastSide.z, 0.0F, 0.5F, color);
                vertex(consumer, pose, lastPoint.x + lastSide.x, lastPoint.y + lastSide.y, lastPoint.z + lastSide.z, 1.0F, 0.5F, color);
                vertex(consumer, pose, point.x + side.x, point.y + side.y, point.z + side.z, 1.0F, 0.5F, color);
                vertex(consumer, pose, point.x - side.x, point.y - side.y, point.z - side.z, 0.0F, 0.5F, color);
            }
            lastPoint = point;
            lastSide = side;
        }
    }

    private static void strip(VertexConsumer consumer, Matrix4f pose, Vector3f near, Vector3f nearSide, Vector3f far, Vector3f farSide,
                              float sign, int color) {
        vertex(consumer, pose, near.x, near.y, near.z, 0.5F, 0.0F, color);
        vertex(consumer, pose, near.x + nearSide.x * sign, near.y + nearSide.y * sign, near.z + nearSide.z * sign, 0.5F, GLOW_FADE_V, color);
        vertex(consumer, pose, far.x + farSide.x * sign, far.y + farSide.y * sign, far.z + farSide.z * sign, 0.5F, GLOW_FADE_V, color);
        vertex(consumer, pose, far.x, far.y, far.z, 0.5F, 0.0F, color);
    }

    private static Vector3f side(Vector3f along, Vector3f eye, Vector3f point, float width, float distance, float time) {
        Vector3f toEye = new Vector3f(eye).sub(point);
        Vector3f side = new Vector3f(along).cross(toEye);
        if (side.lengthSquared() < 1.0E-6F) {
            side = new Vector3f(along).cross(Math.abs(along.y) > 0.95F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F));
        }
        float pulse = 1.0F + PULSE * Mth.sin(distance * PULSE_SPACING - time * PULSE_SPEED);
        return side.normalize().mul(width * pulse);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, float x, float y, float z, float u, float v, int color) {
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
    }

    private static final class EmissiveLayer extends GeoRenderLayer<AntzillaEntity> {
        private static final String HEAD_BONE = "head";

        private EmissiveLayer(AntzillaRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, AntzillaEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            RenderType glow = AntzillaRenderTypes.glow(hot(animatable, partialTick) ? AntzillaModel.HOT_EMISSIVE : AntzillaModel.EMISSIVE);
            boolean headOut = animatable.partBroken(AntzillaPart.HEAD);
            GeoBone head = headOut ? bakedModel.getBone(HEAD_BONE).orElse(null) : null;
            if (head != null) {
                head.setHidden(true);
            }
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            if (head != null) {
                head.setHidden(false);
            }
        }

        private static boolean hot(AntzillaEntity animatable, float partialTick) {
            AntzillaAction action = animatable.action();
            double time = animatable.actionTime(BossClock.renderTime(partialTick));
            return switch (action) {
                case SCREAM -> time >= SCREAM_HOT_FROM && time < SCREAM_HOT_UNTIL;
                case SCREAM_BREAK -> true;
                case MELTDOWN -> animatable.tickCount / 3 % 2 == 0;
                default -> false;
            };
        }
    }

    private static final class OpeningLayer extends GeoRenderLayer<AntzillaEntity> {
        private static final ResourceLocation MASK = Antarchy.id("textures/entity/antzilla/antzilla_mask.png");
        private static final Map<AntzillaAction.Opening, Set<String>> BONES = Map.of(
                AntzillaAction.Opening.CLAWS, Set.of("right_arm3", "left_arm3", "bottom_pincer_right", "bottom_pincer_left"),
                AntzillaAction.Opening.RIGHT_CLAW, Set.of("right_arm3", "bottom_pincer_right"),
                AntzillaAction.Opening.CHEST, Set.of("upper_torso"),
                AntzillaAction.Opening.SPIKES, Set.of("spikes_front", "spikes_back"),
                AntzillaAction.Opening.HEAD, Set.of("head", "jaw_right", "jaw_left", "mandibule_right", "mandibule_left"),
                AntzillaAction.Opening.ALL, Set.of("head", "jaw_right", "jaw_left", "mandibule_right", "mandibule_left", "upper_torso",
                        "spikes_front", "spikes_back"));
        private static final double PULSE_SPEED = 0.4D;
        private static final int PULSE_STEPS = 4;
        private static final float DIMMEST = 0.16F;
        private static final float PULSE = 0.44F;

        private Set<String> open = Set.of();
        private final List<GeoBone> bones = new ArrayList<>();
        private final List<Matrix4f> poses = new ArrayList<>();
        private final List<Matrix3f> normals = new ArrayList<>();

        private OpeningLayer(AntzillaRenderer renderer) {
            super(renderer);
        }

        @Override
        public void preRender(PoseStack poseStack, AntzillaEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            this.open = BONES.getOrDefault(animatable.openingAt(BossClock.renderTime(partialTick)), Set.of());
            this.bones.clear();
            this.poses.clear();
            this.normals.clear();
        }

        @Override
        public void renderForBone(PoseStack poseStack, AntzillaEntity animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!this.open.contains(bone.getName())) {
                return;
            }
            this.bones.add(bone);
            this.poses.add(new Matrix4f(poseStack.last().pose()));
            this.normals.add(new Matrix3f(poseStack.last().normal()));
        }

        @Override
        public void render(PoseStack poseStack, AntzillaEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (this.bones.isEmpty()) {
                return;
            }
            double time = BossClock.renderTime(partialTick);
            double beat = Math.floor((0.5D + 0.5D * Math.sin(time * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
            float strength = DIMMEST + PULSE * (float) beat;
            int gold = FastColor.ARGB32.color(255, channel(strength), channel(strength * 0.74F), channel(strength * 0.22F));
            VertexConsumer eyes = bufferSource.getBuffer(RenderType.eyes(MASK));
            PoseStack replay = new PoseStack();
            for (int i = 0; i < this.bones.size(); i++) {
                replay(replay, this.poses.get(i), this.normals.get(i));
                this.getRenderer().renderCubesOfBone(replay, this.bones.get(i), eyes, 0xF000F0, OverlayTexture.NO_OVERLAY, gold);
            }
            this.bones.clear();
            this.poses.clear();
            this.normals.clear();
        }

        private static int channel(float value) {
            return Mth.clamp((int) (value * 255.0F), 0, 255);
        }
    }

    private static final class CrackLayer extends GeoRenderLayer<AntzillaEntity> {
        private static final double LEG_SHELL_LENGTH = 90.0D;

        private static final AntzillaPart[] PARTS = AntzillaPart.values();
        private static final Map<AntzillaPart, Set<String>> CRACKED_BONES = crackedBones();

        private final List<Crack> found = new ArrayList<>();
        private final int[] stages = new int[PARTS.length];
        private boolean cracked;

        private CrackLayer(AntzillaRenderer renderer) {
            super(renderer);
        }

        @Override
        public void preRender(PoseStack poseStack, AntzillaEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            this.found.clear();
            this.cracked = false;
            for (int i = 0; i < PARTS.length; i++) {
                this.stages[i] = animatable.crackStage(PARTS[i]);
                this.cracked |= this.stages[i] > 0 && this.stages[i] < AntzillaPart.BROKEN;
            }
        }

        @Override
        public void renderForBone(PoseStack poseStack, AntzillaEntity animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!this.cracked) {
                return;
            }
            Matrix4f pose = null;
            Matrix3f normal = null;
            for (int i = 0; i < PARTS.length; i++) {
                AntzillaPart part = PARTS[i];
                int stage = this.stages[i];
                if (stage <= 0 || stage >= AntzillaPart.BROKEN || !CRACKED_BONES.get(part).contains(bone.getName())) {
                    continue;
                }
                if (pose == null) {
                    pose = new Matrix4f(poseStack.last().pose());
                    normal = new Matrix3f(poseStack.last().normal());
                }
                this.found.add(new Crack(part, bone, stage, pose, normal));
            }
        }

        @Override
        public void render(PoseStack poseStack, AntzillaEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (this.found.isEmpty()) {
                return;
            }
            PoseStack replay = new PoseStack();
            for (int stage = 1; stage < AntzillaPart.BROKEN; stage++) {
                VertexConsumer target = null;
                for (Crack crack : this.found) {
                    if (crack.stage != stage) {
                        continue;
                    }
                    if (target == null) {
                        target = bufferSource.getBuffer(ModelBakery.DESTROY_TYPES.get(Math.min(ModelBakery.DESTROY_TYPES.size() - 1, stage * 2 + 1)));
                    }
                    PoseStack.Pose last = replay(replay, crack.pose, crack.normal);
                    VertexConsumer decal = new SheetedDecalTextureGenerator(target, last, 1.0F);
                    for (GeoCube cube : crack.bone.getCubes()) {
                        if (solid(crack.part, cube)) {
                            replay.pushPose();
                            this.getRenderer().renderCube(replay, cube, decal, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                            replay.popPose();
                        }
                    }
                }
            }
            this.found.clear();
        }

        private static Map<AntzillaPart, Set<String>> crackedBones() {
            Map<AntzillaPart, Set<String>> bones = new EnumMap<>(AntzillaPart.class);
            for (AntzillaPart part : PARTS) {
                String own = part.cracksBone();
                bones.put(part, part.isLeg() && own.endsWith("2") ? Set.of(own, own.substring(0, own.length() - 1)) : Set.of(own));
            }
            return bones;
        }

        private record Crack(AntzillaPart part, GeoBone bone, int stage, Matrix4f pose, Matrix3f normal) {
        }

        private static boolean solid(AntzillaPart part, GeoCube cube) {
            Vec3 size = cube.size();
            if (Math.min(size.x, Math.min(size.y, size.z)) < 0.01D) {
                return false;
            }
            return !part.isLeg() || size.x < LEG_SHELL_LENGTH;
        }
    }
}
