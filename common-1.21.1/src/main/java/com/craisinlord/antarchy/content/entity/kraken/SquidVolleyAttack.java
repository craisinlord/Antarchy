package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SquidVolleyAttack extends KrakenAttack {
    static final double FIRST_CRY = 0.3D;
    static final double SECOND_CRY = 3.9D;
    static final double LENGTH = 9.0D;
    private static final double LONE_LENGTH = 4.0D;
    private static final double LONE_FIRE = 2.4D;
    private static final double LONE_TELL = 1.1D;
    private static final double LEAP = 1.0D;
    private static final double SETTLE = 0.1D;
    private static final double HANG_DISTANCE = 15.0D;
    private static final double HANG_HEIGHT = 9.0D;
    private static final double HANG_STEP = 2.2D;
    private static final double BEHIND = 12.0D;
    private static final double BEHIND_HEIGHT = 2.2D;
    private static final double BODY_TURN = Math.PI / 9.0D;
    private static final int BODY_TURNS = 9;
    private static final double OUT_OF_SEA = 3.0D;
    private static final double BELOW_HANG = 7.0D;
    private static final double HIGH_ABOVE_SEA = 20.0D;
    private static final double[][] VOLLEY = {
            {2.9D, -2.6D, 1.05D}, {3.75D, 2.2D, 1.05D}, {4.6D, 3.4D, 1.05D}, {5.9D, -2.0D, 1.1D},
            {5.95D, 2.5D, 1.1D}, {7.1D, -2.9D, 1.1D}, {7.15D, Double.NaN, 1.1D}};

    private final LivingEntity victim;
    private final boolean lone;

    SquidVolleyAttack(KrakenFight fight, LivingEntity victim) {
        this(fight, victim, false);
    }

    private SquidVolleyAttack(KrakenFight fight, LivingEntity victim, boolean lone) {
        super(fight);
        this.victim = victim;
        this.lone = lone;
    }

    static SquidVolleyAttack lone(KrakenFight fight, LivingEntity victim) {
        return new SquidVolleyAttack(fight, victim, true);
    }

    @Override
    protected KrakenAction action() {
        return this.lone ? KrakenAction.NONE : KrakenAction.SQUIDS;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        if (this.lone) {
            this.until(LONE_LENGTH);
            double angle = this.fight.random().nextDouble() * Mth.TWO_PI;
            this.at(LONE_FIRE - LONE_TELL - LEAP, () -> this.launch(LONE_FIRE, angle, LONE_TELL, 0));
            return;
        }
        this.track(this.victim);
        this.at(FIRST_CRY, () -> this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 3.0F, 1.1F));
        this.at(SECOND_CRY, () -> this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 3.0F, 1.15F));
        for (int i = 0; i < VOLLEY.length; i++) {
            double[] shot = VOLLEY[i];
            int index = i;
            this.at(shot[0] - shot[2] - LEAP, () -> this.launch(shot[0], shot[1], shot[2], index));
        }
    }

    private void launch(double fire, double angle, double tell, int index) {
        if (!this.fight.canHit(this.victim)) {
            return;
        }
        Vec3 me = this.victim.position();
        Vec3 hang = Double.isNaN(angle) ? this.behind(me) : me.add(Math.sin(angle) * HANG_DISTANCE, HANG_HEIGHT + index % 3 * HANG_STEP, Math.cos(angle) * HANG_DISTANCE);
        hang = this.clear(this.besideBody(hang, me), me);
        Vec3 direction = me.subtract(hang).normalize();
        double seaY = this.fight.site().seaY();
        boolean fromSea = this.fight.site().water(hang.x, hang.z) && hang.y - seaY < HIGH_ABOVE_SEA;
        Vec3 start = new Vec3(hang.x - direction.x * 2.0D, fromSea ? Math.min(seaY - OUT_OF_SEA, hang.y - 9.0D) : hang.y - BELOW_HANG, hang.z - direction.z * 2.0D);
        long fires = this.tick(fire);
        long hangs = fires - Math.round((tell + SETTLE) * KrakenFight.TICKS);
        long leaves = hangs - Math.round((LEAP - SETTLE) * KrakenFight.TICKS);
        KrakenMissile.launch(this.fight, this.victim, start, hang, leaves, hangs, fires);
        if (fromSea) {
            KrakenEffects.splash(this.fight.level(), this.boss, new Vec3(hang.x, seaY, hang.z), 1.5D);
        }
    }

    private Vec3 besideBody(Vec3 hang, Vec3 me) {
        Vec3 out = hang.subtract(me);
        for (int i = 0; i <= BODY_TURNS * 2; i++) {
            double turn = (i + 1) / 2 * BODY_TURN * (i % 2 == 0 ? 1.0D : -1.0D);
            Vec3 tried = me.add(out.yRot((float) turn));
            Vec3 line = me.subtract(tried);
            Vec3 end = tried.add(line.normalize().scale(line.length() + KrakenMissile.OVERSHOOT));
            if (this.boss.bodyAlong(tried, end, KrakenMissile.BODY_MARGIN) == Double.MAX_VALUE) {
                return tried;
            }
        }
        return hang;
    }

    private Vec3 behind(Vec3 me) {
        Vec3 away = KrakenFight.flat(me.subtract(this.boss.base()));
        away = away.lengthSqr() < 1.0E-4D ? KrakenFight.ahead(this.boss.facingYaw()) : away.normalize();
        return me.add(away.x * BEHIND, BEHIND_HEIGHT, away.z * BEHIND);
    }

    private Vec3 clear(Vec3 hang, Vec3 me) {
        for (int i = 0; i <= 4; i++) {
            Vec3 tried = hang.lerp(me.add(0.0D, 3.0D, 0.0D), i * 0.2D);
            if (!this.fight.level().isLoaded(BlockPos.containing(tried))) {
                continue;
            }
            if (this.fight.level().noCollision(AABB.ofSize(tried, 1.0D, 1.0D, 1.0D))) {
                return tried;
            }
        }
        return hang;
    }
}
