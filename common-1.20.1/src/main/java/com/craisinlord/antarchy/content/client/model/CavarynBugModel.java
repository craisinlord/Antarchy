package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.cavaryn.BugBody;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import com.craisinlord.antarchy.content.entity.cavaryn.PackBug;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import java.util.List;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public abstract class CavarynBugModel<T extends Mob & PackBug & GeoAnimatable> extends GeoModel<T> {
    private final List<BugLegs.Leg> legs;
    private final GeoLegRig rig;

    protected CavarynBugModel(List<BugLegs.Leg> legs) {
        this.legs = legs;
        this.rig = new GeoLegRig("root", legs.stream().map(leg -> new GeoLegRig.Chain(leg.bone("leg"), leg.bone("knee"), leg.bone("foot"))).toList(),
                new Vector3f(0.0F, -1.0F, 0.0F));
    }

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        float partialTick = state.getPartialTick();
        BugBody body = animatable.body();
        this.holdWings(body.heldWings(partialTick));
        this.lean(body.nose(partialTick), body.lean(partialTick));
        float weight = body.legWeight(partialTick);
        if (weight > 0.0F) {
            this.rig.apply(this, body.ankles(animatable, partialTick), weight);
            this.keepShinsUpright(weight);
        }
    }

    private void holdWings(float amount) {
        if (amount <= 0.0F) {
            return;
        }
        for (BugLegs.Wing wing : BugLegs.SPREAD_WINGS) {
            GeoBone bone = this.bone(wing.bone());
            if (bone != null) {
                blend(bone, wing.spread(), amount);
            }
        }
    }

    private void lean(float nose, float lean) {
        GeoBone root = this.bone("root");
        if (root == null || Math.abs(nose) < 0.002F && Math.abs(lean) < 0.002F) {
            return;
        }
        Vec3 shift = BugLegs.leanShift(nose, lean);
        root.setRotX(root.getRotX() + nose);
        root.setRotZ(root.getRotZ() + lean);
        root.setPosX(root.getPosX() + (float) shift.x);
        root.setPosY(root.getPosY() + (float) shift.y);
        root.setPosZ(root.getPosZ() + (float) shift.z);
        root.resetStateChanges();
    }

    private void keepShinsUpright(float weight) {
        GeoBone root = this.bone("root");
        for (BugLegs.Leg leg : this.legs) {
            GeoBone hip = this.bone(leg.bone("leg"));
            GeoBone knee = this.bone(leg.bone("knee"));
            GeoBone foot = this.bone(leg.bone("foot"));
            if (root != null && hip != null && knee != null && foot != null) {
                blend(foot, rotation(root).mul(rotation(hip)).mul(rotation(knee)).invert().mul(leg.standingShin()), weight);
            }
        }
    }

    private GeoBone bone(String name) {
        return (GeoBone) this.getAnimationProcessor().getBone(name);
    }

    private static Quaternionf rotation(GeoBone bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    private static void blend(GeoBone bone, Quaternionf wanted, float weight) {
        float[] angles = BugLegs.angles(rotation(bone).slerp(wanted, Math.min(1.0F, weight)));
        bone.updateRotation(angles[0], angles[1], angles[2]);
        bone.resetStateChanges();
    }
}
