package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.ground.EscapePlanner;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class EmperorFight {
    public static final double TICKS = 20.0D;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.25D};
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 48.0D;
    private static final float VENOMED_DAMAGE = 1.35F;
    private static final float HIT_SCALE = 2.2F;
    private static final double ARMOR_SOFTENING = 0.5D;
    private static final float MOST_RAISED = 40.0F;
    private static final double SHELL_CLEARANCE = 3.4D;

    private final EmperorScorpionEntity boss;
    private final ServerLevel level;
    private final EmperorEffects effects;
    private final VenomMarks venom;
    private final SmallScorpions small;
    private final EmperorChooser chooser;
    private final EmperorDefeat defeat;
    private final List<EmperorStrike> strikes = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();

    @Nullable
    private EmperorAttack attack;
    @Nullable
    private EmperorAttack queued;
    @Nullable
    private FightFloor floor;
    private long lastTick;
    private boolean marksChanged;

    public EmperorFight(EmperorScorpionEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new EmperorEffects(boss);
        this.venom = new VenomMarks(this);
        this.small = new SmallScorpions(this);
        this.chooser = new EmperorChooser(this);
        this.defeat = new EmperorDefeat(this);
    }

    public EmperorChooser chooser() {
        return this.chooser;
    }

    public SmallScorpions small() {
        return this.small;
    }

    public VenomMarks venom() {
        return this.venom;
    }

    public EmperorDefeat defeat() {
        return this.defeat;
    }

    EmperorScorpionEntity boss() {
        return this.boss;
    }

    EmperorEffects effects() {
        return this.effects;
    }

    ServerLevel level() {
        return this.level;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    boolean upsideDown() {
        return GravityApi.getGravityDirection(this.boss) != GravityDirection.DOWN;
    }

    public double speed() {
        return SPEEDS[this.boss.stage() - 1];
    }

    int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS / this.speed());
    }

    FightFloor floor() {
        if (this.floor == null) {
            this.floor = FightFloor.scan(this.level, this.boss.position());
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    public boolean busy() {
        return this.attack != null;
    }

    public void tick() {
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
        } else if (!this.boss.isAsleep()) {
            EmperorAttack next = this.chooser.tick();
            if (next != null) {
                this.start(next);
            }
        }
        this.runStrikes(now);
        this.small.tick();
        this.venom.tick();
        this.props.removeIf(Entity::isRemoved);
        this.sendMarks();
    }

    public void wake() {
        this.lookAgain();
        this.start(new WakeAttack(this));
    }

    void start(EmperorAttack next) {
        this.boss.getNavigation().stop();
        this.lookAgain();
        this.attack = next;
        next.begin(this.now());
    }

    void startNext(EmperorAttack next) {
        this.queued = next;
    }

    private void finish() {
        EmperorAttack next = this.queued;
        this.queued = null;
        this.endAttack();
        if (next != null) {
            this.start(next);
        } else {
            this.boss.endAction();
            this.chooser.rest();
        }
    }

    private void endAttack() {
        EmperorAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        this.small.releaseAll();
    }

    public void cancel() {
        this.queued = null;
        this.endAttack();
        this.strikes.clear();
        this.props.forEach(Entity::discard);
        this.props.clear();
        this.small.cancel();
        this.marksChanged = true;
        this.boss.endAction();
        this.sendMarks();
    }

    private void runStrikes(long now) {
        for (EmperorStrike strike : List.copyOf(this.strikes)) {
            if (!this.strikes.contains(strike)) {
                continue;
            }
            strike.land(now);
            if (strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), this::canHit)) {
                    if (strike.touches(victim, this.floor(), now)) {
                        strike.remember(victim, now);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike)) {
                this.marksChanged = true;
            }
        }
    }

    private void hit(EmperorStrike strike, LivingEntity victim) {
        EmperorStrike.Kind kind = strike.kind;
        DamageSource source = kind.venom ? AntarchyDamageSources.emperorScorpionSting(this.level, this.boss) : this.level.damageSources().mobAttack(this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * kind.damage * HIT_SCALE;
        if (kind.venom && this.venom.marked(victim)) {
            damage *= VENOMED_DAMAGE;
        }
        if (kind == EmperorStrike.Kind.SWEEP && victim instanceof Player player && player.isBlocking()) {
            player.disableShield();
        }
        boolean hurt = victim.hurt(source, this.throughArmor(victim, source, damage));
        if (kind.venom && (hurt || kind == EmperorStrike.Kind.POOL)) {
            this.venom.mark(victim);
        }
        if (!hurt || kind.knockback <= 0.0D) {
            return;
        }
        Vec3 away = this.awayFrom(strike.mark, victim);
        victim.push(away.x * kind.knockback, 0.3D, away.z * kind.knockback);
        victim.hurtMarked = true;
    }

    private float throughArmor(LivingEntity victim, DamageSource source, float damage) {
        if (damage <= 0.0F) {
            return damage;
        }
        float kept = this.absorbed(victim, source, damage);
        float wanted = (float) (damage * Math.pow(Math.max(kept, 0.001F) / damage, ARMOR_SOFTENING));
        if (kept >= wanted) {
            return damage;
        }
        float low = damage;
        float high = damage * MOST_RAISED;
        for (int i = 0; i < 24; i++) {
            float middle = (low + high) * 0.5F;
            if (this.absorbed(victim, source, middle) < wanted) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    private float absorbed(LivingEntity victim, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            damage = CombatRules.getDamageAfterAbsorb(victim, damage, source, victim.getArmorValue(), (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }
        if (!source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            damage = CombatRules.getDamageAfterMagicAbsorb(damage, EnchantmentHelper.getDamageProtection(this.level, victim, source));
        }
        return damage;
    }

    private Vec3 awayFrom(GroundMark mark, LivingEntity victim) {
        Vec3 direction;
        if (mark.shape() == GroundMark.Shape.LANE) {
            double sin = Math.sin(mark.angle());
            double cos = Math.cos(mark.angle());
            double across = (victim.getX() - mark.x()) * cos - (victim.getZ() - mark.z()) * sin;
            double side = across < 0.0D ? -1.0D : 1.0D;
            direction = new Vec3(sin * 0.5D + cos * side, 0.0D, cos * 0.5D - sin * side);
        } else {
            direction = new Vec3(victim.getX() - mark.x(), 0.0D, victim.getZ() - mark.z());
        }
        return direction.lengthSqr() < 1.0E-4D ? Vec3.ZERO : direction.normalize();
    }

    private boolean canHit(LivingEntity entity) {
        return this.boss.canTargetEntity(entity) && !this.small.owns(entity);
    }

    void strike(EmperorStrike strike) {
        this.strikes.add(strike);
        this.marksChanged = true;
    }

    void withdraw(Predicate<EmperorStrike> which) {
        long now = this.now();
        if (this.strikes.removeIf(strike -> now < strike.mark.strike() && which.test(strike))) {
            this.marksChanged = true;
        }
    }

    boolean lineOut(long now) {
        for (EmperorStrike strike : this.strikes) {
            if (strike.kind == EmperorStrike.Kind.DART && now <= strike.mark.strike()) {
                return true;
            }
        }
        return false;
    }

    private void sendMarks() {
        if (!this.marksChanged) {
            return;
        }
        this.marksChanged = false;
        List<GroundMark> shown = new ArrayList<>();
        List<GroundMark> pools = new ArrayList<>();
        for (EmperorStrike strike : this.strikes) {
            if (strike.pool()) {
                pools.add(strike.mark);
            } else if (!strike.isUnmarked()) {
                shown.add(strike.drawn());
            }
        }
        this.boss.showMarks(shown, pools);
    }

    boolean staysFair(GroundMark... added) {
        List<GroundMark> before = new ArrayList<>();
        for (EmperorStrike strike : this.strikes) {
            before.add(strike.mark);
        }
        List<GroundMark> after = new ArrayList<>(before);
        double reach = 0.0D;
        for (GroundMark mark : added) {
            after.add(mark);
            reach = Math.max(reach, mark.reach());
        }
        for (Player player : this.level.players()) {
            if (!this.boss.canTargetEntity(player) || player.position().distanceTo(added[0].center()) > reach + 6.0D) {
                continue;
            }
            if (!EscapePlanner.staysFair(this.floor(), before, after, player.getX(), player.getZ(), this.now())) {
                return false;
            }
        }
        return true;
    }

    void addProp(Entity entity) {
        this.props.add(entity);
        this.level.addFreshEntity(entity);
    }

    List<LivingEntity> foes() {
        List<LivingEntity> foes = new ArrayList<>(this.players());
        LivingEntity target = this.boss.getTarget();
        if (this.boss.canTargetEntity(target) && !foes.contains(target)) {
            foes.add(target);
        }
        return foes;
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
        for (LivingEntity foe : this.foes()) {
            if (nearest == null || foe.distanceToSqr(this.boss) < nearest.distanceToSqr(this.boss)) {
                nearest = foe;
            }
        }
        return nearest;
    }

    @Nullable
    LivingEntity smallTarget() {
        LivingEntity marked = this.venom.someone();
        return marked != null ? marked : this.target();
    }

    Vec3 spotOf(@Nullable LivingEntity foe) {
        if (foe == null) {
            return this.boss.position().add(this.boss.facing().scale(5.0D));
        }
        return this.floor().onGround(foe.getX(), foe.getZ());
    }

    Vec3 onFloor(Vec3 at) {
        return this.floor().onGround(at.x, at.z);
    }

    Vec3 advance(Vec3 from, double angle, double distance) {
        double length = this.floor().reach(from, angle, distance);
        EmptyShellEntity shell = this.boss.shell();
        if (shell != null) {
            while (length > 0.0D && off(from, angle, length).subtract(shell.position()).horizontalDistance() < SHELL_CLEARANCE
                    && from.subtract(shell.position()).horizontalDistance() > SHELL_CLEARANCE) {
                length -= 0.25D;
            }
        }
        return this.onFloor(off(from, angle, Math.max(0.0D, length)));
    }

    double run(Vec3 from, double angle, double limit) {
        double length = 0.0D;
        while (length < limit) {
            Vec3 next = off(from, angle, length + 0.6D);
            if (!this.floor().open(next.x, next.z)) {
                break;
            }
            length += 0.25D;
        }
        return Math.min(limit, length);
    }

    public void scorpionDied(ScorpionEntity scorpion) {
        this.small.forget(scorpion);
        this.venom.cure();
    }

    public static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    static Vec3 direction(double angle) {
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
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
}
