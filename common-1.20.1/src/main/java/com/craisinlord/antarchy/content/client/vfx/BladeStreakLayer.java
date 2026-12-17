package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class BladeStreakLayer<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T> {
    private static final float PIXELS = 16.0F;

    private final List<Blade<T>> blades;
    private final Map<T, List<BladeStreak>> streaks = new WeakHashMap<>();
    private final Vector3f drawnAt = new Vector3f();

    @SafeVarargs
    BladeStreakLayer(GeoRenderer<T> renderer, Blade<T>... blades) {
        super(renderer);
        this.blades = List.of(blades);
    }

    List<Blade<T>> blades() {
        return this.blades;
    }

    public boolean isShowing(T mob) {
        if (this.streaks.containsKey(mob)) {
            return true;
        }
        for (Blade<T> blade : this.blades) {
            if (blade.swing.isOn(mob, 1.0F)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void preRender(PoseStack poseStack, T mob, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                          MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        poseStack.last().pose().getTranslation(this.drawnAt);
    }

    @Override
    public void renderForBone(PoseStack poseStack, T mob, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                              @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        for (int i = 0; i < this.blades.size(); i++) {
            Blade<T> blade = this.blades.get(i);
            if (blade.bone.equals(bone.getName())) {
                this.follow(poseStack.last().pose(), mob, blade, partialTick);
            }
        }
    }

    private void follow(Matrix4f pose, T mob, Blade<T> blade, float partialTick) {
        if (ShadowPass.isDrawing()) {
            return;
        }
        boolean swinging = blade.swing.isOn(mob, partialTick);
        List<BladeStreak> streaks = this.streaks.get(mob);
        BladeStreak open = streaks == null ? null : open(streaks, blade);
        if (!swinging) {
            if (open != null) {
                open.close();
            }
            return;
        }
        double now = BossClock.renderTime(partialTick);
        Vector3d stands = stands(mob, partialTick);
        if (open != null && open.lostTrack(now, stands)) {
            streaks.remove(open);
            open = null;
        }
        if (open == null) {
            open = new BladeStreak(blade, blade.look.texture(mob), blade.seconds);
            if (streaks == null) {
                streaks = new ArrayList<>();
                this.streaks.put(mob, streaks);
            }
            streaks.add(open);
        }
        open.add(now, stands, this.place(pose, blade.outer, stands), this.place(pose, blade.inner, stands));
    }

    @Nullable
    private static BladeStreak open(List<BladeStreak> streaks, Blade<?> blade) {
        for (BladeStreak streak : streaks) {
            if (streak.follows(blade)) {
                return streak;
            }
        }
        return null;
    }

    private Vector3d place(Matrix4f pose, Vector3f pixels, Vector3d stands) {
        Vector3f at = pose.transformPosition(-pixels.x / PIXELS, pixels.y / PIXELS, pixels.z / PIXELS, new Vector3f()).sub(this.drawnAt);
        RenderSystem.getInverseViewRotationMatrix().transform(at);
        return new Vector3d(at).add(stands);
    }

    private static Vector3d stands(LivingEntity mob, float partialTick) {
        return new Vector3d(Mth.lerp(partialTick, mob.xOld, mob.getX()), Mth.lerp(partialTick, mob.yOld, mob.getY()),
                Mth.lerp(partialTick, mob.zOld, mob.getZ()));
    }

    @Override
    public void render(PoseStack poseStack, T mob, BakedGeoModel bakedModel, @Nullable RenderType renderType, MultiBufferSource bufferSource,
                       @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        List<BladeStreak> streaks = this.streaks.get(mob);
        if (streaks == null || ShadowPass.isDrawing()) {
            return;
        }
        double now = BossClock.renderTime(partialTick);
        streaks.removeIf(streak -> streak.isGone(now));
        if (streaks.isEmpty()) {
            this.streaks.remove(mob);
            return;
        }
        Vector3d shift = stands(mob, partialTick).negate();
        Matrix3f view = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).transpose();
        Vector3f up = view.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        for (BladeStreak streak : streaks) {
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(streak.texture()));
            streak.draw(now, shift, (at, u, v) -> {
                Vector3f seen = view.transform(new Vector3f((float) at.x, (float) at.y, (float) at.z)).add(this.drawnAt);
                consumer.vertex(seen.x, seen.y, seen.z, 1.0F, 1.0F, 1.0F, 1.0F, u, v,
                        OverlayTexture.NO_OVERLAY, packedLight, up.x, up.y, up.z);
            });
        }
    }

    @FunctionalInterface
    interface Swing<T> {
        boolean isOn(T mob, float partialTick);
    }

    @FunctionalInterface
    interface Look<T> {
        ResourceLocation texture(T mob);
    }

    record Blade<T>(String bone, Vector3f outer, Vector3f inner, double seconds, Look<T> look, Swing<T> swing) {
    }
}
