package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class EmperorFight {
    public static final double TICKS = 20.0D;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.25D};
    private static final double FOE_RANGE = 48.0D;
    private static final float VENOMED_DAMAGE = 1.35F;
    private static final float HIT_SCALE = 2.2F;
    private static final double ARMOR_SOFTENING = 0.5D;
    private static final float GUARD_BREAK_SECONDS = 5.0F;
    private static final float MOST_RAISED = 40.0F;
    private static final double SHELL_CLEARANCE = 3.4D;
    private static final int FLOOR_STALE_TICKS = 60;
    private static final double LANE_PUSH_FORWARD = 0.5D;

    private final EmperorScorpionEntity boss;
    private final ServerLevel level;
    private final EmperorEffects effects;
    private final VenomMarks venom;
    private final SmallScorpions small;
    private final EmperorChooser chooser;
    private final EmperorDefeat defeat;
    private final BossFightCore core = new BossFightCore();
    private final List<EmperorStrike> strikes = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();

    @Nullable
    private EmperorAttack attack;
    @Nullable
    private EmperorAttack queued;
    @Nullable
    private FightFloor floor;
    private Vec3 scannedFrom = Vec3.ZERO;
    private long scannedAt;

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
            this.scannedFrom = this.boss.position();
            this.scannedAt = this.now();
            this.floor = FightFloor.scan(this.level, this.scannedFrom);
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    void lookAgainIfStale() {
        if (this.now() - this.scannedAt > FLOOR_STALE_TICKS || this.boss.position().distanceToSqr(this.scannedFrom) > 1.0D) {
            this.lookAgain();
        }
    }

    public boolean busy() {
        return this.attack != null;
    }

    public void tick() {
        long now = this.now();
        if (this.core.skipped(now)) {
            this.cancel();
        }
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
        this.start(new WakeAttack(this));
    }

    void start(EmperorAttack next) {
        this.boss.getNavigation().stop();
        this.lookAgainIfStale();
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
        this.core.marksChanged();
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
                this.core.marksChanged();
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
            this.breakGuard(player);
        }
        boolean hurt = victim.hurtServer(this.level, source, this.throughArmor(victim, source, damage));
        if (kind.venom && (hurt || kind == EmperorStrike.Kind.POOL)) {
            this.venom.mark(victim);
        }
        if (!hurt || kind.knockback <= 0.0D) {
            return;
        }
        Vec3 away = BossGeometry.awayFrom(strike.mark, victim, LANE_PUSH_FORWARD);
        victim.push(away.x * kind.knockback, 0.3D, away.z * kind.knockback);
        EntityMotionSync.mark(victim);
    }

    private void breakGuard(Player player) {
        ItemStack shield = player.getItemBlockingWith();
        BlocksAttacks guard = shield == null ? null : shield.get(DataComponents.BLOCKS_ATTACKS);
        if (guard != null) {
            guard.disable(this.level, player, GUARD_BREAK_SECONDS, shield);
        }
    }

    private float throughArmor(LivingEntity victim, DamageSource source, float damage) {
        return BossFightCore.throughArmor(this.level, victim, source, damage, ARMOR_SOFTENING, MOST_RAISED);
    }

    private boolean canHit(LivingEntity entity) {
        return this.boss.canTargetEntity(entity) && !this.small.owns(entity);
    }

    void strike(EmperorStrike strike) {
        this.strikes.add(strike);
        this.core.marksChanged();
    }

    void withdraw(Predicate<EmperorStrike> which) {
        long now = this.now();
        if (this.strikes.removeIf(strike -> now < strike.mark.strike() && which.test(strike))) {
            this.core.marksChanged();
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
        if (!this.core.takeMarksChanged()) {
            return;
        }
        List<GroundMark> shown = new ArrayList<>();
        List<GroundMark> pools = new ArrayList<>();
        for (EmperorStrike strike : this.strikes) {
            if (strike.pool()) {
                pools.add(strike.mark);
            } else if (strike.kind.marked) {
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
        double reach = 0.0D;
        for (GroundMark mark : added) {
            reach = Math.max(reach, mark.reach());
        }
        return BossFightCore.staysFair(this.level, this::floor, this.boss::canTargetEntity, before, added, reach, true, this.now(), -1);
    }

    void addProp(Entity entity) {
        this.props.add(entity);
        this.level.addFreshEntity(entity);
    }

    List<LivingEntity> foes() {
        return BossFightCore.foes(this.level, this.boss.position(), FOE_RANGE, this.boss::canTargetEntity, this.boss.getTarget());
    }

    List<Player> players() {
        return BossFightCore.players(this.level, this.boss.position(), FOE_RANGE, this.boss::canTargetEntity);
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
        return BossGeometry.angleTo(from, to);
    }

    static Vec3 direction(double angle) {
        return BossGeometry.direction(angle);
    }

    static Vec3 off(Vec3 at, double angle, double distance) {
        return BossGeometry.off(at, angle, distance);
    }

    static Vec3 beside(Vec3 at, double angle, double right) {
        return at.add(-Math.cos(angle) * right, 0.0D, Math.sin(angle) * right);
    }

    static Vec3 local(Vec3 at, double angle, double right, double ahead) {
        return beside(off(at, angle, ahead), angle, right);
    }
}
