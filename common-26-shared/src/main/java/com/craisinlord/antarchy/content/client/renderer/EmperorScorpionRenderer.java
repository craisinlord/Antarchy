package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.EmperorScorpionModel;
import com.craisinlord.antarchy.content.client.model.EmperorTailAim;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorAction;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector2f;

public class EmperorScorpionRenderer extends GeoEntityRenderer<EmperorScorpionEntity, EmperorScorpionRenderer.EmperorRenderState> {
    private static final float HARDEN_TICKS = 11.0F;
    private static final Set<String> HEAD = Set.of("head", "right_mandibule", "left_mandibule");
    private static final Set<String> BODY = Set.of("head", "right_mandibule", "left_mandibule", "torso", "tail_base");

    public EmperorScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new EmperorScorpionModel());
        this.shadowRadius = 3.0F;
        this.withRenderLayer(new SkinLayer(this));
        this.withRenderLayer(new EmperorRidersLayer(this));
        this.withRenderLayer(BladeStreaks.emperor(this));
    }

    @Override
    public EmperorRenderState createRenderState(EmperorScorpionEntity entity, Void relatedObject) {
        return new EmperorRenderState();
    }

    @Override
    public void addRenderData(EmperorScorpionEntity entity, Void relatedObject, EmperorRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.clockTime = BossClock.renderTime(partialTick);
        state.opening = entity.openingAt(state.clockTime);
        state.glimmer = entity.isGlimmerEcho();
        state.skin = entity.skin();
        state.skinBefore = entity.skinBefore();
        state.skinAge = entity.skinAge(partialTick);
        state.tailAim = entity.tailAim(partialTick);
        state.tick = entity.tickCount + partialTick;
        state.riders = EmperorRidersLayer.riders(entity, partialTick);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EmperorRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        EmperorTailAim.bend(snapshots, pass.renderState().tailAim);
    }

    @Override
    public int getRenderColor(EmperorScorpionEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public int getPackedOverlay(EmperorScorpionEntity animatable, Void relatedObject, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
    }

    @Override
    public RenderType getRenderType(EmperorRenderState state, Identifier texture) {
        return state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
    }

    @Override
    protected boolean affectedByCulling(EmperorScorpionEntity entity) {
        return false;
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0.0F;
    }

    private static final class SkinLayer extends GeoRenderLayer<EmperorScorpionEntity, Void, EmperorRenderState> {
        private SkinLayer(GeoRenderer<EmperorScorpionEntity, Void, EmperorRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<EmperorRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            EmperorRenderState state = pass.renderState();
            float left = 1.0F - state.skinAge / HARDEN_TICKS;
            if (left > 0.0F && state.skin == EmperorSkin.STONE && !state.skinBefore.stone()) {
                float alpha = Math.clamp(left, 0.0F, 1.0F) * (state.glimmer ? GlimmerEchoRendering.ALPHA : 1.0F);
                BoneSubmits.model(pass, collector, RenderTypes.entityTranslucent(EmperorScorpionModel.texture(state.skinBefore, state.glimmer)), 1,
                        pass.packedLight(), pass.packedOverlay(), ARGB.color(Mth.floor(alpha * 255.0F), 0xFFFFFF));
            }
            if (state.glimmer) {
                BoneSubmits.model(pass, collector, RenderTypes.eyes(GlimmerEchoRendering.emissiveTexture("emperor_scorpion")), 1, 0xF000F0,
                        OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.emissiveColor());
            } else if (!state.skin.stone()) {
                BoneSubmits.model(pass, collector, RenderTypes.eyes(EmperorScorpionModel.EMISSIVE_TEXTURE), 1, 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
            }
            if (state.opening != EmperorAction.Opening.NONE) {
                Set<String> open = state.opening == EmperorAction.Opening.HEAD ? HEAD : BODY;
                BoneSubmits.bones(pass, collector, OpeningGlow.TYPE, 1, bone -> open.contains(bone.name()), OpeningGlow.gold(state.clockTime));
            }
        }
    }

    public static final class EmperorRenderState extends LivingEntityRenderState {
        private EmperorAction.Opening opening = EmperorAction.Opening.NONE;
        private EmperorSkin skin = EmperorSkin.NORMAL;
        private EmperorSkin skinBefore = EmperorSkin.NORMAL;
        private Vector2f tailAim = new Vector2f();
        private double clockTime;
        private float skinAge;
        private boolean glimmer;
        float tick;
        List<EmperorRidersLayer.Rider> riders = List.of();
    }
}
