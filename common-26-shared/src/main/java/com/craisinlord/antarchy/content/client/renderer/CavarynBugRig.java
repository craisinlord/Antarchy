package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.cavaryn.BugBody;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import com.craisinlord.antarchy.content.entity.cavaryn.PackBug;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CavarynBugRig {
    private static final DataTicket<LegPose> LEG_POSE = DataTicket.create("antarchy_cavaryn_bug_leg_pose", LegPose.class);
    private static final DataTicket<Float> LEG_WEIGHT = DataTicket.create("antarchy_cavaryn_bug_leg_weight", Float.class);
    private static final DataTicket<Float> NOSE = DataTicket.create("antarchy_cavaryn_bug_nose", Float.class);
    private static final DataTicket<Float> LEAN = DataTicket.create("antarchy_cavaryn_bug_lean", Float.class);
    private static final DataTicket<Float> HELD_WINGS = DataTicket.create("antarchy_cavaryn_bug_held_wings", Float.class);

    private final List<BugLegs.Leg> legs;
    private final GeoLegRig rig;

    CavarynBugRig(List<BugLegs.Leg> legs) {
        this.legs = legs;
        this.rig = new GeoLegRig("root", legs.stream().map(leg -> new GeoLegRig.Chain(leg.bone("leg"), leg.bone("knee"), leg.bone("foot"))).toList(),
                new Vector3f(0.0F, -1.0F, 0.0F));
    }

    <T extends Mob & PackBug> void extract(T animatable, LivingEntityRenderState renderState, float partialTick) {
        BugBody body = animatable.body();
        float weight = body.legWeight(partialTick);
        GeoRenderState state = (GeoRenderState) renderState;
        state.addGeckolibData(LEG_WEIGHT, weight);
        state.addGeckolibData(LEG_POSE, weight <= 0.0F ? null : body.ankles(animatable, partialTick));
        state.addGeckolibData(NOSE, body.nose(partialTick));
        state.addGeckolibData(LEAN, body.lean(partialTick));
        state.addGeckolibData(HELD_WINGS, body.heldWings(partialTick));
    }

    void pose(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        float held = pass.getOrDefaultGeckolibData(HELD_WINGS, 0.0F);
        if (held > 0.0F) {
            for (BugLegs.Wing wing : BugLegs.SPREAD_WINGS) {
                snapshots.get(wing.bone()).ifPresent(bone -> blend(bone, wing.spread(), held));
            }
        }
        this.lean(snapshots, pass.getOrDefaultGeckolibData(NOSE, 0.0F), pass.getOrDefaultGeckolibData(LEAN, 0.0F));
        LegPose feet = pass.getGeckolibData(LEG_POSE);
        if (feet != null) {
            float weight = pass.getOrDefaultGeckolibData(LEG_WEIGHT, 0.0F);
            this.rig.apply(snapshots, feet, weight);
            this.keepShinsUpright(snapshots, weight);
        }
    }

    private void lean(BoneSnapshots snapshots, float nose, float lean) {
        if (Math.abs(nose) < 0.002F && Math.abs(lean) < 0.002F) {
            return;
        }
        Vec3 shift = BugLegs.leanShift(nose, lean);
        snapshots.get("root").ifPresent(root -> {
            root.setRotX(root.getRotX() + nose);
            root.setRotZ(root.getRotZ() + lean);
            root.setTranslation(root.getTranslateX() + (float) shift.x, root.getTranslateY() + (float) shift.y, root.getTranslateZ() + (float) shift.z);
        });
    }

    private void keepShinsUpright(BoneSnapshots snapshots, float weight) {
        BoneSnapshot root = snapshots.get("root").orElse(null);
        for (BugLegs.Leg leg : this.legs) {
            BoneSnapshot hip = snapshots.get(leg.bone("leg")).orElse(null);
            BoneSnapshot knee = snapshots.get(leg.bone("knee")).orElse(null);
            BoneSnapshot foot = snapshots.get(leg.bone("foot")).orElse(null);
            if (root != null && hip != null && knee != null && foot != null) {
                blend(foot, rotation(root).mul(rotation(hip)).mul(rotation(knee)).invert().mul(leg.standingShin()), weight);
            }
        }
    }

    private static Quaternionf rotation(BoneSnapshot bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    private static void blend(BoneSnapshot bone, Quaternionf wanted, float weight) {
        float[] angles = BugLegs.angles(rotation(bone).slerp(wanted, Math.min(1.0F, weight)));
        bone.setRotation(angles[0], angles[1], angles[2]);
    }
}
