package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.vfx.QueenChargePainting;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class QueenBeamRenderer extends EntityRenderer<QueenBeamEntity, QueenBeamRenderer.BeamRenderState> {
    private static final int SIDES = 14;
    private static final Map<Identifier, RenderType> SWIRLS = new HashMap<>();

    public QueenBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public BeamRenderState createRenderState() {
        return new BeamRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenBeamEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(QueenBeamEntity entity, BeamRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        QueenChargePainting.open(entity);
    }

    static RenderType swirl(Identifier texture) {
        return SWIRLS.computeIfAbsent(texture, location -> RenderTypes.energySwirl(location, 0.0F, 0.0F));
    }

    static void drawTube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll,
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

    public static final class BeamRenderState extends EntityRenderState {
    }
}
