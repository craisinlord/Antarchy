package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.kraken.KrakenConduit;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class KrakenConduitRenderer extends EntityRenderer<KrakenConduit, KrakenConduitRenderer.State> {
    private static final float SIZE = 2.6F;
    private static final double KRAKEN_MIDDLE = 31.0D;
    private static final double BEAM_STARTS_ABOVE = 2.0D;
    private static final double BEAM_LOOP = 2400.0D;
    private static final double RED_TICKS = 5.0D;
    private static final double SHAKE_TICKS = 6.0D;
    private static final float SHAKE = 0.14F;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int MOST_CRACKED = 9;
    private static final Vector3f CAGE_AXIS = new Vector3f(0.5F, 1.0F, 0.5F).normalize();

    private final SpriteGetter sprites;
    private final ModelPart eye;
    private final ModelPart wind;
    private final ModelPart shell;
    private final ModelPart cage;

    public KrakenConduitRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.sprites = context.getSprites();
        this.eye = context.bakeLayer(ModelLayers.CONDUIT_EYE);
        this.wind = context.bakeLayer(ModelLayers.CONDUIT_WIND);
        this.shell = context.bakeLayer(ModelLayers.CONDUIT_SHELL);
        this.cage = context.bakeLayer(ModelLayers.CONDUIT_CAGE);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(KrakenConduit conduit, State state, float partialTick) {
        super.extractRenderState(conduit, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        state.awake = conduit.awake(state.time);
        state.sinceStruck = conduit.sinceStruck(state.time);
        state.cracks = conduit.struck() == 0 ? -1 : Math.min(MOST_CRACKED, conduit.struck() * 10 / KrakenConduit.HITS);
        state.lag = conduit.at(state.time).subtract(conduit.getPosition(partialTick));
        state.bob = (float) Math.sin(state.time * 0.1D) * 0.18F;
        KrakenEntity kraken = conduit.owner();
        state.beam = !state.awake || kraken == null || kraken.shield(state.time) <= 0.0F ? null
                : kraken.getPosition(partialTick).add(0.0D, KRAKEN_MIDDLE, 0.0D).subtract(conduit.at(state.time).add(0.0D, state.bob, 0.0D));
    }

    @Override
    protected boolean affectedByCulling(KrakenConduit conduit) {
        return false;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(state.sinceStruck < RED_TICKS));
        poseStack.pushPose();
        poseStack.translate(state.lag.x, state.lag.y + state.bob, state.lag.z);
        if (state.beam != null) {
            poseStack.pushPose();
            poseStack.translate(0.0D, -BEAM_STARTS_ABOVE, 0.0D);
            EnderDragonRenderer.submitCrystalBeams((float) state.beam.x, (float) state.beam.y, (float) state.beam.z, (float) (state.time % BEAM_LOOP),
                    poseStack, collector, state.lightCoords);
            poseStack.popPose();
        }
        if (state.sinceStruck < SHAKE_TICKS) {
            float shake = SHAKE * (float) (1.0D - state.sinceStruck / SHAKE_TICKS);
            poseStack.translate(Math.sin(state.sinceStruck * 5.0D) * shake, 0.0D, Math.cos(state.sinceStruck * 4.0D) * shake);
        }
        poseStack.scale(SIZE, SIZE, SIZE);
        if (state.awake) {
            this.open(state, poseStack, collector, camera, overlay);
        } else {
            poseStack.last().rotate(Axis.YP.rotationDegrees((float) (state.time * 6.0D % 360.0D)));
            SpriteId sprite = ConduitRenderer.SHELL_TEXTURE;
            collector.submitModelPart(this.shell, poseStack, sprite.renderType(RenderTypes::entitySolid), state.lightCoords, overlay, this.sprites.get(sprite));
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private void open(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, int overlay) {
        poseStack.pushPose();
        poseStack.last().rotate(new Quaternionf().rotationAxis((float) (state.time * 0.0375D % Mth.TWO_PI), CAGE_AXIS));
        SpriteId cage = ConduitRenderer.ACTIVE_SHELL_TEXTURE;
        KrakenConduitCage.submit(collector, this.cage, poseStack, cage.renderType(RenderTypes::entityCutout), FULL_BRIGHT, overlay, this.sprites.get(cage), state.cracks);
        poseStack.popPose();

        int side = (int) (state.time / 66.0D) % 3;
        SpriteId wind = side == 1 ? ConduitRenderer.VERTICAL_WIND_TEXTURE : ConduitRenderer.WIND_TEXTURE;
        RenderType windType = wind.renderType(RenderTypes::entityCutout);
        TextureAtlasSprite windSprite = this.sprites.get(wind);
        poseStack.pushPose();
        if (side == 1) {
            poseStack.last().rotate(Axis.XP.rotationDegrees(90.0F));
        } else if (side == 2) {
            poseStack.last().rotate(Axis.ZP.rotationDegrees(90.0F));
        }
        collector.submitModelPart(this.wind, poseStack, windType, FULL_BRIGHT, overlay, windSprite);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.scale(0.875F, 0.875F, 0.875F);
        poseStack.last().rotate(new Quaternionf().rotationXYZ(Mth.PI, 0.0F, Mth.PI));
        collector.submitModelPart(this.wind, poseStack, windType, FULL_BRIGHT, overlay, windSprite);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.scale(2.0F / 3.0F, 2.0F / 3.0F, 2.0F / 3.0F);
        poseStack.last().rotate(new Quaternionf(camera.orientation).rotateZ(Mth.PI).rotateY(Mth.PI));
        SpriteId eye = ConduitRenderer.OPEN_EYE_TEXTURE;
        collector.submitModelPart(this.eye, poseStack, eye.renderType(RenderTypes::entityCutout), FULL_BRIGHT, overlay, this.sprites.get(eye));
        poseStack.popPose();
    }

    public static final class State extends EntityRenderState {
        private double time;
        private boolean awake;
        private double sinceStruck;
        private int cracks = -1;
        private Vec3 lag = Vec3.ZERO;
        private float bob;
        @Nullable
        private Vec3 beam;
    }
}
