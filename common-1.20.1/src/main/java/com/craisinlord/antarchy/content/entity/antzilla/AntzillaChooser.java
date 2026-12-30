package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntzillaChooser {
    private static final Move[] LESSONS = {Move.SCISSORS, Move.VOLLEY, Move.CHARGE};
    private static final int LESSON_PATIENCE_TICKS = 120;
    private static final int REST_TICKS = 6;
    private static final int REST_SPREAD = 6;
    private static final int LATE_REST_TICKS = 4;
    private static final int LATE_REST_SPREAD = 5;
    private static final float LATE_BRANCH_CHANCE = 0.5F;
    private static final double WANDER = 24.0D;
    private static final double WANDER_FIGHTING = 36.0D;
    private static final double CENTRED = 8.0D;
    private static final int FIRST_REST_TICKS = 30;
    private static final double BEHIND_RANGE = 15.0D;
    private static final double BEHIND_ANGLE = Math.toRadians(115.0D);
    private static final int BEHIND_TICKS = 60;
    private static final int UNDER_TICKS = 70;
    private static final int LATE_UNDER_TICKS = 50;
    private static final int UNDER_FORGOTTEN_PER_TICK = 2;
    private static final float STEP_AWAY_CHANCE = 0.6F;
    private static final double LASER_DISTANCE = 18.0D;
    private static final int LASER_COOLDOWN_TICKS = 25 * 20;
    private static final float LOOKBACK_CHANCE = 0.4F;
    private static final float VOLLEY_CHARGE_CHANCE = 0.4F;
    private static final int TURN_AGAIN_TICKS = 70;
    private static final double TURN_ANGLE = Math.toRadians(70.0D);
    private static final double ROAR_ROOM = 18.0D;
    private static final float ROAR_CHANCE = 0.12F;
    private static final int ROAR_COOLDOWN_TICKS = 40 * 20;
    private static final int PULSE_COOLDOWN_TICKS = 45 * 20;
    private static final double CHARGED_WEIGHT = 3.0D;
    private static final double BAIT_WEIGHT = 6.0D;

    private final AntzillaFight fight;
    private final AntzillaEntity boss;
    private final Map<UUID, Integer> behind = new HashMap<>();
    private final Map<UUID, Integer> under = new HashMap<>();
    private final Map<Move, Long> ready = new EnumMap<>(Move.class);
    @Nullable
    private Move last;
    private int lesson;
    private int waited;
    private long restUntil;
    private long lastLaser = Long.MIN_VALUE / 2;
    private long lastRoar;
    private long lastPulse;
    private long turnsAgain;
    private boolean justSat;
    private boolean justLeft;
    private int lasers;
    @Nullable
    private LaserAttack.Pattern lastPattern;

    AntzillaChooser(AntzillaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    void rest() {
        boolean late = this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS;
        int ticks = this.last == null ? FIRST_REST_TICKS : late ? LATE_REST_TICKS + this.fight.random().nextInt(LATE_REST_SPREAD)
                : REST_TICKS + this.fight.random().nextInt(REST_SPREAD);
        this.restUntil = this.fight.now() + ticks;
    }

    void watch() {
        List<Player> players = this.fight.players();
        AntzillaAction action = this.boss.action();
        boolean patient = this.boss.openingNow() != AntzillaAction.Opening.NONE || action == AntzillaAction.SIT || action == AntzillaAction.CRAWL;
        for (Player player : players) {
            this.watchUnder(player, patient);
            double toPlayer = AntzillaFight.angleTo(this.boss.position(), player.position());
            boolean isBehind = player.distanceTo(this.boss) < BEHIND_RANGE
                    && Math.abs(AntzillaFight.turnBetween(this.boss.facingAngle(), toPlayer)) > BEHIND_ANGLE;
            if (isBehind) {
                this.behind.merge(player.getUUID(), 1, Integer::sum);
            } else {
                this.behind.remove(player.getUUID());
            }
        }
        this.behind.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
        this.under.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
    }

    private void watchUnder(Player player, boolean patient) {
        int ticks = this.under.getOrDefault(player.getUUID(), 0);
        if (!BellyMoves.isUnder(this.boss, player)) {
            this.under.put(player.getUUID(), Math.max(0, ticks - UNDER_FORGOTTEN_PER_TICK));
        } else if (!patient) {
            this.under.put(player.getUUID(), Math.min(UNDER_TICKS, ticks + 1));
        }
    }

    private boolean someoneUnder() {
        int patience = this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS ? LATE_UNDER_TICKS : UNDER_TICKS;
        for (Player player : this.fight.players()) {
            if (this.under.getOrDefault(player.getUUID(), 0) >= patience && BellyMoves.isUnder(this.boss, player)) {
                return true;
            }
        }
        return false;
    }

    private AntzillaAttack shakeOff(boolean eating) {
        this.under.clear();
        this.behind.clear();
        if (this.justSat && !eating && this.fight.random().nextFloat() < STEP_AWAY_CHANCE) {
            AntzillaAttack away = new BellyMoves.StepAway(this.fight);
            if (away.fits()) {
                this.justSat = false;
                return away;
            }
        }
        this.justSat = true;
        return new BellyMoves.Sit(this.fight);
    }

    private boolean someoneBehind() {
        for (int ticks : this.behind.values()) {
            if (ticks >= BEHIND_TICKS) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    AntzillaAttack next() {
        boolean eating = this.boss.awaitsFood();
        if (this.boss.phaseWaiting()) {
            if (this.boss.callFood()) {
                return this.fromMiddle(new SmallMoves.Roar(this.fight));
            }
            this.last = null;
            return this.fromMiddle(this.boss.shower(this.fight));
        }
        LivingEntity target = this.fight.target();
        if (target == null) {
            return null;
        }
        HiveFeeding feeding = this.fight.feeding();
        if (feeding.feastDue()) {
            return this.fromMiddle(new FeedingMoves.CallFeast(this.fight));
        }
        if (feeding.takeSavour()) {
            return this.pulse();
        }
        if (this.someoneUnder()) {
            return this.shakeOff(eating);
        }
        if (this.fight.now() < this.restUntil) {
            return null;
        }
        if (!eating) {
            HiveOfferingEntity lump = feeding.lumpToFetch();
            if (lump != null) {
                return new FeedingMoves.Fetch(this.fight, lump);
            }
            if (feeding.takeBeetle()) {
                return new FeedingMoves.CallBeetle(this.fight);
            }
        }
        if (this.boss.takeStuck() || this.fromHome() > (this.leadsHome(target) ? WANDER_FIGHTING : WANDER)) {
            this.turnsAgain = 0L;
            return new SmallMoves.Crawl(this.fight, null);
        }
        if (this.someoneBehind() && this.fight.now() >= this.ready.getOrDefault(Move.SWAT, 0L)) {
            this.behind.clear();
            return this.take(Move.SWAT, new SwatAttack(this.fight));
        }
        double toTarget = AntzillaFight.angleTo(this.boss.position(), target.position());
        double turn = AntzillaFight.turnBetween(this.boss.facingAngle(), toTarget);
        if (this.fight.now() >= this.turnsAgain && Math.abs(turn) > TURN_ANGLE) {
            this.turnsAgain = this.fight.now() + TURN_AGAIN_TICKS;
            return new SmallMoves.Turn(this.fight, toTarget, turn > 0.0D);
        }
        if (this.lesson >= LESSONS.length && this.fight.now() - this.lastRoar >= ROAR_COOLDOWN_TICKS && this.roomToRoar()
                && this.fight.random().nextFloat() < ROAR_CHANCE) {
            this.lastRoar = this.fight.now();
            return new SmallMoves.Roar(this.fight);
        }
        if (!eating && this.pulseDue()) {
            return this.pulse();
        }
        double distance = target.distanceTo(this.boss) - Math.max(0.0D, target.getBbWidth() * 0.5D - GroundMark.PLAYER_PADDING);
        if (this.boss.stage() == AntzillaEntity.CLAWS && this.lesson < LESSONS.length) {
            AntzillaAttack taught = this.teach(distance);
            return taught != null ? taught : this.betweenLessons(distance);
        }
        List<Choice> choices = new ArrayList<>();
        if (eating) {
            this.offer(choices, Move.SCISSORS, 1.0D, distance);
            this.offer(choices, Move.VOLLEY, 3.0D, distance);
            return this.drawOr(choices, distance);
        }
        boolean late = this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS;
        this.offer(choices, Move.SCISSORS, (late ? 2.5D : 3.0D) + (feeding.charged(AntzillaCharge.CLAWS) ? CHARGED_WEIGHT : 0.0D), distance);
        this.offer(choices, Move.GRAB, 2.5D, distance);
        if (feeding.bait() != null) {
            this.offer(choices, Move.CHARGE, BAIT_WEIGHT, Move.CHARGE.closest);
        } else {
            this.offer(choices, Move.CHARGE, late ? 1.5D : 2.0D, distance);
        }
        if (late) {
            this.offer(choices, Move.STOMPS, 3.5D + (feeding.charged(AntzillaCharge.FEET) ? CHARGED_WEIGHT : 0.0D), distance);
            if (feeding.keeps(AntzillaCharge.CLAWS)) {
                this.offer(choices, Move.VOLLEY, distance > 14.0D ? 4.0D : 2.0D, distance);
            }
            boolean jaws = feeding.charged(AntzillaCharge.JAWS);
            boolean rested = this.fight.now() - this.lastLaser >= LASER_COOLDOWN_TICKS || jaws && !feeding.keeps(AntzillaCharge.JAWS);
            if (rested && (jaws || this.fight.farthest(LASER_DISTANCE) != null)) {
                this.offer(choices, Move.LASER, 6.0D, distance);
            }
        } else {
            this.offer(choices, Move.VOLLEY, distance > 14.0D ? 4.0D : 2.0D, distance);
        }
        return this.drawOr(choices, distance);
    }

    private boolean pulseDue() {
        if (this.boss.stage() != AntzillaEntity.CLOSE_QUARTERS || this.fight.feeding().pulses() == 0 || this.fight.players().isEmpty()) {
            return false;
        }
        if (this.lastPulse == 0L) {
            this.lastPulse = this.fight.now();
        }
        return this.fight.now() - this.lastPulse >= PULSE_COOLDOWN_TICKS;
    }

    private AntzillaAttack pulse() {
        this.lastPulse = this.fight.now();
        return this.fromMiddle(new PulseAttack(this.fight, this.fight.feeding().pulses()));
    }

    private boolean roomToRoar() {
        return this.fight.players().stream().noneMatch(player -> player.distanceTo(this.boss) < ROAR_ROOM);
    }

    @Nullable
    private AntzillaAttack betweenLessons(double distance) {
        List<Choice> choices = new ArrayList<>();
        this.offer(choices, Move.SCISSORS, 3.0D, distance);
        this.offer(choices, Move.GRAB, 2.5D, distance);
        if (distance > Move.SCISSORS.reach) {
            this.offer(choices, Move.VOLLEY, 3.0D, distance);
            this.offer(choices, Move.CHARGE, 2.0D, distance);
        }
        return this.drawOr(choices, distance);
    }

    @Nullable
    private AntzillaAttack drawOr(List<Choice> choices, double distance) {
        AntzillaAttack drawn = this.draw(choices);
        if (drawn != null || !this.usable(Move.SCISSORS, distance)) {
            return drawn;
        }
        if (!this.justLeft && !this.boss.awaitsFood() && this.fight.random().nextFloat() < STEP_AWAY_CHANCE) {
            AntzillaAttack away = new BellyMoves.StepAway(this.fight);
            if (away.fits()) {
                this.justLeft = true;
                return away;
            }
        }
        return this.take(Move.SCISSORS, new ScissorSweepAttack(this.fight));
    }

    @Nullable
    private AntzillaAttack teach(double distance) {
        Move move = LESSONS[this.lesson];
        AntzillaAttack attack = this.usable(move, distance) ? this.make(move) : null;
        if (attack != null && attack.fits()) {
            this.lesson++;
            this.waited = 0;
            return this.take(move, attack);
        }
        if (++this.waited >= LESSON_PATIENCE_TICKS) {
            this.waited = 0;
            this.lesson++;
        }
        return null;
    }

    private boolean usable(Move move, double distance) {
        if (distance > move.reach || distance < move.closest) {
            return false;
        }
        return switch (move) {
            case VOLLEY -> this.boss.hasClaw(AntzillaPart.LEFT_CLAW) || this.boss.hasClaw(AntzillaPart.RIGHT_CLAW);
            case GRAB -> this.boss.hasClaw(AntzillaPart.RIGHT_CLAW) && GrabAttack.canLift(this.fight.target());
            default -> true;
        };
    }

    private void offer(List<Choice> choices, Move move, double weight, double distance) {
        if (move != this.last && this.usable(move, distance) && this.fight.now() >= this.ready.getOrDefault(move, 0L)) {
            choices.add(new Choice(move, weight));
        }
    }

    @Nullable
    private AntzillaAttack draw(List<Choice> choices) {
        while (!choices.isEmpty()) {
            double total = 0.0D;
            for (Choice choice : choices) {
                total += choice.weight();
            }
            double roll = this.fight.random().nextDouble() * total;
            Choice picked = choices.get(choices.size() - 1);
            for (Choice choice : choices) {
                roll -= choice.weight();
                if (roll <= 0.0D) {
                    picked = choice;
                    break;
                }
            }
            AntzillaAttack attack = this.make(picked.move());
            if (attack.fits()) {
                AntzillaAttack taken = this.take(picked.move(), attack);
                return picked.move() == Move.LASER ? this.fromMiddle(taken) : taken;
            }
            choices.remove(picked);
        }
        return null;
    }

    private boolean leadsHome(LivingEntity target) {
        return target instanceof KingEntity || target.distanceTo(this.boss) <= Move.SCISSORS.reach
                || target.position().subtract(this.boss.home()).horizontalDistance() < this.fromHome();
    }

    private double fromHome() {
        Vec3 home = this.boss.home();
        return this.boss.position().subtract(home).horizontalDistance();
    }

    private AntzillaAttack fromMiddle(AntzillaAttack attack) {
        return this.fromHome() > CENTRED ? new SmallMoves.Crawl(this.fight, attack) : attack;
    }

    private LaserAttack.Pattern nextPattern() {
        if (this.lasers++ == 0) {
            return LaserAttack.Pattern.SWEEP;
        }
        LaserAttack.Pattern[] later = {LaserAttack.Pattern.CROSS, LaserAttack.Pattern.PENDULUM, LaserAttack.Pattern.RAKE};
        LaserAttack.Pattern pattern;
        do {
            pattern = later[this.fight.random().nextInt(later.length)];
        } while (pattern == this.lastPattern);
        this.lastPattern = pattern;
        return pattern;
    }

    private AntzillaAttack take(Move move, AntzillaAttack attack) {
        this.last = move;
        this.justLeft = false;
        this.ready.put(move, this.fight.now() + move.restTicks);
        if (move == Move.LASER) {
            this.lastLaser = this.fight.now();
        }
        return attack;
    }

    private AntzillaAttack make(Move move) {
        return switch (move) {
            case SCISSORS -> new ScissorSweepAttack(this.fight);
            case VOLLEY -> new VolleyAttack(this.fight, this.boss.stage() == AntzillaEntity.CLAWS && this.lesson >= LESSONS.length
                    && this.fight.random().nextFloat() < VOLLEY_CHARGE_CHANCE);
            case CHARGE -> new ChargeAttack(this.fight, this.lesson >= LESSONS.length && this.fight.random().nextFloat()
                    < (this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS ? LATE_BRANCH_CHANCE : LOOKBACK_CHANCE), 0.0D);
            case GRAB -> new GrabAttack(this.fight);
            case SWAT -> new SwatAttack(this.fight);
            case STOMPS -> new StompWaltzAttack(this.fight);
            case LASER -> new LaserAttack(this.fight, this.nextPattern());
        };
    }

    void save(CompoundTag tag) {
        tag.putInt("Lesson", this.lesson);
        tag.putInt("Lasers", this.lasers);
    }

    void load(CompoundTag tag) {
        this.lesson = Mth.clamp(tag.getInt("Lesson"), 0, LESSONS.length);
        this.lasers = Math.max(0, tag.getInt("Lasers"));
    }

    enum Move {
        SCISSORS(0.0D, 17.0D, 0),
        VOLLEY(6.0D, 40.0D, 160),
        CHARGE(10.0D, 44.0D, 200),
        GRAB(0.0D, 15.0D, 120),
        SWAT(0.0D, 30.0D, 200),
        STOMPS(0.0D, 18.0D, 100),
        LASER(0.0D, 64.0D, 0);

        final double closest;
        final double reach;
        final int restTicks;

        Move(double closest, double reach, int restTicks) {
            this.closest = closest;
            this.reach = reach;
            this.restTicks = restTicks;
        }
    }

    private record Choice(Move move, double weight) {
    }
}
