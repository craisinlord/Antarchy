package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MeteorShowerAttack extends AntzillaAttack {
    private static final double FIRST = 3.4D;
    private static final double EVERY = 0.34D;
    private static final int METEORS = 26;
    private static final int DUD = 21;
    private static final double FALL = 1.7D;
    private static final double SMALLEST = 3.0D;
    private static final double SPREAD = 1.6D;
    private static final double NEAREST = 8.0D;
    private static final double FARTHEST = 30.0D;
    private static final double SCREAM_ENDS = 14.5D;
    private static final int PLACE_TRIES = 12;

    private int aimedAt;
    @Nullable
    private AntzillaMissileEntity dud;
    private boolean dudBack;

    MeteorShowerAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.SCREAM;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.track();
        this.at(0.4D, () -> {
            this.sound(AntzillaSounds.SCREAM, 4.0F, 0.6F);
            this.boss.shake(0.12F, 260);
        });
        for (int i = 0; i < METEORS; i++) {
            int index = i;
            double show = FIRST + i * EVERY;
            this.at(show, () -> this.drop(index, show));
        }
        this.at(SCREAM_ENDS, () -> this.sound(AntzillaSounds.ROAR, 3.0F, 0.8F));
    }

    @Override
    protected void everyTick(long now) {
        if (this.time() > 0.4D && this.time() < SCREAM_ENDS && this.boss.tickCount % 4 == 0) {
            this.fight.effects().heat(this.boss.position().add(0.0D, 11.0D, 0.0D), 4);
        }
    }

    private void drop(int index, double show) {
        double radius = SMALLEST + this.fight.random().nextDouble() * SPREAD;
        long lands = this.tick(show + FALL);
        Vec3 spot = this.place(index % 3 == 0, radius, lands);
        if (spot == null) {
            return;
        }
        boolean dud = index == DUD;
        this.fight.addProp(this.falling(dud, spot, show));
        GroundMark mark = this.circle(spot, radius, show, show + FALL, 0.0D);
        AntzillaStrike strike = new AntzillaStrike(mark, AntzillaStrike.Kind.METEOR, () -> this.landed(spot, radius));
        this.fight.strike(strike);
        if (dud) {
            this.at(show + FALL - 0.05D, () -> {
                this.fight.withdraw(other -> other == strike);
                this.sound(AntzillaSounds.FIZZ, 2.0F, 0.6F);
            });
        }
    }

    private AntzillaMissileEntity falling(boolean dud, Vec3 spot, double show) {
        Vec3 sky = spot.add((this.fight.random().nextDouble() - 0.5D) * 16.0D, 40.0D, (this.fight.random().nextDouble() - 0.5D) * 16.0D);
        AntzillaMissileEntity meteor = AntzillaMissileEntity.shot(this.fight.level(),
                dud ? AntzillaMissileEntity.Kind.DUD : AntzillaMissileEntity.Kind.METEOR, sky, spot, this.span(FALL));
        if (dud) {
            meteor.returnsTo(this.boss);
            this.dud = meteor;
        }
        return meteor;
    }

    private void landed(Vec3 spot, double radius) {
        this.sound(AntzillaSounds.LAND, 2.5F, 0.9F);
        this.fight.effects().blast(spot, radius);
        this.boss.shake(0.15F, 5);
    }

    @Nullable
    private Vec3 place(boolean aimed, double radius, long lands) {
        List<Player> players = this.fight.players();
        if (aimed && !players.isEmpty()) {
            Player player = players.get(this.aimedAt++ % players.size());
            Vec3 spot = this.fight.onFloor(player.position());
            return MeteorGaps.fair(this.fight, spot, radius, lands, FALL) ? spot : null;
        }
        Vec3 home = this.boss.home();
        for (int i = 0; i < PLACE_TRIES; i++) {
            double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
            double distance = NEAREST + this.fight.random().nextDouble() * (FARTHEST - NEAREST);
            Vec3 spot = this.fight.onFloor(AntzillaFight.off(home, angle, distance));
            if (MeteorGaps.clear(this.fight, spot, radius, lands) && MeteorGaps.fair(this.fight, spot, radius, lands, FALL)) {
                return spot;
            }
        }
        return null;
    }

    void dudReturned() {
        if (this.dudBack) {
            return;
        }
        this.dudBack = true;
        this.boss.crackHead();
        this.boss.shake(0.8F, 12);
        this.sound(AntzillaSounds.CRACK, 3.0F, 0.6F);
        this.fight.effects().blast(this.boss.position().add(0.0D, 10.0D, 0.0D), 3.0D);
        this.fight.withdraw(strike -> true);
        this.fight.startNext(new ScreamBreakAttack(this.fight));
        this.finishNow();
    }

    @Override
    protected void stop() {
        if (this.dud != null) {
            this.dud.discard();
        }
        if (this.ranToEnd() || this.dudBack) {
            this.boss.showerOver();
        }
    }

    static final class ScreamBreakAttack extends AntzillaAttack {
        ScreamBreakAttack(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.SCREAM_BREAK;
        }

        @Override
        protected void script() {
            this.hold();
        }
    }
}
