package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class SwatAttack extends AntzillaAttack {
    static final double HIT = 1.8D;
    static final double TELL = 1.6D;
    private static final double RADIUS = 13.5D;
    private static final double HALF_ANGLE = 1.25D;

    private final boolean left;

    SwatAttack(AntzillaFight fight) {
        super(fight);
        this.left = fight.random().nextBoolean();
    }

    @Override
    protected AntzillaAction action() {
        return this.left ? AntzillaAction.SWAT_LEFT : AntzillaAction.SWAT;
    }

    @Override
    protected void script() {
        this.hold();
        this.at(0.0D, () -> this.sound(AntzillaSounds.RATTLE.get(), 2.5F, 1.0F));
        this.at(HIT - TELL, () -> swing(this, 0.0D));
    }

    static void swing(AntzillaAttack attack, double offset) {
        Vec3 center = attack.ground();
        double behind = attack.boss.facingAngle() + Math.PI;
        GroundMark mark = attack.wedge(center, RADIUS, HALF_ANGLE, behind, offset + HIT - TELL, offset + HIT, 0.0D, 0.0D);
        attack.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.SWAT, () -> {
            attack.boss.shake(0.3F, 8);
            attack.fight.effects().slam(attack.fight.onFloor(AntzillaFight.off(center, behind, RADIUS * 0.6D)), 3.0D);
        }).unmarked());
    }
}
