package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

final class CeilingSwipe extends EmperorAttack {
    private static final double[] HITS = {1.75D, 3.0D, 4.25D};
    private static final double TURN_UNTIL = 0.45D;
    private static final double REACH = 6.4D;
    private static final double HEIGHT = 3.2D;
    private static final double ARC = Math.PI / 3.0D;

    CeilingSwipe(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.SNAP;
    }

    @Override
    boolean fits() {
        LivingEntity target = this.fight.target();
        return target != null && this.local(target).horizontalDistance() <= REACH;
    }

    @Override
    protected void script() {
        this.look();
        for (double hit : HITS) {
            this.at(hit - 1.0D, this::look);
            this.at(hit - TURN_UNTIL, this::hold);
            this.at(hit, this::swipe);
            this.strikeSound(hit, 1.5F, 0.95F);
        }
    }

    private Vec3 local(LivingEntity foe) {
        GravityDirection gravity = GravityApi.getGravityDirection(this.boss);
        return GravityRotationUtil.vecWorldToPlayer(foe.position().subtract(this.boss.position()), gravity);
    }

    private void look() {
        LivingEntity target = this.fight.target();
        if (target != null) {
            this.face(EmperorFight.angleTo(Vec3.ZERO, this.local(target)));
        }
    }

    private void swipe() {
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * EmperorStrike.Kind.CLAW.damage * EmperorFight.HIT_SCALE;
        for (LivingEntity foe : this.fight.foes()) {
            Vec3 at = this.local(foe);
            double off = Mth.wrapDegrees(Math.toDegrees(EmperorFight.angleTo(Vec3.ZERO, at) - this.boss.facingAngle()));
            if (at.horizontalDistance() <= REACH && Math.abs(at.y) <= HEIGHT && Math.abs(Math.toRadians(off)) <= ARC) {
                DamageSource source = this.fight.level().damageSources().mobAttack(this.boss);
                foe.hurtServer(this.fight.level(), source, BossArmor.soften(this.fight.level(), foe, source, damage));
            }
        }
    }
}
