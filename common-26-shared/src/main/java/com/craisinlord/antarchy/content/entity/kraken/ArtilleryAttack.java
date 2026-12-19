package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ArtilleryAttack extends KrakenAttack {
    static final double MARK = 1.75D;
    private static final int FULL = 4;
    private static final double VOLLEY = 1.3D;
    private static final double PICKED_UP = 0.25D;
    private static final double AFTER_LAST_MARK = 0.3D;
    private static final double SEA_FLIGHT = 2.4D;
    private static final double SEA_APEX = 62.0D;
    private static final double SKY_APEX = 84.0D;
    private static final double HIGH_FLIGHT = 2.6D;
    private static final double HIGH_APEX = 96.0D;
    private static final double LAST_FLIGHT = 2.0D;
    private static final double SPREAD = 7.4D;
    private static final double SPREAD_TURN = 2.4D;
    private static final double SPREAD_START = 0.9D;
    private static final double OTHER_PLAYER = KrakenBomb.LOB_RADIUS * 2.0D;
    private static final double NEXT_POOL_FARTHEST = 24.0D;
    private static final double OTHER_WAY = 3.0D;
    private static final double POOL_SHARE = 0.65D;
    private static final double UNDER_POOL = 5.0D;

    private final LivingEntity victim;
    private final int volleys;
    private final int firstPair;
    private final double flight;
    private final double apex;
    private final double delay;
    private final boolean main;

    private ArtilleryAttack(KrakenFight fight, LivingEntity victim, int volleys, int firstPair, double flight, double apex, double delay, boolean main) {
        super(fight);
        this.victim = victim;
        this.volleys = volleys;
        this.firstPair = firstPair;
        this.flight = flight;
        this.apex = apex;
        this.delay = delay;
        this.main = main;
    }

    static ArtilleryAttack full(KrakenFight fight, LivingEntity victim) {
        return new ArtilleryAttack(fight, victim, FULL, 0, SEA_FLIGHT, fight.aloft() ? SKY_APEX : SEA_APEX, 0.0D, true);
    }

    static ArtilleryAttack fromHigh(KrakenFight fight, LivingEntity victim) {
        return new ArtilleryAttack(fight, victim, 2, 0, HIGH_FLIGHT, HIGH_APEX, 0.0D, false);
    }

    static ArtilleryAttack whileGripping(KrakenFight fight, LivingEntity victim, double delay) {
        return new ArtilleryAttack(fight, victim, 1, 1, LAST_FLIGHT, SEA_APEX, delay, false);
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.NONE;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        this.until(this.delay + (this.volleys - 1) * VOLLEY + KrakenVolley.FIRE + this.flight - MARK + AFTER_LAST_MARK);
        if (this.main) {
            this.track(this.victim);
            this.kick();
            this.at(0.0D, () -> this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 3.0F, 0.85F));
        }
        for (int i = 0; i < this.volleys; i++) {
            int index = i;
            KrakenVolley pair = KrakenVolley.values()[(i + this.firstPair) % 2];
            KrakenBomb[] bombs = new KrakenBomb[2];
            double from = this.delay + i * VOLLEY;
            double fire = from + KrakenVolley.FIRE;
            this.at(from, () -> {
                if (!this.calledOff()) {
                    this.boss.startVolley(pair, this.fight.now());
                }
            });
            this.at(from + PICKED_UP, () -> {
                if (this.calledOff()) {
                    return;
                }
                bombs[0] = KrakenBomb.onTip(this.fight, pair.firstLimb);
                bombs[1] = KrakenBomb.onTip(this.fight, pair.secondLimb);
            });
            this.at(fire, () -> this.fire(bombs, index));
            this.at(fire + this.flight - MARK, () -> this.aim(bombs, index));
        }
    }

    private void kick() {
        Vec3 feet = this.boss.base();
        MotionPath.Builder path = this.pathNow();
        Vec3 ahead = KrakenFight.ahead(KrakenFight.yawTo(feet, this.victim.position()));
        for (int i = 0; i < this.volleys; i++) {
            double fire = i * VOLLEY + KrakenVolley.FIRE;
            path.to(this.ticksBetween(0.0D, fire - 0.3D), feet.add(0.0D, i == 0 ? 0.0D : -0.6D, 0.0D), MotionPath.Ease.SMOOTH);
            path.to(this.ticksBetween(0.0D, fire + 0.12D), feet.add(ahead.scale(-0.8D)).add(0.0D, -1.7D, 0.0D), MotionPath.Ease.SMOOTH);
            path.to(this.ticksBetween(0.0D, fire + 0.6D), feet, MotionPath.Ease.SMOOTH);
        }
        this.boss.followPath(path.build());
    }

    private boolean calledOff() {
        return this.boss.stage() == KrakenStage.CONDUITS && this.boss.shield(this.fight.now() + 1.0D) <= 0.0F;
    }

    private void fire(KrakenBomb[] bombs, int index) {
        if (this.calledOff()) {
            for (KrakenBomb bomb : bombs) {
                if (bomb != null && !bomb.isRemoved()) {
                    bomb.leave();
                }
            }
            return;
        }
        for (KrakenBomb bomb : bombs) {
            if (bomb != null && !bomb.isRemoved()) {
                bomb.lob(this.fight.now(), (int) Math.round(this.flight * KrakenFight.TICKS), this.fight.site().seaY() + this.apex, this.ground(bomb.position()).y);
            }
        }
        this.sound(AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.4F, index % 2 == 0 ? 0.85F : 0.95F);
    }

    private void aim(KrakenBomb[] bombs, int index) {
        LivingEntity target = this.target(index);
        Vec3 spot = target == null ? this.ground(this.boss.base().add(KrakenFight.ahead(this.boss.facingYaw()).scale(18.0D))) : this.landing(target);
        mark(bombs[0], spot, this.fight.now());
        mark(bombs[1], this.beside(target, spot, index), this.fight.now());
    }

    private static void mark(@Nullable KrakenBomb bomb, Vec3 spot, long now) {
        if (bomb != null && !bomb.isRemoved()) {
            bomb.mark(spot, now);
        }
    }

    @Nullable
    private LivingEntity target(int index) {
        if (index == 0 && this.fight.canHit(this.victim)) {
            return this.victim;
        }
        List<Player> players = this.fight.players();
        if (players.isEmpty()) {
            return this.fight.canHit(this.victim) ? this.victim : null;
        }
        return players.get(index % players.size());
    }

    private Vec3 landing(LivingEntity target) {
        KrakenWater.Pool pool = this.poolOf(target);
        return pool == null ? this.ground(target.position()) : onPool(pool, target.position());
    }

    @Nullable
    private KrakenWater.Pool poolOf(LivingEntity target) {
        if (!this.fight.aloft() || target.getY() < this.fight.site().poolY() - KrakenSky.DEEP - UNDER_POOL) {
            return null;
        }
        KrakenWater.Pool pool = this.fight.sky().pool(this.fight.sky().nearestPool(target.position()));
        return pool != null && this.full(pool) ? pool : null;
    }

    private boolean full(KrakenWater.Pool pool) {
        return pool.fill(this.fight.now()) > 0.9D;
    }

    private static Vec3 onPool(KrakenWater.Pool pool, Vec3 at) {
        Vec3 off = KrakenFight.flat(at.subtract(pool.center));
        double most = pool.width * POOL_SHARE;
        Vec3 spot = pool.center.add(off.length() > most ? off.normalize().scale(most) : off);
        double surface = pool.surfaceAbove(spot.x, spot.z);
        return new Vec3(spot.x, Double.isNaN(surface) ? pool.center.y + pool.depth : surface, spot.z);
    }

    private Vec3 beside(@Nullable LivingEntity target, Vec3 spot, int index) {
        for (Player other : this.fight.players()) {
            Vec3 at = other == target ? spot : this.landing(other);
            if (KrakenFight.flat(at.subtract(spot)).length() > OTHER_PLAYER) {
                return at;
            }
        }
        double turn = SPREAD_TURN * index + SPREAD_START;
        Vec3 out = new Vec3(Math.sin(turn), 0.0D, Math.cos(turn));
        KrakenWater.Pool mine = target == null ? null : this.poolOf(target);
        if (mine == null) {
            return this.ground(spot.add(out.scale(SPREAD)));
        }
        KrakenWater.Pool next = null;
        double nearest = Double.MAX_VALUE;
        for (KrakenWater.Pool pool : this.boss.water().pools()) {
            double gap = KrakenFight.flat(pool.center.subtract(spot)).length();
            double score = gap + ((pool.center.x > spot.x) == (index % 2 == 0) ? OTHER_WAY : 0.0D);
            if (pool != mine && gap < NEXT_POOL_FARTHEST && this.full(pool) && score < nearest) {
                nearest = score;
                next = pool;
            }
        }
        if (next != null) {
            return onPool(next, next.center.add(out));
        }
        return onPool(mine, mine.center.add(out.scale(KrakenSky.WIDE)));
    }

    private Vec3 ground(Vec3 at) {
        return this.fight.site().onSea(at);
    }
}
