package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntzillaFight {
    static final double TICKS = 20.0D;
    private static final int SKIPPED_TICKS_LIMIT = 10;
    static final float HIT_SCALE = 1.4F;
    private static final float RIVAL_SHARE = 0.043F;
    private static final double FOE_RANGE = 56.0D;

    private final AntzillaEntity boss;
    private final ServerLevel level;
    private final AntzillaGround ground;
    private final AntzillaEffects effects;
    private final AntzillaChooser chooser;
    private final StrayMeteors strays;
    private final HiveFeeding feeding;
    private final AntzillaFlyers flyers;
    private final List<AntzillaStrike> strikes = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();

    @Nullable
    private AntzillaAttack attack;
    @Nullable
    private AntzillaAttack queued;
    private long lastTick;
    private boolean marksChanged;

    AntzillaFight(AntzillaEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.ground = new AntzillaGround(level);
        this.effects = new AntzillaEffects(level);
        this.chooser = new AntzillaChooser(this);
        this.strays = new StrayMeteors(this);
        this.feeding = new HiveFeeding(this);
        this.flyers = new AntzillaFlyers(this);
    }

    AntzillaEntity boss() {
        return this.boss;
    }

    ServerLevel level() {
        return this.level;
    }

    AntzillaGround ground() {
        return this.ground;
    }

    AntzillaEffects effects() {
        return this.effects;
    }

    AntzillaChooser chooser() {
        return this.chooser;
    }

    StrayMeteors strays() {
        return this.strays;
    }

    HiveFeeding feeding() {
        return this.feeding;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    boolean busy() {
        return this.attack != null;
    }

    @Nullable
    AntzillaAttack attack() {
        return this.attack;
    }

    void tick() {
        long now = this.now();
        if (this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT) {
            this.cancel();
        }
        this.lastTick = now;
        if (this.attack != null && this.attack.interruptible() && this.boss.phaseWaiting()) {
            this.cancel();
        }
        if (this.attack != null) {
            if (this.attack.advance(now)) {
                this.finish();
            }
        } else if (this.boss.awake()) {
            AntzillaAttack next = this.chooser.next();
            if (next != null) {
                this.start(next);
            }
        }
        if (this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS && this.boss.awake()) {
            this.strays.tick();
        }
        this.feeding.tick();
        this.runStrikes(now);
        this.flyers.tick(now);
        this.props.removeIf(Entity::isRemoved);
        this.sendMarks();
    }

    void start(AntzillaAttack next) {
        this.boss.getNavigation().stop();
        this.attack = next;
        next.begin(this.now());
    }

    void startNext(AntzillaAttack next) {
        this.queued = next;
    }

    private void finish() {
        AntzillaAttack next = this.queued;
        this.queued = null;
        AntzillaAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        if (next != null) {
            this.start(next);
        } else {
            this.boss.endAction();
            if (ended == null || ended.restsAfter()) {
                this.chooser.rest();
            }
        }
    }

    void cancel() {
        this.queued = null;
        AntzillaAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        this.strikes.clear();
        this.flyers.callOff();
        this.props.forEach(Entity::discard);
        this.props.clear();
        this.marksChanged = true;
        this.boss.endAction();
        this.sendMarks();
    }

    private void runStrikes(long now) {
        for (AntzillaStrike strike : List.copyOf(this.strikes)) {
            if (!this.strikes.contains(strike)) {
                continue;
            }
            strike.land(now);
            if (strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), this.boss::canTargetEntity)) {
                    if (!this.strikes.contains(strike)) {
                        break;
                    }
                    if (strike.touches(victim, this.ground, now)) {
                        strike.struck(victim, now);
                        this.hit(victim, strike.kind, strike.mark.center());
                    }
                }
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike)) {
                this.marksChanged = true;
            }
        }
    }

    boolean hit(LivingEntity victim, AntzillaStrike.Kind kind, Vec3 from) {
        if (kind.damage <= 0.0F) {
            return false;
        }
        DamageSource source = AntarchyDamageTypes.source(this.level, kind.type, this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * kind.damage * HIT_SCALE;
        boolean rival = victim instanceof KingEntity;
        if (rival) {
            damage = victim.getMaxHealth() * RIVAL_SHARE * kind.damage;
        }
        boolean hurt = victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage));
        if (kind.irradiates > 0 && !rival) {
            victim.addEffect(new MobEffectInstance(AntarchyObjects.IRRADIATED_EFFECT.get(), kind.irradiates, kind.irradiateLevel), this.boss);
        }
        if (hurt && kind.knockback > 0.0D && !rival) {
            Vec3 away = new Vec3(victim.getX() - from.x, 0.0D, victim.getZ() - from.z);
            away = away.lengthSqr() < 1.0E-4D ? this.boss.facing() : away.normalize();
            victim.push(away.x * kind.knockback, kind.lift, away.z * kind.knockback);
            EntityMotionSync.mark(victim);
        }
        return hurt;
    }

    void throwDown(Player player, double speed) {
        player.setDeltaMovement(0.0D, -speed, 0.0D);
        EntityMotionSync.mark(player);
        player.resetFallDistance();
    }

    void strike(AntzillaStrike strike) {
        this.strikes.add(strike);
        this.marksChanged = true;
    }

    void withdraw(Predicate<AntzillaStrike> which) {
        long now = this.now();
        if (this.strikes.removeIf(strike -> now < strike.mark.strike() && which.test(strike))) {
            this.marksChanged = true;
        }
    }

    private void sendMarks() {
        if (!this.marksChanged) {
            return;
        }
        this.marksChanged = false;
        List<GroundMark> shown = new ArrayList<>();
        for (AntzillaStrike strike : this.strikes) {
            if (strike.shown()) {
                shown.add(strike.mark);
            }
        }
        this.boss.showMarks(shown);
    }

    List<GroundMark> marksLiveAt(long tick) {
        List<GroundMark> live = new ArrayList<>();
        for (AntzillaStrike strike : this.strikes) {
            if (tick <= strike.mark.strike() + strike.mark.hold() && strike.mark.dangerous()) {
                live.add(strike.mark);
            }
        }
        return live;
    }

    void addProp(Entity entity) {
        this.props.add(entity);
        this.level.addFreshEntity(entity);
    }

    void dudReturned() {
        if (this.attack instanceof MeteorShowerAttack shower) {
            shower.dudReturned();
        }
    }

    List<Player> players() {
        List<Player> players = new ArrayList<>();
        for (Player player : this.level.players()) {
            if (this.boss.canTargetEntity(player) && player.distanceToSqr(this.boss) < FOE_RANGE * FOE_RANGE) {
                players.add(player);
            }
        }
        return players;
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.boss.getTarget();
        if (this.boss.canTargetEntity(target)) {
            return target;
        }
        LivingEntity nearest = null;
        for (Player player : this.players()) {
            if (nearest == null || player.distanceToSqr(this.boss) < nearest.distanceToSqr(this.boss)) {
                nearest = player;
            }
        }
        return nearest;
    }

    @Nullable
    LivingEntity farthest(double atLeast) {
        Player farthest = null;
        double most = atLeast * atLeast;
        for (Player player : this.players()) {
            double distance = player.distanceToSqr(this.boss);
            if (distance > most) {
                most = distance;
                farthest = player;
            }
        }
        LivingEntity target = this.target();
        return farthest == null && target instanceof KingEntity && target.distanceTo(this.boss) > atLeast ? target : farthest;
    }

    Vec3 onFloor(Vec3 at) {
        return this.ground.onGround(at.x, at.z, this.boss.getY());
    }

    Vec3 onCourtFloor(Vec3 at) {
        return this.ground.onGround(at.x, at.z, this.boss.home().y);
    }

    Vec3 advance(Vec3 from, double angle, double distance) {
        double length = this.ground.reach(from, angle, distance, this.boss.home(), this.boss.courtRadius());
        return this.ground.onGround(off(from, angle, length));
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    static Vec3 off(Vec3 at, double angle, double distance) {
        return at.add(Math.sin(angle) * distance, 0.0D, Math.cos(angle) * distance);
    }

    static Vec3 beside(Vec3 at, double angle, double right) {
        return at.add(-Math.cos(angle) * right, 0.0D, Math.sin(angle) * right);
    }

    static Vec3 local(Vec3 at, double angle, double right, double ahead) {
        return beside(off(at, angle, ahead), angle, right);
    }

    static double turnBetween(double from, double to) {
        double turn = (to - from) % (Math.PI * 2.0D);
        if (turn > Math.PI) {
            turn -= Math.PI * 2.0D;
        } else if (turn < -Math.PI) {
            turn += Math.PI * 2.0D;
        }
        return turn;
    }
}
