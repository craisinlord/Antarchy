package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

enum QueenAttacks {
    BITE(null, 1, 3, 0.0D, false, CloseBite::new),
    JAWS(QueenHead.Law.SPACE, 1, 3, 4.0D, true, TearBite::new),
    FOLD(QueenHead.Law.SPACE, 1, 3, 6.0D, true, FoldedBeam::new),
    PACK(QueenHead.Law.SPACE, 1, 1, 30.0D, true, Manticores::new),
    SHELL(QueenHead.Law.TIME, 1, 3, 7.0D, true, SlowShell::new),
    RETURN(QueenHead.Law.TIME, 1, 3, 5.0D, true, ReturnFire::new),
    FROZEN(QueenHead.Law.TIME, 1, 1, 35.0D, false, FrozenMoment::new),
    SINGULARITY(QueenHead.Law.GRAVITY, 1, 2, 12.0D, true, Singularity::new),
    RAIN(QueenHead.Law.GRAVITY, 1, 3, 5.0D, true, FireballRain::new),
    GROUNDED(QueenHead.Law.GRAVITY, 1, 0, 3.0D, true, Grounded::new),
    VOLLEY(null, 1, 2, 8.0D, true, Volley::new),
    DROP(null, 1, 2, 10.0D, true, BodyDrop::new),
    DASH(QueenHead.Law.TIME, 2, 2, 8.0D, false, HasteDash::new),
    FLIGHT(null, 1, 1, 60.0D, true, WingPass::new),
    WALK(QueenHead.Law.SPACE, 2, 1, 20.0D, true, TearWalk::new);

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

    boolean on(QueenTrack track, QueenEntity boss) {
        if (this.law != null && boss.broken(QueenHead.of(this.law))) {
            return false;
        }
        return switch (this) {
            case DROP, DASH, FLIGHT, WALK -> track == QueenTrack.BODY;
            case BITE -> track != QueenTrack.BODY;
            case VOLLEY -> track == QueenTrack.CENTER || boss.broken(QueenHead.CENTER) && track != QueenTrack.BODY;
            default -> track.head() != null && track.head().law() == this.law;
        };
    }

    @Nullable
    QueenAttacks partner() {
        return switch (this) {
            case SHELL -> FOLD;
            case SINGULARITY -> JAWS;
            case RAIN -> RETURN;
            case DROP -> BITE;
            default -> null;
        };
    }

    double partnerWindow() {
        return this == DROP ? 4.5D : 2.5D;
    }

    QueenAttack make(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        return this.maker.make(fight, target, head);
    }

    @FunctionalInterface
    private interface Maker {
        QueenAttack make(QueenFight fight, LivingEntity target, @Nullable QueenHead head);
    }
}
