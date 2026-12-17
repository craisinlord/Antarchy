package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.Set;
import java.util.EnumSet;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

enum QueenAttacks {
    BITE(null, 1, 3, 0.0D, false, CloseBite::new),
    JAWS(QueenHead.Law.SPACE, 1, 3, 4.0D, true, TearBite::new),
    FOLD(QueenHead.Law.SPACE, 1, 1, 28.0D, true, FoldedBeam::new),
    PACK(QueenHead.Law.SPACE, 1, 1, 30.0D, true, Manticores::new),
    SHELL(QueenHead.Law.TIME, 1, 3, 7.0D, true, SlowShell::new),
    RETURN(QueenHead.Law.TIME, 1, 3, 5.0D, true, ReturnFire::new),
    FROZEN(QueenHead.Law.TIME, 1, 1, 35.0D, false, FrozenMoment::new),
    SINGULARITY(QueenHead.Law.GRAVITY, 1, 10, 15.0D, true, Singularity::new),
    RAIN(QueenHead.Law.GRAVITY, 1, 3, 5.0D, true, FireballRain::new),
    GROUNDED(QueenHead.Law.GRAVITY, 1, 0, 3.0D, true, Grounded::new),
    VOLLEY(null, 1, 3, 9.0D, true, Volley::new),
    DROP(null, 1, 3, 9.0D, true, BodyDrop::new),
    DASH(QueenHead.Law.TIME, 2, 2, 8.0D, false, HasteDash::new),
    FLIGHT(null, 1, 1, 60.0D, true, WingPass::new),
    WALK(QueenHead.Law.SPACE, 2, 1, 20.0D, true, TearWalk::new),
    SWEEP(QueenHead.Law.GRAVITY, 1, 3, 10.0D, true, LowSweep::new),
    CLOSING(null, 3, 2, 20.0D, true, ClosingWave::new),
    FLIP(QueenHead.Law.GRAVITY, 1, 4, 6.0D, true, PlateFlip::new),
    PLUNGE(null, 1, 5, 6.0D, true, Plunge::new),
    PATTERN(QueenHead.Law.GRAVITY, 1, 2, 30.0D, true, PlatePattern::new),
    HEAVY(QueenHead.Law.GRAVITY, 1, 2, 14.0D, true, MarkedPlates::heavy),
    DOORS(QueenHead.Law.SPACE, 2, 2, 16.0D, true, TearDoors::new),
    CROSS(null, 1, 1, 20.0D, true, CrossFloor::new),
    SLOW(QueenHead.Law.TIME, 2, 4, 18.0D, true, MarkedPlates::slow),
    STOP(QueenHead.Law.TIME, 2, 3, 26.0D, true, MarkedPlates::stopped);

    private static final Set<QueenAttacks> OPEN_GROUND = EnumSet.of(JAWS, SHELL, RETURN, FROZEN, DASH, WALK);

    @Nullable
    final QueenHead.Law law;
    final int stage;
    final int weight;
    final double cooldown;
    final boolean reachesFar;
    private final Maker maker;

    QueenAttacks(@Nullable QueenHead.Law law, int stage, int weight, double cooldown, boolean reachesFar, Maker maker) {
        this.law = law;
        this.stage = stage;
        this.weight = weight;
        this.cooldown = cooldown;
        this.reachesFar = reachesFar;
        this.maker = maker;
    }

    boolean unlocked(int stage) {
        return stage >= this.stage;
    }

    boolean inCage() {
        return !OPEN_GROUND.contains(this);
    }

    @Nullable
    QueenCagePlates.Rune rune() {
        return switch (this) {
            case FLIP -> QueenCagePlates.Rune.TURN;
            case HEAVY -> QueenCagePlates.Rune.HEAVY;
            case DOORS, FOLD -> QueenCagePlates.Rune.TEAR;
            case SLOW -> QueenCagePlates.Rune.SLOW;
            case STOP -> QueenCagePlates.Rune.STOP;
            default -> null;
        };
    }

    boolean ofPlates() {
        return this.ordinal() >= FLIP.ordinal();
    }

    boolean reaches(boolean across, int stage) {
        return switch (this) {
            case BITE, FLIGHT, WALK, SINGULARITY, DASH, SWEEP, CLOSING -> !across;
            case SHELL -> !across || stage >= 3;
            case PLUNGE -> across;
            default -> true;
        };
    }

    boolean on(QueenTrack track, QueenEntity boss) {
        if (this.law != null && boss.broken(QueenHead.of(this.law))) {
            return false;
        }
        return switch (this) {
            case DROP, DASH, FLIGHT, WALK, CROSS, CLOSING -> track == QueenTrack.BODY;
            case BITE, PLUNGE -> track != QueenTrack.BODY;
            case VOLLEY -> track == QueenTrack.CENTER || boss.broken(QueenHead.CENTER) && track != QueenTrack.BODY;
            default -> track.head() != null && track.head().law() == this.law;
        };
    }

    @Nullable
    QueenAttacks partner(boolean caged) {
        if (!caged) {
            return this.partner();
        }
        return switch (this) {
            case SINGULARITY -> DROP;
            case DROP, CLOSING -> VOLLEY;
            case SWEEP, HEAVY, PACK -> RAIN;
            case PLUNGE -> DOORS;
            default -> null;
        };
    }

    @Nullable
    private QueenAttacks partner() {
        return switch (this) {
            case SHELL -> FOLD;
            case SINGULARITY -> JAWS;
            case RAIN -> RETURN;
            case DROP -> BITE;
            case PLUNGE -> DOORS;
            default -> null;
        };
    }

    double partnerWindow() {
        return this == DROP ? 4.5D : 2.5D;
    }

    QueenAttack make(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        if ((this == VOLLEY || this == RAIN) && fight.upOf(target) != fight.up()) {
            return new ThreeHeads(fight, target, this == RAIN);
        }
        if (this == DROP && fight.upOf(target) != fight.up()) {
            return new FarDrop(fight, target);
        }
        return this.maker.make(fight, target, head);
    }

    @FunctionalInterface
    private interface Maker {
        QueenAttack make(QueenFight fight, LivingEntity target, @Nullable QueenHead head);
    }
}
