package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public class HiveRenderer extends EntityRenderer<AntzillaHiveEntity, HiveRenderer.HiveRenderState> {
    private static final double FAR = 46.0D;
    private static final double OUT_OF_SIGHT = 112.0D;
    private static final float DUG_IN = 10.0F;
    private static final float NOSE_UP = 75.0F;
    private static final float DEEPER = 1.5F;
    private static final double BACKS_UP = 3.0D;

    public HiveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public HiveRenderState createRenderState() {
        return new HiveRenderState();
    }

    @Override
    protected boolean affectedByCulling(AntzillaHiveEntity hive) {
        return false;
    }

    @Override
    public void extractRenderState(AntzillaHiveEntity hive, HiveRenderState state, float partialTick) {
        super.extractRenderState(hive, state, partialTick);
        state.bugs.clear();
        state.inSight = this.entityRenderDispatcher.distanceToSqr(hive) <= OUT_OF_SIGHT * OUT_OF_SIGHT;
        if (!state.inSight) {
            return;
        }
        HiveCrowd crowd = HiveCrowd.of(hive);
        double beats = hive.beats(BossClock.renderTime(partialTick));
        for (HiveCrowd.Seat seat : crowd.seats()) {
            HiveDancer dancer = seat.shown() ? HiveDancer.of(seat.place.kind()) : null;
            if (dancer != null) {
                state.bugs.computeIfAbsent(seat.place.kind(), kind -> new ArrayList<>())
                        .add(bug(hive, seat, seat.pose(dancer, beats, crowd.ticks(partialTick)), partialTick));
            }
        }
        state.crown = crowd.crown(partialTick);
        state.crownHeight = hive.height() + 1.0D;
        state.lamp = crowd.lamp(partialTick);
        state.pulse = hive.mood().silent() ? 0.0F : HiveCrowd.pulse(beats);
    }

    private static Bug bug(AntzillaHiveEntity hive, HiveCrowd.Seat seat, HiveDancer.Pose pose, float partialTick) {
        HiveKind kind = seat.place.kind();
        float share = seat.share(partialTick);
        float sunk = seat.sunk(partialTick);
        double back = kind.digs() ? 0.0D : BACKS_UP * sunk;
        double x = seat.x(share) + Math.sin(seat.place.angle()) * back;
        double y = seat.y(partialTick);
        double z = seat.z(share) + Math.cos(seat.place.angle()) * back;
        double wx = hive.getX() + x;
        double wy = hive.getY() + y;
        double wz = hive.getZ() + z;
        float scale = kind.scale() * seat.place.size();
        double reach = kind.reach() * scale + 0.5D;
        float under = kind.digs() ? Math.max(Mth.square(1.0F - share), sunk) : 0.0F;
        float depth = kind.digs() ? DUG_IN * under : (kind.reach() * scale + DEEPER) * sunk;
        Matrix4f at = new Matrix4f().translate((float) x, (float) y - depth, (float) z)
                .rotateY((180.0F + seat.yaw(partialTick)) * Mth.DEG_TO_RAD).rotateX(NOSE_UP * Mth.DEG_TO_RAD * Math.min(1.0F, under * 2.0F)).scale(scale);
        return new Bug(at, pose, seat.light(), wx, wy, wz, new AABB(wx - reach, wy - 0.5D, wz - reach, wx + reach, wy + reach * 1.7D, wz + reach));
    }

    @Override
    public void submit(HiveRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.inSight) {
            return;
        }
        state.bugs.forEach((kind, bugs) -> {
            HiveDancer dancer = HiveDancer.of(kind);
            List<Bug> seen = bugs.stream().filter(bug -> camera.cullFrustum.isVisible(bug.box)).toList();
            if (dancer != null && !seen.isEmpty()) {
                submitBugs(dancer, seen, pose, collector, camera, RenderTypes.entityCutout(kind.texture()), false);
                if (kind.glow() != null) {
                    submitBugs(dancer, seen, pose, collector, camera, RenderTypes.eyes(kind.glow()), true);
                }
            }
        });
        if (state.crown > 0.0F) {
            pose.pushPose();
            pose.translate(0.0D, state.crownHeight, 0.0D);
            HiveCrown.submit(pose, collector, state.crown, state.lamp, state.pulse);
            pose.popPose();
        }
    }

    private static void submitBugs(HiveDancer dancer, List<Bug> bugs, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, RenderType look, boolean glow) {
        collector.submitCustomGeometry(pose, look, (at, out) -> {
            for (Bug bug : bugs) {
                boolean far = camera.pos.distanceToSqr(bug.x, bug.y, bug.z) > FAR * FAR;
                dancer.draw(out, new Matrix4f(at.pose()).mul(bug.at), bug.pose, far, glow ? LightCoordsUtil.FULL_BRIGHT : bug.light);
            }
        });
    }

    public static final class HiveRenderState extends EntityRenderState {
        private final Map<HiveKind, List<Bug>> bugs = new EnumMap<>(HiveKind.class);
        private boolean inSight;
        private float crown;
        private double crownHeight;
        private float lamp;
        private float pulse;
    }

    private record Bug(Matrix4f at, HiveDancer.Pose pose, int light, double x, double y, double z, AABB box) {
    }
}
