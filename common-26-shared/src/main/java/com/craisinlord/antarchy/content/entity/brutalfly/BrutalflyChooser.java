package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

final class BrutalflyChooser {
    private static final Move[] LESSONS = {Move.STING, Move.SCREECH, Move.POLLEN};
    private static final Move[] AIR_LESSONS = {Move.BOMBING, Move.RAZOR, Move.CHARGE, Move.LAND, Move.STRAFE, Move.BROOD};
    private static final int FEWEST_STRINGS = 1;
    private static final int MORE_STRINGS = 2;
    private static final double STUCK_WEIGHT = 3.0D;
    private static final int LESSON_PATIENCE_TICKS = 100;
    private static final int LONGEST_WAIT_STEP = 10;
    private static final int REST_TICKS = 10;
    private static final int REST_SPREAD = 10;
    private static final int FIRST_REST_TICKS = 30;
    private static final int IN_FACE_TICKS = 10;
    private static final int SHORTEST_REST = 6;

    private final BrutalflyFight fight;
    private final BrutalflyEntity boss;
    private final Map<Move, Long> ready = new EnumMap<>(Move.class);
    @Nullable
    private Move last;
    private int lesson;
    private int airLesson;
    private boolean stormTaught;
    private int groundLeft;
    @Nullable
    private Move waitingFor;
    private long waited;
    private long lastWait;
    private int inFace;
    private long restUntil;

    BrutalflyChooser(BrutalflyFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    void reset() {
        this.ready.clear();
        this.last = null;
        this.lesson = 0;
        this.airLesson = 0;
        this.stormTaught = false;
        this.groundLeft = 0;
        this.waitingFor = null;
        this.inFace = 0;
        this.restUntil = 0L;
    }

    void rest() {
        int ticks = this.last == null ? FIRST_REST_TICKS : REST_TICKS + this.fight.random().nextInt(REST_SPREAD);
        this.restUntil = this.fight.now() + this.scaled(ticks);
    }

    boolean rested() {
        return this.fight.now() >= this.restUntil;
    }

    void watch() {
        this.inFace = !this.boss.airborne() && ScreechAttack.someoneInFace(this.fight) ? this.inFace + 1 : 0;
    }

    @Nullable
    BrutalflyAttack next() {
        if (this.boss.phaseWaiting()) {
            if (this.boss.stage() == BrutalflyEntity.GROUND) {
                return new TakeOff(this.fight);
            }
            return this.boss.landed() && this.fight.findingBrood() ? null : new MoltSequence(this.fight);
        }
        LivingEntity target = this.fight.target();
        if (target == null || this.fight.now() < this.restUntil) {
            return null;
        }
        double distance = target.distanceTo(this.boss);
        if (this.boss.airborne()) {
            return this.inAir(target, distance);
        }
        if (this.boss.landed() && (this.groundLeft <= 0 || distance > StingAttack.REACH)) {
            return new LiftOff(this.fight);
        }
        BrutalflyAttack ground = this.onGround(distance);
        if (ground != null && this.boss.landed()) {
            this.groundLeft--;
        }
        return ground;
    }

    @Nullable
    private BrutalflyAttack onGround(double distance) {
        if (this.inFace >= IN_FACE_TICKS) {
            Move punish = this.ready(Move.BITE) ? Move.BITE : Move.SCREECH;
            if (this.ready(punish)) {
                this.inFace = 0;
                BrutalflyAttack attack = this.make(punish);
                if (attack.fits()) {
                    return this.take(punish, attack);
                }
            }
        }
        if (this.lesson < LESSONS.length) {
            return this.teach(LESSONS[this.lesson], distance, () -> this.lesson++);
        }
        List<Choice> choices = new ArrayList<>();
        this.offer(choices, Move.STING, 3.0D, distance);
        this.offer(choices, Move.POLLEN, distance < 10.0D ? 3.0D : 1.5D, distance);
        this.offer(choices, Move.SCREECH, 2.0D, distance);
        return this.draw(choices);
    }

    @Nullable
    private BrutalflyAttack inAir(LivingEntity target, double distance) {
        boolean storm = this.boss.stage() >= BrutalflyEntity.STORM;
        if (storm && !this.stormTaught) {
            return this.teach(Move.STORM, distance, () -> this.stormTaught = true);
        }
        if (!storm && this.airLesson < AIR_LESSONS.length) {
            return this.teach(AIR_LESSONS[this.airLesson], distance, () -> this.airLesson++);
        }
        List<Choice> choices = new ArrayList<>();
        this.offer(choices, Move.BOMBING, 3.0D, distance);
        this.offer(choices, Move.RAZOR, 2.5D, distance);
        this.offer(choices, Move.CHARGE, 2.5D, distance);
        this.offer(choices, Move.STRAFE, 2.0D, distance);
        this.offer(choices, Move.GUST, 2.0D, distance);
        this.offer(choices, Move.SWOOP, this.fight.stuck(target) ? 2.0D * STUCK_WEIGHT : 2.0D, distance);
        this.offer(choices, Move.LAND, 2.5D, distance);
        this.offer(choices, Move.BROOD, 2.0D, distance);
        if (storm) {
            this.offer(choices, Move.STORM, 4.0D, distance);
        }
        return this.draw(choices);
    }

    @Nullable
    private BrutalflyAttack teach(Move move, double distance, Runnable learned) {
        BrutalflyAttack attack = this.usable(move, distance) ? this.make(move) : null;
        if (attack != null && attack.fits()) {
            this.waitingFor = null;
            learned.run();
            return this.take(move, attack);
        }
        long now = this.fight.now();
        if (this.waitingFor != move) {
            this.waitingFor = move;
            this.waited = 0L;
        } else {
            this.waited += Math.min(now - this.lastWait, LONGEST_WAIT_STEP);
        }
        this.lastWait = now;
        if (this.waited >= LESSON_PATIENCE_TICKS) {
            this.waitingFor = null;
            learned.run();
        }
        return null;
    }

    private boolean usable(Move move, double distance) {
        return distance >= move.closest && distance <= move.reach;
    }

    private boolean ready(Move move) {
        return this.fight.now() >= this.ready.getOrDefault(move, 0L);
    }

    private void offer(List<Choice> choices, Move move, double weight, double distance) {
        if (this.usable(move, distance) && this.ready(move)) {
            choices.add(new Choice(move, move == this.last ? weight * 0.25D : weight));
        }
    }

    @Nullable
    private BrutalflyAttack draw(List<Choice> choices) {
        while (!choices.isEmpty()) {
            double total = 0.0D;
            for (Choice choice : choices) {
                total += choice.weight();
            }
            double roll = this.fight.random().nextDouble() * total;
            Choice picked = choices.getLast();
            for (Choice choice : choices) {
                roll -= choice.weight();
                if (roll <= 0.0D) {
                    picked = choice;
                    break;
                }
            }
            BrutalflyAttack attack = this.make(picked.move());
            if (attack.fits()) {
                return this.take(picked.move(), attack);
            }
            choices.remove(picked);
        }
        return null;
    }

    private BrutalflyAttack take(Move move, BrutalflyAttack attack) {
        if (move == Move.LAND) {
            this.groundLeft = FEWEST_STRINGS + this.fight.random().nextInt(MORE_STRINGS);
        }
        this.last = move;
        this.ready.put(move, this.fight.now() + this.scaled(move.restTicks));
        return attack;
    }

    private int scaled(int ticks) {
        if (!this.boss.isGlimmerEcho()) {
            return ticks;
        }
        return Math.max(SHORTEST_REST, (int) Math.round(ticks * AntarchySettings.glimmerBrutalflyCooldownMultiplier()));
    }

    private BrutalflyAttack make(Move move) {
        return switch (move) {
            case STING -> new StingAttack(this.fight);
            case SCREECH -> new ScreechAttack(this.fight);
            case BITE -> new BiteAttack(this.fight);
            case POLLEN -> new PollenAttack(this.fight);
            case BOMBING -> new BombingRun(this.fight);
            case RAZOR -> new RazorPass(this.fight);
            case CHARGE -> new WingCharge(this.fight);
            case STRAFE -> new StrafeAttack(this.fight);
            case GUST -> new GustAttack(this.fight);
            case SWOOP -> new SwoopAttack(this.fight);
            case LAND -> new Landing(this.fight);
            case BROOD -> new BroodPass(this.fight);
            case STORM -> new RazorPass(this.fight).then(new GustAttack(this.fight)).then(new StrafeAttack(this.fight, true)).then(new WingCharge(this.fight));
        };
    }

    void save(CompoundTag tag) {
        tag.putInt("Lesson", this.lesson);
        tag.putInt("AirLesson", this.airLesson);
        tag.putBoolean("StormTaught", this.stormTaught);
        tag.putInt("GroundLeft", this.groundLeft);
    }

    void load(CompoundTag tag) {
        this.lesson = Math.clamp(tag.getInt("Lesson").orElse(0), 0, LESSONS.length);
        this.airLesson = Math.clamp(tag.getInt("AirLesson").orElse(0), 0, AIR_LESSONS.length);
        this.stormTaught = tag.getBoolean("StormTaught").orElse(false);
        this.groundLeft = Math.clamp(tag.getInt("GroundLeft").orElse(0), 0, FEWEST_STRINGS + MORE_STRINGS);
    }

    enum Move {
        STING(StingAttack.CLOSEST, StingAttack.REACH, 40),
        SCREECH(0.0D, ScreechAttack.RANGE, 160),
        BITE(0.0D, ScreechAttack.IN_FACE + 4.0D, 80),
        POLLEN(0.0D, PollenAttack.REACH, 100),
        BOMBING(BombingRun.CLOSEST, BombingRun.REACH, 90),
        RAZOR(0.0D, RazorPass.REACH, 140),
        CHARGE(0.0D, WingCharge.REACH, 200),
        STRAFE(0.0D, StrafeAttack.REACH, 160),
        GUST(0.0D, GustAttack.REACH, 160),
        SWOOP(0.0D, SwoopAttack.REACH, 100),
        LAND(0.0D, Landing.REACH, 300),
        BROOD(0.0D, BroodPass.REACH, 400),
        STORM(0.0D, RazorPass.REACH, 260);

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
