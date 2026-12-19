package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.jerry.JerryBody;
import com.craisinlord.anthology.legs.LegPose;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

final class JerryLegs {
    private JerryLegs() {
    }

    static void apply(GeoModel<JerryEntity> model, JerryEntity jerry, float partialTick) {
        JerryBody body = jerry.body();
        float weight = body.legWeight(partialTick);
        GeoBone root = (GeoBone) model.getAnimationProcessor().getBone("root");
        if (root == null) {
            return;
        }
        float dip = body.dip(partialTick);
        float lean = body.lean(partialTick);
        float roll = body.roll(partialTick);
        if (weight <= 0.0F) {
            root.setRotX(root.getRotX() + lean);
            root.resetStateChanges();
            return;
        }
        LegPose pose = body.legs(jerry, partialTick);
        root.setRotX(root.getRotX() + lean + pose.pitch() * weight);
        root.setRotZ(root.getRotZ() + (pose.roll() + roll) * weight);
        root.setPosY(Mth.lerp(weight, root.getPosY(), JerryLegSolver.STANDING_HEIGHT) + (float) ((pose.lift() - dip) * JerryLegSolver.PIXELS) * weight);
        root.resetStateChanges();
        for (int i = 0; i < JerryLegSolver.LEGS.size(); i++) {
            JerryLegSolver.Leg leg = JerryLegSolver.LEGS.get(i);
            GeoBone thigh = (GeoBone) model.getAnimationProcessor().getBone(leg.thigh());
            GeoBone shin = (GeoBone) model.getAnimationProcessor().getBone(leg.shin());
            GeoBone foot = (GeoBone) model.getAnimationProcessor().getBone(leg.foot());
            if (thigh == null || shin == null || foot == null) {
                continue;
            }
            double[] angles = JerryLegSolver.solve(leg, joint(root), joint(thigh), joint(shin), joint(foot), pose.foot(i));
            turn(thigh, leg.thighX(), angles[0], angles[1], weight);
            turn(shin, 0.0D, 0.0D, angles[2], weight);
            turn(foot, 0.0D, 0.0D, angles[3], weight);
        }
    }

    private static JerryLegSolver.Joint joint(GeoBone bone) {
        return new JerryLegSolver.Joint(bone.getPosX(), bone.getPosY(), bone.getPosZ(), bone.getPivotX(), bone.getPivotY(), bone.getPivotZ(),
                bone.getRotX(), bone.getRotY(), bone.getRotZ());
    }

    private static void turn(GeoBone bone, double x, double y, double z, float weight) {
        bone.updateRotation(Mth.lerp(weight, bone.getRotX(), (float) x), Mth.lerp(weight, bone.getRotY(), (float) y), Mth.lerp(weight, bone.getRotZ(), (float) z));
        bone.resetStateChanges();
    }
}
