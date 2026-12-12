package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.AntzillaModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaPart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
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
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AntzillaRenderer extends GeoEntityRenderer<AntzillaEntity> {
    private static final ResourceLocation LASER_CORE = Antarchy.id("textures/entity/antzilla/laser_core.png");
    private static final ResourceLocation LASER_OUTER = Antarchy.id("textures/entity/antzilla/laser_outer.png");
    private static final ResourceLocation LASER_FLARE = Antarchy.id("textures/entity/antzilla/laser_flare.png");
    private static final int FLARE_FRAMES = 4;
    private static final float MOUTH_FLARE = 1.6F;
    private static final float IMPACT_FLARE = 2.2F;
    private static final float HAZE_WIDTH = 1.4F;
    private static final float BEAM_SWELL_TICKS = 5.0F;
    private static final float BEAM_SCROLL = 0.35F;
    private static final float CORE_WIDTH = 0.28F;
    private static final float OUTER_WIDTH = 0.7F;
    private static final double SCREAM_HOT_FROM = 0.4D;
    private static final double SCREAM_HOT_UNTIL = 14.5D;

    public AntzillaRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaModel());
        this.shadowRadius = 4.0F;
        this.addRenderLayer(new EmissiveLayer(this));
        this.addRenderLayer(new OpeningLayer(this));
        this.addRenderLayer(new CrackLayer(this));
    }

    @Override
    public boolean shouldRender(AntzillaEntity entity, Frustum frustum, double x, double y, double z) {
        return !entity.isBuried() && super.shouldRender(entity, frustum, x, y, z);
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
    public void render(AntzillaEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.keepInClaw(entity);
        Vector3f beam = entity.beam();
        if (beam != null) {
            this.drawBeam(entity, beam, partialTick, poseStack, bufferSource);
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

    private void drawBeam(AntzillaEntity entity, Vector3f beam, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        double facing = entity.facingAngle();
        float angle = entity.beamAngle(partialTick);
        float pitch = beam.z;
        Vector3f start = this.mouth(entity, facing);
        Vector3f origin = new Vector3f((float) (Math.sin(facing) * AntzillaEntity.LASER_MOUTH_AHEAD), (float) AntzillaEntity.LASER_MOUTH_UP,
                (float) (Math.cos(facing) * AntzillaEntity.LASER_MOUTH_AHEAD));
        float level = Mth.cos(pitch);
        Vector3f end = new Vector3f(Mth.sin(angle) * level, -Mth.sin(pitch), Mth.cos(angle) * level).mul(beam.y).add(origin);
        float time = entity.tickCount + partialTick;
        float swell = Mth.clamp(entity.beamAge(partialTick) / BEAM_SWELL_TICKS, 0.0F, 1.0F);
        float flicker = 0.9F + 0.1F * Mth.sin(time * 2.3F) + 0.05F * Mth.sin(time * 5.1F);
        float scroll = -time * BEAM_SCROLL;
        Matrix4f pose = poseStack.last().pose();
        tube(bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LASER_OUTER)), pose, start, end, HAZE_WIDTH * swell * flicker, scroll * 0.5F, 0x50FFFFFF);
        tube(bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LASER_OUTER)), pose, start, end, OUTER_WIDTH * swell * flicker, scroll, 0xC0FFFFFF);
        tube(bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LASER_CORE)), pose, start, end, CORE_WIDTH * swell, scroll * 1.5F, 0xFFFFFFFF);
        int frame = (int) (time * 0.5F) % FLARE_FRAMES;
        this.flare(bufferSource, poseStack, start, MOUTH_FLARE * swell * flicker, frame, time * 4.0F);
        this.flare(bufferSource, poseStack, end, IMPACT_FLARE * swell * flicker, (frame + 2) % FLARE_FRAMES, -time * 6.0F);
    }

    private static void tube(VertexConsumer consumer, Matrix4f pose, Vector3f from, Vector3f to, float width, float scroll, int color) {
        Vector3f along = new Vector3f(to).sub(from);
        float length = along.length();
        if (length < 1.0E-3F || width <= 0.0F) {
            return;
        }
        along.div(length);
        Vector3f across = new Vector3f(along).cross(Math.abs(along.y) > 0.95F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        Vector3f other = new Vector3f(along).cross(across).normalize();
        float repeat = length / 4.0F;
        for (int k = 0; k < 3; k++) {
            double turn = Math.PI * k / 3.0D;
            Vector3f side = new Vector3f(across).mul((float) Math.cos(turn)).add(new Vector3f(other).mul((float) Math.sin(turn))).mul(width);
            vertex(consumer, pose, from.x - side.x, from.y - side.y, from.z - side.z, 0.0F, scroll, color);
            vertex(consumer, pose, from.x + side.x, from.y + side.y, from.z + side.z, 1.0F, scroll, color);
            vertex(consumer, pose, to.x + side.x, to.y + side.y, to.z + side.z, 1.0F, scroll + repeat, color);
            vertex(consumer, pose, to.x - side.x, to.y - side.y, to.z - side.z, 0.0F, scroll + repeat, color);
        }
    }

    private void flare(MultiBufferSource bufferSource, PoseStack poseStack, Vector3f at, float size, int frame, float spin) {
        if (size <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        Matrix4f pose = poseStack.last().pose();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LASER_FLARE));
        float top = frame / (float) FLARE_FRAMES;
        float bottom = (frame + 1) / (float) FLARE_FRAMES;
        vertex(consumer, pose, -size, -size, 0.0F, 0.0F, bottom, 0xFFFFFFFF);
        vertex(consumer, pose, size, -size, 0.0F, 1.0F, bottom, 0xFFFFFFFF);
        vertex(consumer, pose, size, size, 0.0F, 1.0F, top, 0xFFFFFFFF);
        vertex(consumer, pose, -size, size, 0.0F, 0.0F, top, 0xFFFFFFFF);
        poseStack.popPose();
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

        private OpeningLayer(AntzillaRenderer renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack poseStack, AntzillaEntity animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            double time = BossClock.renderTime(partialTick);
            Set<String> open = BONES.get(animatable.openingAt(time));
            if (open == null || !open.contains(bone.getName())) {
                return;
            }
            double beat = Math.floor((0.5D + 0.5D * Math.sin(time * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
            float strength = DIMMEST + PULSE * (float) beat;
            int gold = FastColor.ARGB32.color(255, channel(strength), channel(strength * 0.74F), channel(strength * 0.22F));
            this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(RenderType.eyes(MASK)), 0xF000F0, OverlayTexture.NO_OVERLAY, gold);
            if (buffer != null) {
                bufferSource.getBuffer(renderType);
            }
        }

        private static int channel(float value) {
            return Mth.clamp((int) (value * 255.0F), 0, 255);
        }
    }

    private static final class CrackLayer extends GeoRenderLayer<AntzillaEntity> {
        private static final double LEG_SHELL_LENGTH = 90.0D;

        private CrackLayer(AntzillaRenderer renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack poseStack, AntzillaEntity animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            for (AntzillaPart part : AntzillaPart.values()) {
                int stage = animatable.crackStage(part);
                if (stage <= 0 || stage >= AntzillaPart.BROKEN || !cracks(part, bone.getName())) {
                    continue;
                }
                RenderType cracks = ModelBakery.DESTROY_TYPES.get(Math.min(ModelBakery.DESTROY_TYPES.size() - 1, stage * 2 + 1));
                VertexConsumer decal = new SheetedDecalTextureGenerator(bufferSource.getBuffer(cracks), poseStack.last(), 1.0F);
                for (GeoCube cube : bone.getCubes()) {
                    if (solid(part, cube)) {
                        this.getRenderer().renderCube(poseStack, cube, decal, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                    }
                }
                if (buffer != null) {
                    bufferSource.getBuffer(renderType);
                }
            }
        }

        private static boolean cracks(AntzillaPart part, String bone) {
            String own = part.cracksBone();
            return own.equals(bone) || part.isLeg() && own.endsWith("2") && own.substring(0, own.length() - 1).equals(bone);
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
