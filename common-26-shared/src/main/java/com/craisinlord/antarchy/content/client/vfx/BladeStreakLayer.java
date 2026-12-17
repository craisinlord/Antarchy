package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class BladeStreakLayer<T extends LivingEntity & GeoAnimatable, R extends LivingEntityRenderState> extends GeoRenderLayer<T, Void, R> {
    private static final DataTicket<Moment> MOMENT = DataTicket.create("antarchy_blade_streak_moment", Moment.class);
    private static final float PIXELS = 16.0F;

    private final List<Blade<T>> blades;
    private final Map<LivingEntity, List<BladeStreak>> streaks = new WeakHashMap<>();
    private final Vector3f drawnAt = new Vector3f();

    @SafeVarargs
    BladeStreakLayer(GeoRenderer<T, Void, R> renderer, Blade<T>... blades) {
        super(renderer);
        this.blades = List.of(blades);
    }

    @Override
    public void addRenderData(T mob, Void relatedObject, R state, float partialTick) {
        Identifier[] swings = new Identifier[this.blades.size()];
        for (int i = 0; i < swings.length; i++) {
            Blade<T> blade = this.blades.get(i);
            swings[i] = blade.swing.isOn(mob, partialTick) ? blade.look.texture(mob) : null;
        }
        state.addGeckolibData(MOMENT, new Moment(mob, BossClock.renderTime(partialTick), stands(mob, partialTick), swings));
    }

    @Override
    public void preRender(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
        pass.getPreRenderMatrixState().getTranslation(this.drawnAt);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> register) {
        for (int i = 0; i < this.blades.size(); i++) {
            int index = i;
            pass.model().getBone(this.blades.get(i).bone)
                    .ifPresent(bone -> register.accept(bone, (posed, posedBone, collector) -> this.follow(posed, posedBone, index)));
        }
    }

    private void follow(RenderPassInfo<R> pass, GeoBone bone, int index) {
        Moment moment = pass.getGeckolibData(MOMENT);
        if (moment == null || ShadowPass.isDrawing()) {
            return;
        }
        Blade<T> blade = this.blades.get(index);
        Identifier texture = moment.swings[index];
        List<BladeStreak> streaks = this.streaks.get(moment.mob);
        BladeStreak open = streaks == null ? null : open(streaks, blade);
        if (texture == null) {
            if (open != null) {
                open.close();
            }
            return;
        }
        if (open != null && open.lostTrack(moment.now, moment.stands)) {
            streaks.remove(open);
            open = null;
        }
        if (open == null) {
            open = new BladeStreak(blade, texture, blade.seconds);
            if (streaks == null) {
                streaks = new ArrayList<>();
                this.streaks.put(moment.mob, streaks);
            }
            streaks.add(open);
        }
        PoseStack poseStack = pass.poseStack();
        poseStack.pushPose();
        bone.translateAwayFromPivotPoint(poseStack);
        Matrix4f pose = poseStack.last().pose();
        open.add(moment.now, moment.stands, this.place(pose, blade.outer, moment.stands), this.place(pose, blade.inner, moment.stands));
        poseStack.popPose();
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
        return new Vector3d(at).add(stands);
    }

    private static Vector3d stands(LivingEntity mob, float partialTick) {
        return new Vector3d(Mth.lerp(partialTick, mob.xOld, mob.getX()), Mth.lerp(partialTick, mob.yOld, mob.getY()),
                Mth.lerp(partialTick, mob.zOld, mob.getZ()));
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
        Moment moment = pass.getGeckolibData(MOMENT);
        if (!pass.willRender() || moment == null || ShadowPass.isDrawing()) {
            return;
        }
        List<BladeStreak> streaks = this.streaks.get(moment.mob);
        if (streaks == null) {
            return;
        }
        double now = moment.now;
        streaks.removeIf(streak -> streak.isGone(now));
        if (streaks.isEmpty()) {
            this.streaks.remove(moment.mob);
            return;
        }
        Vector3d shift = new Vector3d(moment.stands).negate().add(this.drawnAt.x, this.drawnAt.y, this.drawnAt.z);
        int light = pass.packedLight();
        PoseStack unrotated = new PoseStack();
        for (BladeStreak streak : streaks) {
            collector.order(2).submitCustomGeometry(unrotated, RenderTypes.entityCutout(streak.texture()), (pose, buffer) ->
                    streak.draw(now, shift, (at, u, v) -> buffer.addVertex(pose.pose(), (float) at.x, (float) at.y, (float) at.z).setColor(0xFFFFFFFF)
                            .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F)));
        }
    }

    private record Moment(LivingEntity mob, double now, Vector3d stands, Identifier[] swings) {
    }

    @FunctionalInterface
    interface Swing<T> {
        boolean isOn(T mob, float partialTick);
    }

    @FunctionalInterface
    interface Look<T> {
        Identifier texture(T mob);
    }

    record Blade<T>(String bone, Vector3f outer, Vector3f inner, double seconds, Look<T> look, Swing<T> swing) {
    }
}
