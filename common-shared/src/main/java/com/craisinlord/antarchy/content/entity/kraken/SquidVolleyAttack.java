package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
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
    private static final double LINE_DROP = 1.5D;
    private static final double LINE_CLIMB = 6.0D;
    private static final double LINE_FLIGHT_TICKS = 12.0D;
    private static final double BODY_TURN = Math.PI / 9.0D;
    private static final int BODY_TURNS = 9;
    private static final double OUT_OF_SEA = 3.0D;
    private static final double BELOW_HANG = 7.0D;
    private static final double HIGH_ABOVE_SEA = 20.0D;
    private static final double[][] VOLLEY = {
            {2.9D, -2.6D, 1.05D}, {3.75D, 2.2D, 1.05D}, {4.6D, 3.4D, 1.05D}, {5.9D, -2.0D, 1.1D},
            {5.95D, 2.5D, 1.1D}, {7.1D, -2.9D, 1.1D}, {7.15D, Double.NaN, 1.1D}};
    private static final double[][] SEA_VOLLEY = {VOLLEY[0], VOLLEY[1], VOLLEY[2], VOLLEY[3], {7.0D, Double.NaN, 1.1D}};
    private static final double[][] FIRST_VOLLEY = {VOLLEY[0], VOLLEY[1], VOLLEY[2]};
    private static final double FIRST_LENGTH = 6.9D;
    private static final double[][] FLINCH = {{0.12D, -1.6D, 0.9D}, {0.45D, -1.2D, 0.4D}, {1.2D, 0.0D, 0.0D}};

    private final LivingEntity victim;
    private final boolean lone;
    private final double[][] shots;
    private long flinchUntil;

    SquidVolleyAttack(KrakenFight fight, LivingEntity victim) {
        this(fight, victim, false, fight.aloft() ? VOLLEY : SEA_VOLLEY);
    }

    private SquidVolleyAttack(KrakenFight fight, LivingEntity victim, boolean lone, double[][] shots) {
        super(fight);
        this.victim = victim;
        this.lone = lone;
        this.shots = shots;
    }

    static SquidVolleyAttack first(KrakenFight fight, LivingEntity victim) {
        return new SquidVolleyAttack(fight, victim, false, FIRST_VOLLEY);
    }

    static SquidVolleyAttack lone(KrakenFight fight, LivingEntity victim) {
        return new SquidVolleyAttack(fight, victim, true, VOLLEY);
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
            double angle = this.fight.random().nextBoolean() ? Double.NaN : this.fight.random().nextDouble() * Mth.TWO_PI;
            this.at(LONE_FIRE - LONE_TELL - LEAP, () -> this.launch(LONE_FIRE, angle, LONE_TELL, 0));
            return;
        }
        if (this.shots == FIRST_VOLLEY) {
            this.until(FIRST_LENGTH);
        }
        this.track(this.victim);
        this.at(FIRST_CRY, () -> this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 3.0F, 1.1F));
        this.at(SECOND_CRY, () -> this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 3.0F, 1.15F));
        for (int i = 0; i < this.shots.length; i++) {
            double[] shot = this.shots[i];
            int index = i;
            this.at(shot[0] - shot[2] - LEAP, () -> this.launch(shot[0], shot[1], shot[2], index));
        }
    }

    private void launch(double fire, double angle, double tell, int index) {
        if (!this.fight.canHit(this.victim)) {
            return;
        }
        Vec3 me = this.victim.position();
        long fires = this.tick(fire);
        boolean linedUp = Double.isNaN(angle);
        Vec3 hang = linedUp ? lineUp(this.fight, this.victim, fires)
                : this.besideBody(me.add(Math.sin(angle) * HANG_DISTANCE, HANG_HEIGHT + index % 3 * HANG_STEP, Math.cos(angle) * HANG_DISTANCE), me);
        hang = this.clear(hang, me);
        Vec3 direction = me.subtract(hang).normalize();
        double seaY = this.fight.site().seaY();
        boolean fromSea = this.fight.site().water(hang.x, hang.z) && hang.y - seaY < HIGH_ABOVE_SEA;
        Vec3 start = new Vec3(hang.x - direction.x * 2.0D, fromSea ? Math.min(seaY - OUT_OF_SEA, hang.y - 9.0D) : hang.y - BELOW_HANG, hang.z - direction.z * 2.0D);
        long hangs = fires - Math.round((tell + SETTLE) * KrakenFight.TICKS);
        long leaves = hangs - Math.round((LEAP - SETTLE) * KrakenFight.TICKS);
        KrakenMissile.launch(this.fight, this.victim, start, hang, leaves, hangs, fires, false, linedUp);
        if (fromSea) {
            KrakenEffects.splash(this.fight.level(), new Vec3(hang.x, seaY, hang.z), 1.5D);
        }
    }

    private Vec3 besideBody(Vec3 hang, Vec3 me) {
        Vec3 out = hang.subtract(me);
        for (int i = 0; i <= BODY_TURNS * 2; i++) {
            double turn = (i + 1) / 2 * BODY_TURN * (i % 2 == 0 ? 1.0D : -1.0D);
            Vec3 tried = me.add(out.yRot((float) turn));
            if (this.boss.bodyAlong(tried, me, KrakenMissile.BODY_MARGIN) == Double.MAX_VALUE) {
                return tried;
            }
        }
        return hang;
    }

    static Vec3 lineUp(KrakenFight fight, LivingEntity victim, long fires) {
        Vec3 me = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
        Vec3 feet = fight.boss().baseAt(fires + LINE_FLIGHT_TICKS);
        double wanted = fight.aloft() ? me.y + LINE_CLIMB : me.y - LINE_DROP;
        double y = Math.max(feet.y + KrakenEntity.LEGS_BOTTOM + 1.0D, Math.min(feet.y + KrakenEntity.BODY_TOP - 2.0D, wanted));
        Vec3 back = me.subtract(feet.x, y, feet.z);
        back = back.lengthSqr() < 1.0E-4D ? KrakenFight.ahead(fight.boss().facingYaw()) : back.normalize();
        return me.add(back.scale(BEHIND));
    }

    void flinch() {
        long now = this.fight.now();
        if (this.lone || now < this.flinchUntil) {
            return;
        }
        Vec3 feet = this.boss.base();
        MotionPath.Builder path = this.pathNow();
        double before = 0.0D;
        for (double[] key : FLINCH) {
            path.to(key[0] * KrakenFight.TICKS, this.lean(feet, key[1], key[2]), MotionPath.Ease.SMOOTH);
            before = key[0];
        }
        this.flinchUntil = now + Math.round(before * KrakenFight.TICKS);
        this.boss.followPath(path.build());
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
