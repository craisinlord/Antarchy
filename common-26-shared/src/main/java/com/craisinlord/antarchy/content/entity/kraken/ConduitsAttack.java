package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ConduitsAttack extends KrakenAttack {
    static final double HIGH = 34.0D;
    static final double MIDDLE = 31.0D;
    private static final double GATHER = 2.4D;
    private static final double TOP = 4.6D;
    private static final double SHIELD = 4.0D;
    private static final double FIRST_CONDUIT = 4.7D;
    private static final double CONDUIT_STAGGER = 0.35D;
    private static final double BACK_FIRST_CONDUIT = 0.5D;
    private static final double ABOVE_POOL = KrakenSky.DEEP + 1.5D;
    private static final double HEAL_A_SECOND = 0.005D;
    private static final double HEALS_UP_TO = 0.3D;
    private static final float BACKLASH = 0.1F;
    private static final int BACKLASH_TICKS = 11;
    private static final int FALL_TICKS = 50;
    private static final int HUM_TICKS = 80;
    private static final int GUARD_STAGGER_TICKS = 6;
    private static final float[] GUARD_SEATS = {0.0F, 2.1F, 4.2F};
    private static final int BOMB_GUARD = 1;
    private static final int[] GUARD_GAP = {90, 130};
    private static final int FIRST_GUARD_TICKS = 50;
    private static final double GUARDS_NOTICE = 15.0D;
    private static final double SQUID_HANGS = 11.0D;
    private static final double SQUID_HANG_UP = 4.0D;
    private static final int SQUID_LINE_UP_TICKS = 24;
    private static final int SQUID_TELL_TICKS = 18;
    private static final double BOMB_BESIDE = 1.8D;
    private static final int FIRST_ARTILLERY_TICKS = 170;
    private static final int[] ARTILLERY_GAP = {200, 260};
    private static final double RECENTRE = 2.0D;
    private static final int RECENTRE_TICKS = 50;

    private final KrakenConduits state;
    private final KrakenConduit[] conduits = new KrakenConduit[KrakenConduits.COUNT];
    private final KrakenMissile[][] squids = new KrakenMissile[KrakenConduits.COUNT][GUARD_SEATS.length];
    private final KrakenBomb[] bombs = new KrakenBomb[KrakenConduits.COUNT];
    private final long[] guardsFrom = new long[KrakenConduits.COUNT];
    private final long[] nextGuard = new long[KrakenConduits.COUNT];
    private final boolean[] guarded = new boolean[KrakenConduits.COUNT];
    private final boolean again;
    private long artilleryAt;
    private long humAt;
    private long backlashAt = Long.MAX_VALUE;
    private long fallsAt = Long.MAX_VALUE;
    private long steadyFrom;

    ConduitsAttack(KrakenFight fight, KrakenConduits state) {
        super(fight);
        this.state = state;
        this.again = state.placed();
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
        this.until(1.0E7D);
        this.hold();
        if (!this.state.placed()) {
            LivingEntity target = this.fight.target();
            int pool = this.fight.sky().nearestPool(target == null ? this.boss.base() : target.position());
            this.state.placeAround(Math.max(0, pool), KrakenSky.POOLS);
        }
        Vec3 over = this.over();
        MotionPath.Builder path = this.pathNow();
        if (this.again) {
            path.to(this.ticksBetween(0.0D, GATHER), over, MotionPath.Ease.SMOOTH);
        } else {
            path.to(this.ticksBetween(0.0D, GATHER), new Vec3(over.x, this.fight.site().skyFeet(), over.z), MotionPath.Ease.SMOOTH);
            path.to(this.ticksBetween(0.0D, TOP), over, MotionPath.Ease.SMOOTH);
            this.at(GATHER, () -> {
                this.boss.startAction(KrakenAction.ROAR, this.fight.now(), 1.0F);
                this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 5.0F, 0.85F);
                this.boss.shake(0.3F, 24);
            });
            this.at(GATHER + KrakenFight.ROAR_LENGTH, this.boss::endAction);
        }
        this.boss.followPath(path.build());
        this.steadyFrom = this.tick(TOP);
        if (this.state.broken()) {
            this.fallsAt = this.fight.now() + BACKLASH_TICKS;
            return;
        }
        if (this.state.standing() == 0) {
            this.backlashAt = this.fight.now() + BACKLASH_TICKS;
        }
        if (this.again) {
            this.boss.raiseShield(this.fight.now());
        } else {
            this.at(SHIELD, () -> {
                this.boss.raiseShield(this.fight.now());
                this.sound(SoundEvents.BEACON_ACTIVATE, 5.0F, 0.6F);
            });
        }
        double first = this.again ? BACK_FIRST_CONDUIT : FIRST_CONDUIT;
        for (int i = 0; i < KrakenConduits.COUNT; i++) {
            int index = i;
            if (this.state.standing(i)) {
                this.at(first + i * CONDUIT_STAGGER, () -> this.raise(index));
            }
        }
        this.artilleryAt = this.tick(first) + FIRST_ARTILLERY_TICKS;
    }

    private Vec3 over() {
        Vec3 center = this.fight.sky().center();
        Vec3 middle = center == null ? this.boss.base() : center;
        return new Vec3(middle.x, this.fight.site().seaY() + HIGH, middle.z);
    }

    private Vec3 spot(int index) {
        KrakenWater.Pool pool = this.fight.sky().pool(this.state.pool(index));
        Vec3 at = pool == null ? this.boss.base().add(0.0D, KrakenSite.POOL_HEIGHT - HIGH, 0.0D) : pool.center;
        return at.add(0.0D, ABOVE_POOL, 0.0D);
    }

    private void raise(int index) {
        Vec3 at = this.spot(index);
        this.conduits[index] = KrakenConduit.raise(this.fight, at, this.state.hits(index));
        this.guardsFrom[index] = this.fight.now() + KrakenConduit.RISE_TICKS;
        this.nextGuard[index] = this.guardsFrom[index] + FIRST_GUARD_TICKS;
        KrakenEffects.poolBurst(this.fight.level(), at.add(0.0D, -1.5D, 0.0D), 5.0D);
        this.soundAt(at, SoundEvents.GENERIC_SPLASH, 3.0F, 0.7F);
    }

    @Override
    protected void everyTick(long now) {
        if (now >= this.fallsAt) {
            this.boss.fallFromConduits();
            return;
        }
        this.keepOver(now);
        int healing = 0;
        for (int i = 0; i < this.conduits.length; i++) {
            healing += this.tend(i, now) ? 1 : 0;
        }
        if (now >= this.backlashAt) {
            this.backlashAt = Long.MAX_VALUE;
            this.backlash(now);
        } else if (this.backlashAt == Long.MAX_VALUE && !this.state.broken() && this.state.standing() == 0) {
            this.backlashAt = now + BACKLASH_TICKS;
        }
        List<Player> players = this.fight.players();
        if (players.isEmpty() || this.state.standing() == 0) {
            return;
        }
        this.heal(healing, now);
        if (now >= this.artilleryAt && !this.fight.sideBusy()) {
            this.artilleryAt = now + this.boss.scaledCooldown(this.between(ARTILLERY_GAP));
            this.fight.startSide(ArtilleryAttack.fromHigh(this.fight, players.get(this.fight.random().nextInt(players.size()))));
        }
    }

    private void keepOver(long now) {
        if (now < this.steadyFrom || this.state.broken()) {
            return;
        }
        Vec3 over = this.over();
        if (over.distanceTo(this.boss.base()) > RECENTRE) {
            this.steadyFrom = now + RECENTRE_TICKS;
            this.boss.followPath(this.pathNow().to(RECENTRE_TICKS, over, MotionPath.Ease.SMOOTH).build());
        }
    }

    private boolean tend(int index, long now) {
        KrakenConduit conduit = this.conduits[index];
        if (conduit == null) {
            return false;
        }
        if (conduit.isRemoved()) {
            this.conduits[index] = null;
            if (this.state.standing(index)) {
                this.raise(index);
            }
            return false;
        }
        this.state.hits(index, conduit.struck());
        if (!this.state.standing(index)) {
            conduit.shatter();
            this.conduits[index] = null;
            this.dismiss(index);
            this.boss.shake(0.5F, 8);
            return false;
        }
        Vec3 at = this.spot(index);
        if (at.distanceToSqr(conduit.center()) > 0.01D) {
            conduit.center(at);
            for (KrakenMissile squid : this.squids[index]) {
                if (squid != null) {
                    squid.post(at);
                }
            }
            if (this.bombs[index] != null) {
                this.bombs[index].post(at);
            }
        }
        if (!this.guarded[index]) {
            this.postGuards(index, at, now);
        }
        this.sendGuard(index, at, now);
        return conduit.awake(now);
    }

    private void postGuards(int index, Vec3 at, long now) {
        for (int i = 0; i < GUARD_SEATS.length; i++) {
            if (now == this.guardsFrom[index] + (long) i * GUARD_STAGGER_TICKS) {
                float seat = GUARD_SEATS[i] + index;
                if (i == BOMB_GUARD) {
                    this.bombs[index] = KrakenBomb.guard(this.fight, at, seat);
                } else {
                    this.squids[index][i] = KrakenMissile.guard(this.fight, at, seat);
                }
                KrakenEffects.squidEnd(this.fight.level(), KrakenConduit.seat(at, seat, now));
                this.guarded[index] = i == GUARD_SEATS.length - 1;
            }
        }
    }

    private void sendGuard(int index, Vec3 at, long now) {
        if (now < this.nextGuard[index]) {
            return;
        }
        LivingEntity victim = this.near(at);
        if (victim == null) {
            return;
        }
        this.nextGuard[index] = now + this.boss.scaledCooldown(this.between(GUARD_GAP));
        for (int i = 0; i < GUARD_SEATS.length; i++) {
            KrakenMissile squid = this.squids[index][i];
            if (i == BOMB_GUARD) {
                KrakenBomb bomb = this.bombs[index];
                if (bomb != null && !bomb.isRemoved() && bomb.onPost(now)) {
                    bomb.leavePost(beside(victim.position(), at), now);
                    this.bombs[index] = null;
                    return;
                }
            } else if (squid != null && !squid.isRemoved() && squid.onPost(now)) {
                squid.leavePost(victim, this.hang(victim, at), now, now + SQUID_LINE_UP_TICKS, now + SQUID_LINE_UP_TICKS + SQUID_TELL_TICKS);
                this.squids[index][i] = null;
                return;
            }
        }
    }

    private Vec3 hang(LivingEntity victim, Vec3 conduit) {
        Vec3 me = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
        Vec3 away = me.subtract(conduit);
        away = away.lengthSqr() < 1.0E-4D ? KrakenFight.ahead(this.boss.facingYaw()) : away.normalize();
        Vec3 hang = me.add(away.scale(SQUID_HANGS));
        return new Vec3(hang.x, Math.clamp(hang.y, me.y - SQUID_HANG_UP, me.y + SQUID_HANG_UP), hang.z);
    }

    private static Vec3 beside(Vec3 feet, Vec3 conduit) {
        Vec3 toward = KrakenFight.flat(conduit.subtract(feet));
        toward = toward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : toward.normalize();
        return feet.add(toward.scale(BOMB_BESIDE)).add(0.0D, 0.6D, 0.0D);
    }

    @Nullable
    private LivingEntity near(Vec3 conduit) {
        LivingEntity nearest = null;
        double best = GUARDS_NOTICE * GUARDS_NOTICE;
        for (Player player : this.fight.players()) {
            double gap = player.position().distanceToSqr(conduit);
            if (gap < best && this.fight.steering(player)) {
                best = gap;
                nearest = player;
            }
        }
        return nearest;
    }

    private void dismiss(int index) {
        this.guarded[index] = true;
        for (KrakenMissile squid : this.squids[index]) {
            if (squid != null && squid.onPost(this.fight.now())) {
                squid.leave();
            }
        }
        if (this.bombs[index] != null && this.bombs[index].onPost(this.fight.now())) {
            this.bombs[index].leave();
        }
    }

    private void heal(int conduits, long now) {
        if (conduits == 0) {
            return;
        }
        float max = this.boss.getMaxHealth();
        float cap = (float) (max * HEALS_UP_TO);
        if (this.boss.getHealth() < cap) {
            double tick = max * HEAL_A_SECOND / KrakenFight.TICKS * conduits / KrakenConduits.COUNT;
            this.boss.setHealth((float) Math.min(cap, this.boss.getHealth() + tick));
        }
        if (now >= this.humAt) {
            this.humAt = now + HUM_TICKS;
            this.sound(SoundEvents.BEACON_AMBIENT, 5.0F, 0.55F + 0.2F * conduits);
        }
    }

    private int between(int[] gap) {
        return gap[0] + this.fight.random().nextInt(gap[1] - gap[0] + 1);
    }

    private void backlash(long now) {
        this.state.breakShield();
        this.fallsAt = now + FALL_TICKS;
        this.boss.dropShield();
        this.boss.loseToBacklash(this.boss.getMaxHealth() * BACKLASH);
        Vec3 middle = this.boss.position().add(0.0D, MIDDLE, 0.0D);
        BossVfx.play(this.fight.level(), BossVfx.WATER_EXPLOSION_AIR, middle, 1.4F);
        this.fight.level().sendParticles(ParticleTypes.NAUTILUS, middle.x, middle.y, middle.z, 120, 4.0D, 6.0D, 4.0D, 2.0D);
        this.sound(BlockSounds.vanilla("block.glass.break"), 6.0F, 0.5F);
        this.sound(SoundEvents.BEACON_DEACTIVATE, 5.0F, 0.6F);
        this.sound(AntarchySoundEvents.KRAKEN_HURT.get(), 5.0F, 0.65F);
        this.boss.shake(0.9F, 16);
        Vec3 feet = this.boss.base();
        this.boss.followPath(this.pathNow()
                .to(6.0D, feet.add(0.0D, 2.0D, 0.0D), MotionPath.Ease.OUT)
                .to(24.0D, feet.add(0.0D, -1.5D, 0.0D), MotionPath.Ease.SMOOTH)
                .to(FALL_TICKS, feet, MotionPath.Ease.SMOOTH)
                .build());
    }

    @Override
    protected void stop() {
        for (int i = 0; i < this.conduits.length; i++) {
            if (this.conduits[i] != null) {
                this.conduits[i].discard();
            }
            this.dismiss(i);
        }
    }
}
