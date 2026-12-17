package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.craisinlord.antarchy.content.entity.antzilla.HiveShape;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
    private static final int EYES_PER_MOUTH = 3;
    private static final double EYES_AT = 52.0D;
    private static final float EYE = 0.13F;
    private static final float DUG_IN = 10.0F;
    private static final float NOSE_UP = 75.0F;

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
        state.time = BossClock.renderTime(partialTick);
        double beats = hive.beats(state.time);
        for (HiveCrowd.Seat seat : crowd.seats()) {
            HiveDancer dancer = seat.shown() ? HiveDancer.of(seat.place.kind()) : null;
            if (dancer != null) {
                state.bugs.computeIfAbsent(seat.place.kind(), kind -> new ArrayList<>())
                        .add(bug(hive, seat, seat.pose(dancer, beats, crowd.ticks(partialTick)), partialTick));
            }
        }
        state.eyes = hive.mood().eyes() ? (float) Math.clamp(hive.moodTime(state.time) / 10.0D, 0.0D, 1.0D) : 0.0F;
        state.crown = crowd.crown(partialTick);
        state.crownHeight = hive.height() + 1.0D;
        state.lamp = crowd.lamp(partialTick);
        state.pulse = hive.mood().silent() ? 0.0F : HiveCrowd.pulse(beats);
    }

    private static Bug bug(AntzillaHiveEntity hive, HiveCrowd.Seat seat, HiveDancer.Pose pose, float partialTick) {
        HiveKind kind = seat.place.kind();
        float share = seat.share(partialTick);
        double x = seat.x(share);
        double y = seat.y(partialTick);
        double z = seat.z(share);
        double wx = hive.getX() + x;
        double wy = hive.getY() + y;
        double wz = hive.getZ() + z;
        float scale = kind.scale() * seat.place.size();
        double reach = kind.reach() * scale + 0.5D;
        float under = kind.digs() ? Mth.square(1.0F - share) : 0.0F;
        Matrix4f at = new Matrix4f().translate((float) x, (float) y - DUG_IN * under, (float) z)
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
        if (state.eyes > 0.0F) {
            double time = state.time;
            float seen = state.eyes;
            collector.submitCustomGeometry(pose, RenderTypes.lightning(), (at, out) -> drawEyes(time, seen, at.pose(), out));
        }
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

    private static void drawEyes(double time, float seen, Matrix4f at, VertexConsumer out) {
        for (int mouth = 0; mouth < HiveShape.MOUTHS; mouth++) {
            double angle = HiveShape.mouthAngle(mouth);
            float sin = (float) Math.sin(angle);
            float cos = (float) Math.cos(angle);
            for (int i = 0; i < EYES_PER_MOUTH; i++) {
                int seed = mouth * 7 + i * 3;
                if (Mth.positiveModulo(time + seed * 23.0D, 70.0D + seed % 5 * 11.0D) < 4.0D) {
                    continue;
                }
                float side = (i - 1) * 1.15F + (seed % 3 - 1) * 0.2F;
                float up = HiveShape.SHELF_HEIGHT + 0.55F + seed % 4 * 0.38F;
                float r = (float) EYES_AT + i * 0.5F;
                for (int eye = -1; eye <= 1; eye += 2) {
                    float along = side + eye * 0.22F;
                    square(out, at, sin * r + cos * along, up, cos * r - sin * along, cos * EYE, -sin * EYE, seen);
                }
            }
        }
    }

    private static void square(VertexConsumer out, Matrix4f at, float x, float y, float z, float ax, float az, float seen) {
        for (int turn = -1; turn <= 1; turn += 2) {
            float dx = ax * turn;
            float dz = az * turn;
            corner(out, at, x - dx, y - EYE, z - dz, seen);
            corner(out, at, x + dx, y - EYE, z + dz, seen);
            corner(out, at, x + dx, y + EYE, z + dz, seen);
            corner(out, at, x - dx, y + EYE, z - dz, seen);
        }
    }

    private static void corner(VertexConsumer out, Matrix4f at, float x, float y, float z, float seen) {
        out.addVertex(at, x, y, z).setColor(1.0F, 0.72F, 0.12F, 0.5F * seen);
    }

    public static final class HiveRenderState extends EntityRenderState {
        private final Map<HiveKind, List<Bug>> bugs = new EnumMap<>(HiveKind.class);
        private boolean inSight;
        private double time;
        private float eyes;
        private float crown;
        private double crownHeight;
        private float lamp;
        private float pulse;
    }

    private record Bug(Matrix4f at, HiveDancer.Pose pose, int light, double x, double y, double z, AABB box) {
    }
}
