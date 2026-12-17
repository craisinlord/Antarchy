package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenMove;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

final class QueenLookThrough {
    private static final double FOLLOW_TICKS = 1.5D;
    private static final double REAR_DEGREES = 16.0D;
    private static final double TILT_DEGREES = 6.0D;

    private final Map<QueenHead, Vec3> shown = new EnumMap<>(QueenHead.class);
    private double last;

    void apply(QueenEntity queen, QueenModel model, float partialTick) {
        double time = BossClock.renderTime(partialTick);
        double follow = 1.0D - Math.exp(-Mth.clamp(time - this.last, 0.0D, 10.0D) / FOLLOW_TICKS);
        this.last = time;
        for (QueenHead head : QueenHead.values()) {
            QueenTrack track = QueenTrack.of(head);
            QueenMove move = queen.move(track);
            double played = queen.moveTime(track, time);
            float share = move.playing(played) ? (float) Math.max(QueenPose.peekShare(move, played), QueenPose.aimShare(move, played)) : 0.0F;
            if (share <= 0.0F) {
                this.shown.remove(head);
                continue;
            }
            Vec3 angles = this.shown.merge(head, queen.lookThrough(head), (is, want) -> is.lerp(want, follow));
            boolean upright = move.aims();
            double pitch = angles.y - nod(move, played);
            Vec3 way = upright ? QueenPose.aimWay(angles.x, pitch) : QueenPose.peekWay(angles.x, pitch);
            double tilt = upright ? 0.0D : TILT_DEGREES * Math.sin(time * 0.09D + head.ordinal() * 2.1D);
            model.getBone(head.headBone()).ifPresent(bone -> aim(bone, way, upright, tilt, share));
        }
    }

    private static double nod(QueenMove move, double played) {
        if (move != QueenMove.PEEK_FIRE) {
            return 0.0D;
        }
        return REAR_DEGREES * Math.sin(Math.PI * Mth.clamp(played / (QueenMove.PEEK_SHOT - 0.1D), 0.0D, 1.0D));
    }

    private static void aim(GeoBone bone, Vec3 way, boolean upright, double tilt, float share) {
        Vector3f back = way.multiply(-1.0D, -1.0D, 1.0D).toVector3f();
        Vector3f up = new Vector3f(0.0F, upright ? 1.0F : -1.0F, 0.0F);
        up.sub(new Vector3f(back).mul(up.dot(back))).normalize();
        Vector3f right = new Vector3f(up).cross(back);
        Quaternionf wanted = new Quaternionf().setFromNormalized(new Matrix3f(right, up, back)).rotateZ((float) Math.toRadians(tilt));
        Quaternionf parent = new Quaternionf();
        for (GeoBone above = bone.getParent(); above != null; above = above.getParent()) {
            parent.premul(turn(above));
        }
        Vector3f angles = turn(bone).slerp(parent.invert().mul(wanted), share).getEulerAnglesZYX(new Vector3f());
        bone.setRotX(angles.x);
        bone.setRotY(angles.y);
        bone.setRotZ(angles.z);
    }

    private static Quaternionf turn(GeoBone bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }
}
