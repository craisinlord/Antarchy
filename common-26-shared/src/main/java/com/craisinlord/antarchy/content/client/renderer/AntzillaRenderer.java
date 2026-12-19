package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.AntzillaModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaPart;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaLegs;
import com.craisinlord.anthology.legs.LegPose;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class AntzillaRenderer extends GeoEntityRenderer<AntzillaEntity, AntzillaRenderer.AntzillaRenderState> {
    private static final int[][] LIGHT_PROBES = {{0, 0, 0}, {0, 3, 0}, {0, 6, 0}, {4, 2, 0}, {-4, 2, 0}, {0, 2, 4}, {0, 2, -4}, {0, 9, 0}};
    private static final Identifier LASER_CORE = Antarchy.id("textures/entity/antzilla/laser_core.png");
    private static final Identifier LASER_OUTER = Antarchy.id("textures/entity/antzilla/laser_outer.png");
    private static final Identifier MASK = Antarchy.id("textures/entity/antzilla/antzilla_mask.png");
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
    private static final AntzillaPart[] SNAPS_OFF = {AntzillaPart.RIGHT_CLAW, AntzillaPart.LEFT_CLAW, AntzillaPart.RIGHT_LEG, AntzillaPart.LEFT_LEG};

    public AntzillaRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaModel());
        this.shadowRadius = 4.0F;
        this.withRenderLayer(new EmissiveLayer(this));
        this.withRenderLayer(new OpeningLayer(this));
        this.withRenderLayer(new CrackLayer(this));
        this.withRenderLayer(BladeStreaks.antzilla(this));
    }

    @Override
    public AntzillaRenderState createRenderState(AntzillaEntity entity, Void relatedObject) {
        return new AntzillaRenderState();
    }

    @Override
    public void addRenderData(AntzillaEntity entity, Void relatedObject, AntzillaRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.antzilla = entity;
        state.buried = entity.isBuried();
        state.action = entity.action();
        state.clockTime = BossClock.renderTime(partialTick);
        state.actionTime = entity.actionTime(state.clockTime);
        state.legPose = entity.legsPlanted()
                ? entity.legs().pose(entity, Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot), partialTick)
                : LegPose.rest(AntzillaLegs.RIG);
        state.legWeight = entity.legWeight(partialTick);
        state.storm = entity.storm(partialTick);
        state.facing = entity.facingAngle();
        state.heldId = entity.heldId();
        state.tick = entity.tickCount + partialTick;
        state.beamEnd = entity.beam() == null ? null : entity.beamEnd(partialTick).toVector3f();
        state.beamAge = entity.beamAge(partialTick);
        state.neckTurn = entity.neckTurn(partialTick);
        state.opening = entity.openingAt(state.clockTime);
        for (AntzillaPart part : AntzillaPart.values()) {
            state.cracks.put(part, entity.crackStage(part));
        }
    }

    @Override
    public RenderType getRenderType(AntzillaRenderState state, Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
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

    @Override
    protected boolean affectedByCulling(AntzillaEntity entity) {
        return false;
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
    public void preRenderPass(RenderPassInfo<AntzillaRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        pass.model().getBone(AntzillaModel.MOUTH).ifPresent(bone -> pass.addPerBoneRender(bone, (posed, mouth, tasks) -> findMouth(posed)));
        pass.addBonePositionListener(AntzillaModel.GRAB_ANCHOR, (world, model, local) -> keepInClaw(pass.renderState(), world));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<AntzillaRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        AntzillaRenderState state = pass.renderState();
        for (AntzillaPart part : SNAPS_OFF) {
            snapshots.ifPresent(part.breaksBone(), bone -> bone.skipRender(state.broken(part)));
        }
        boolean spikesBroken = state.broken(AntzillaPart.SPIKES);
        for (String spike : AntzillaModel.SPIKES) {
            snapshots.ifPresent(spike, bone -> bone.skipRender(spikesBroken));
            snapshots.ifPresent(spike + "_stump", bone -> bone.skipRender(!spikesBroken));
        }
        state.head = snapshots.get("head").orElse(null);
        AntzillaLegs.GEO_RIG.apply(snapshots, state.legPose, state.legWeight);
        if (state.neckTurn != 0.0F) {
            snapshots.ifPresent("neck", neck -> neck.setRotY(neck.getRotY() + state.neckTurn));
        }
    }

    private static void findMouth(RenderPassInfo<AntzillaRenderState> pass) {
        Vector3f stands = pass.getPreRenderMatrixState().getTranslation(new Vector3f());
        Vector3f mouth = pass.poseStack().last().pose().getTranslation(new Vector3f()).sub(stands);
        pass.renderState().mouth = mouth;
        pass.renderState().antzilla.showMouth(new Vec3(mouth));
    }

    private static void keepInClaw(AntzillaRenderState state, Vec3 grip) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || state.heldId != player.getId() || grip == null || grip.lengthSqr() < 1.0E-6D) {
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

    @Override
    public void submit(AntzillaRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.buried) {
            return;
        }
        super.submit(state, poseStack, collector, camera);
        if (state.storm > 0.0F) {
            AntzillaStormCloud.render(state, poseStack, collector);
        }
        if (state.beamEnd != null) {
            drawBeam(state, camera.pos, poseStack, collector);
        }
    }

    private static void drawBeam(AntzillaRenderState state, Vec3 camera, PoseStack poseStack, SubmitNodeCollector collector) {
        double facing = state.facing;
        Vector3f origin = new Vector3f((float) (Math.sin(facing) * AntzillaEntity.LASER_MOUTH_AHEAD), (float) AntzillaEntity.LASER_MOUTH_UP,
                (float) (Math.cos(facing) * AntzillaEntity.LASER_MOUTH_AHEAD));
        Vector3f start = state.mouth == null ? origin : state.mouth;
        Vector3f end = state.beamEnd;
        float time = state.tick;
        float swell = Math.clamp(state.beamAge / BEAM_SWELL_TICKS, 0.0F, 1.0F);
        float flicker = 0.9F + 0.1F * Mth.sin(time * 2.3F) + 0.05F * Mth.sin(time * 5.1F);
        Vector3f eye = camera.subtract(new Vec3(state.x, state.y, state.z)).toVector3f();
        collector.submitCustomGeometry(poseStack, AntzillaRenderTypes.blast(LASER_OUTER), (pose, buffer) ->
                ribbon(buffer, pose.pose(), eye, start, end, HAZE_WIDTH * swell * flicker, time, true, 0x50FFFFFF));
        collector.submitCustomGeometry(poseStack, AntzillaRenderTypes.blast(LASER_OUTER), (pose, buffer) ->
                ribbon(buffer, pose.pose(), eye, start, end, OUTER_WIDTH * swell * flicker, time, true, 0xC0FFFFFF));
        collector.submitCustomGeometry(poseStack, AntzillaRenderTypes.blast(LASER_CORE), (pose, buffer) ->
                ribbon(buffer, pose.pose(), eye, start, end, CORE_WIDTH * swell, time, false, -1));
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
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
    }

    private static void renderBones(RenderPassInfo<AntzillaRenderState> pass, SubmitNodeCollector collector, RenderType type, int order,
                                    Set<String> names, BoneDrawer drawer) {
        PoseStack poseStack = pass.poseStack();
        collector.order(order).submitCustomGeometry(poseStack, type, (pose, buffer) -> pass.renderPosed(() -> {
            for (String name : names) {
                GeoBone bone = pass.model().getBone(name).orElse(null);
                if (bone == null || bone.frameSnapshot != null && bone.frameSnapshot.isHidden()) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.last().set(pose);
                RenderUtil.transformToBone(poseStack, bone);
                bone.translateAwayFromPivotPoint(poseStack);
                drawer.draw(bone, poseStack, buffer);
                poseStack.popPose();
            }
        }));
    }

    private static final class EmissiveLayer extends GeoRenderLayer<AntzillaEntity, Void, AntzillaRenderState> {
        private EmissiveLayer(GeoRenderer<AntzillaEntity, Void, AntzillaRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<AntzillaRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            AntzillaRenderState state = pass.renderState();
            boolean hot = switch (state.action) {
                case SCREAM -> state.actionTime >= SCREAM_HOT_FROM && state.actionTime < SCREAM_HOT_UNTIL;
                case SCREAM_BREAK -> true;
                case MELTDOWN -> (int) state.tick / 3 % 2 == 0;
                default -> false;
            };
            Identifier texture = hot ? AntzillaModel.HOT_EMISSIVE : AntzillaModel.EMISSIVE;
            PoseStack poseStack = pass.poseStack();
            collector.order(1).submitCustomGeometry(poseStack, AntzillaRenderTypes.glow(texture), (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                pass.renderPosed(() -> {
                    hideHead(state, state.broken(AntzillaPart.HEAD));
                    pass.model().render(pass, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
                    hideHead(state, false);
                });
                poseStack.popPose();
            });
        }

        private static void hideHead(AntzillaRenderState state, boolean hidden) {
            if (state.head != null) {
                state.head.skipRender(hidden).skipChildrenRender(hidden);
            }
        }
    }

    private static final class OpeningLayer extends GeoRenderLayer<AntzillaEntity, Void, AntzillaRenderState> {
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

        private OpeningLayer(GeoRenderer<AntzillaEntity, Void, AntzillaRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<AntzillaRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            AntzillaRenderState state = pass.renderState();
            Set<String> open = BONES.get(state.opening);
            if (open == null) {
                return;
            }
            double beat = Math.floor((0.5D + 0.5D * Math.sin(state.clockTime * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
            float strength = DIMMEST + PULSE * (float) beat;
            int gold = ARGB.color(255, channel(strength), channel(strength * 0.74F), channel(strength * 0.22F));
            renderBones(pass, collector, QueenBeamRenderer.swirl(MASK), 1, open, (bone, poseStack, buffer) ->
                    bone.render(pass, poseStack, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, gold));
        }
    }

    private static final class CrackLayer extends GeoRenderLayer<AntzillaEntity, Void, AntzillaRenderState> {
        private static final double LEG_SHELL_LENGTH = 90.0D;
        private static final Map<AntzillaPart, Set<String>> CRACKED_BONES = crackedBones();

        private CrackLayer(GeoRenderer<AntzillaEntity, Void, AntzillaRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<AntzillaRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            for (AntzillaPart part : AntzillaPart.values()) {
                int stage = pass.renderState().cracks.getOrDefault(part, 0);
                if (stage <= 0 || stage >= AntzillaPart.BROKEN) {
                    continue;
                }
                RenderType cracks = ModelBakery.DESTROY_TYPES.get(Math.min(ModelBakery.DESTROY_TYPES.size() - 1, stage * 2 + 1));
                renderBones(pass, collector, cracks, 2 + stage, CRACKED_BONES.get(part), (bone, poseStack, buffer) ->
                        crack(part, bone, poseStack, buffer, pass.packedLight()));
            }
        }

        private static void crack(AntzillaPart part, GeoBone bone, PoseStack poseStack, VertexConsumer buffer, int packedLight) {
            if (!(bone instanceof CuboidGeoBone cuboid)) {
                return;
            }
            VertexConsumer decal = new SheetedDecalTextureGenerator(buffer, poseStack.last(), 1.0F);
            for (GeoCube cube : cuboid.cubes) {
                if (solid(part, cube)) {
                    poseStack.pushPose();
                    cube.render(poseStack, decal, packedLight, OverlayTexture.NO_OVERLAY, -1);
                    poseStack.popPose();
                }
            }
        }

        private static boolean solid(AntzillaPart part, GeoCube cube) {
            Vec3 size = cube.size();
            if (Math.min(size.x, Math.min(size.y, size.z)) < 0.01D) {
                return false;
            }
            return !part.isLeg() || size.x < LEG_SHELL_LENGTH;
        }

        private static Map<AntzillaPart, Set<String>> crackedBones() {
            Map<AntzillaPart, Set<String>> bones = new EnumMap<>(AntzillaPart.class);
            for (AntzillaPart part : AntzillaPart.values()) {
                String own = part.cracksBone();
                bones.put(part, part.isLeg() && own.endsWith("2") ? Set.of(own, own.substring(0, own.length() - 1)) : Set.of(own));
            }
            return bones;
        }
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }

    public static final class AntzillaRenderState extends LivingEntityRenderState {
        AntzillaEntity antzilla;
        AntzillaAction action = AntzillaAction.NONE;
        private AntzillaAction.Opening opening = AntzillaAction.Opening.NONE;
        double actionTime;
        double clockTime;
        private LegPose legPose = LegPose.rest(AntzillaLegs.RIG);
        private float legWeight;
        private double facing;
        float storm;
        float tick;
        private float beamAge;
        private float neckTurn;
        private int heldId;
        private Vector3f beamEnd;
        private Vector3f mouth;
        private BoneSnapshot head;
        private boolean buried;
        private final Map<AntzillaPart, Integer> cracks = new EnumMap<>(AntzillaPart.class);

        private boolean broken(AntzillaPart part) {
            return this.cracks.getOrDefault(part, 0) >= AntzillaPart.BROKEN;
        }
    }

    @FunctionalInterface
    private interface BoneDrawer {
        void draw(GeoBone bone, PoseStack poseStack, VertexConsumer buffer);
    }
}
