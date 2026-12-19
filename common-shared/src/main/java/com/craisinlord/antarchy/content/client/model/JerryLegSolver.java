package com.craisinlord.antarchy.content.client.model;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3d;
import org.joml.Matrix4d;
import org.joml.Vector3d;

public final class JerryLegSolver {
    public static final float STANDING_HEIGHT = 4.0F;
    public static final double PIXELS = 16.0D;
    private static final int TRIES = 12;
    private static final double CLOSE = 0.01D * PIXELS;
    private static final double DAMPING = 0.1313D * PIXELS * PIXELS;
    private static final double NUDGE = 1.0E-3D;
    private static final double BIGGEST_TURN = Math.toRadians(15.0D);
    public static final List<Leg> LEGS = List.of(
            leg("rightFront", 48.5D, -8.5D, 9.57D, -11.6D, -44.97D, 30.0D, -47.5D),
            leg("rightBack", 48.5D, 1.5D, -14.41D, 26.25D, -29.69D, 7.5D, -50.0D),
            leg("leftFront", -48.5D, -8.5D, 9.57D, 11.6D, 44.97D, -30.0D, 47.5D),
            leg("leftBack", -48.5D, 1.5D, -14.41D, -26.25D, 29.69D, -7.5D, 50.0D));

    private JerryLegSolver() {
    }

    private static Leg leg(String name, double tipX, double tipZ, double thighX, double thighY, double thighZ, double leg, double foot) {
        return new Leg(name + "Thigh", name + "Leg", name + "Foot", new Vector3d(tipX, 32.5D, tipZ), -Math.toRadians(thighX),
                new double[]{-Math.toRadians(thighY), Math.toRadians(thighZ), Math.toRadians(leg), Math.toRadians(foot)});
    }

    public static double[] solve(Leg leg, Joint root, Joint thigh, Joint shin, Joint foot, Vec3 spotInBlocks) {
        Matrix4d base = new Matrix4d();
        step(base, root, root.rotX(), root.rotY(), root.rotZ());
        Vector3d spot = new Vector3d(spotInBlocks.x * PIXELS, spotInBlocks.y * PIXELS, -spotInBlocks.z * PIXELS);
        double[] angles = leg.standing().clone();
        for (int i = 0; i < TRIES; i++) {
            Vector3d here = reach(leg, base, thigh, shin, foot, angles);
            Vector3d miss = new Vector3d(spot).sub(here);
            if (miss.length() < CLOSE) {
                break;
            }
            Vector3d[] slopes = new Vector3d[angles.length];
            Matrix3d square = new Matrix3d().scaling(DAMPING);
            for (int k = 0; k < angles.length; k++) {
                double before = angles[k];
                angles[k] = before + NUDGE;
                Vector3d slope = reach(leg, base, thigh, shin, foot, angles).sub(here).div(NUDGE);
                angles[k] = before;
                slopes[k] = slope;
                square.add(new Matrix3d(slope.x * slope.x, slope.x * slope.y, slope.x * slope.z, slope.y * slope.x, slope.y * slope.y, slope.y * slope.z,
                        slope.z * slope.x, slope.z * slope.y, slope.z * slope.z));
            }
            Vector3d pull = square.invert().transform(miss);
            for (int k = 0; k < angles.length; k++) {
                angles[k] += Math.max(-BIGGEST_TURN, Math.min(BIGGEST_TURN, slopes[k].dot(pull)));
            }
        }
        return angles;
    }

    private static Vector3d reach(Leg leg, Matrix4d base, Joint thigh, Joint shin, Joint foot, double[] angles) {
        Matrix4d at = new Matrix4d(base);
        step(at, thigh, leg.thighX(), angles[0], angles[1]);
        step(at, shin, 0.0D, 0.0D, angles[2]);
        step(at, foot, 0.0D, 0.0D, angles[3]);
        return at.transformPosition(new Vector3d(leg.tip()));
    }

    private static void step(Matrix4d at, Joint bone, double x, double y, double z) {
        at.translate(-bone.posX() + bone.pivotX(), bone.posY() + bone.pivotY(), bone.posZ() + bone.pivotZ())
                .rotateZYX(z, y, x)
                .translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());
    }

    public record Joint(double posX, double posY, double posZ, double pivotX, double pivotY, double pivotZ, double rotX, double rotY, double rotZ) {
    }

    public record Leg(String thigh, String shin, String foot, Vector3d tip, double thighX, double[] standing) {
    }
}
