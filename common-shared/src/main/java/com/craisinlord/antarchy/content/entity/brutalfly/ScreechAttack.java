package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class ScreechAttack extends BrutalflyAttack {
    static final double RATE = 0.95D;
    static final double LENGTH = 4.0D / RATE;
    static final double BLAST = 0.79D / RATE;
    static final double IN_FACE = 6.0D;
    static final double IN_FACE_ANGLE = Math.toRadians(60.0D);
    static final double RANGE = 16.0D;
    static final double SEES = 14.0D;
    private static final double HALF_ANGLE = Math.toRadians(65.0D);
    private static final double LOCK_BEFORE = 0.3D;
    private static final double BLAST_HOLD = 0.2D;
    private static final double TURN = 1.2D;
    private static final double STING = 1.55D;

    ScreechAttack(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.SCREECH;
    }

    @Override
    boolean fits() {
        return someoneAhead(this.fight, SEES);
    }

    static boolean someoneInFace(BrutalflyFight fight) {
        return someoneAhead(fight, IN_FACE);
    }

    private static boolean someoneAhead(BrutalflyFight fight, double range) {
        BrutalflyEntity boss = fight.boss();
        Vec3 head = boss.head();
        for (Player player : fight.players()) {
            double angle = BossGeometry.angleTo(boss.position(), player.position());
            double turn = Math.abs(BrutalflyEntity.turnBetween(boss.facingAngle(), angle));
            if (BossGeometry.flatDistance(head, player.position()) < range && turn < IN_FACE_ANGLE) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void script() {
        this.track();
        this.sound(AntarchySoundEvents.BRUTALFLY_SCREECH.get(), 4.0F, 1.0F);
        double aimed = BLAST - LOCK_BEFORE;
        this.at(aimed, () -> {
            double angle = this.aim();
            this.face(angle);
            Vec3 here = this.boss.position();
            Vec3 head = this.boss.head();
            Vec3 mouth = BossGeometry.off(here, angle, BossGeometry.flatDistance(here, head)).add(0.0D, head.y - here.y, 0.0D);
            GroundMark cone = this.wedge(this.fight.onFloor(mouth), RANGE, HALF_ANGLE, angle, aimed, BLAST, BLAST_HOLD);
            this.fight.strike(new BrutalflyStrike(cone, BrutalflyStrike.Kind.SCREECH,
                    () -> this.fight.effects().screech(mouth, angle)));
        });
        this.at(TURN, this::track);
        double lock = StingAttack.sting(this, STING);
        StingAttack.scuttleIn(this, lock + StingAttack.SCUTTLE_AFTER_LOCK);
    }
}
