package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class CourtAttack extends EmperorAttack {
    private static final int PLACES = 6;
    private static final int FEWEST_PLACES = 4;
    private static final double RADIUS = 6.0D;
    private static final double STANDS_BACK = 10.7D;
    private static final double FORMED = 1.7D;
    private static final double HALF = 0.7D;
    private static final double CROSS = 0.34D;
    private static final double CLASH = 0.4D;
    private static final double DAZED_SECONDS = 3.0D;
    private static final Order[] ORDERS = {new Order(3.3D, 1.35D, 0), new Order(5.1D, 1.4D, 1, 2), new Order(7.2D, 1.75D, 0, 1, 2)};
    private static final double SPIT = 6.2D;
    private static final double LAST_LUNGE = 5.5D;

    private final double[] angles = new double[PLACES];
    private final ScorpionEntity[] places = new ScorpionEntity[PLACES];
    private Vec3 center = Vec3.ZERO;

    CourtAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.COURT;
    }

    @Override
    boolean fits() {
        LivingEntity target = this.fight.target();
        if (target == null || this.small.limit() < FEWEST_PLACES) {
            return false;
        }
        Vec3 at = this.fight.spotOf(target);
        int open = 0;
        for (int i = 0; i < PLACES; i++) {
            Vec3 spot = EmperorFight.off(at, Math.PI / 6.0D + i * Math.PI / 3.0D, RADIUS);
            open += this.fight.floor().open(spot.x, spot.z) ? 1 : 0;
        }
        return this.fight.floor().open(at.x, at.z) && open >= FEWEST_PLACES;
    }

    @Override
    protected void script() {
        this.center = this.fight.spotOf(this.fight.target());
        Vec3 from = this.ground();
        double back = EmperorFight.angleTo(this.center, from);
        Vec3 stand = this.fight.onFloor(EmperorFight.off(this.center, back, this.fight.floor().reach(this.center, back, STANDS_BACK)));
        this.face(back + Math.PI);
        this.glide(0.1D, FORMED, stand, MotionPath.Ease.SMOOTH);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.9F);
        this.boss.shake(0.35F, 16);
        for (int i = 0; i < PLACES; i++) {
            int place = i;
            this.angles[i] = back + Math.PI + Math.PI / 6.0D + i * Math.PI / 3.0D;
            this.at(0.2D + i * 0.08D, () -> this.takePlace(place));
        }
        for (Order order : ORDERS) {
            this.at(order.strike() - order.tell(), () -> this.call(order));
            this.at(order.strike(), () -> this.boss.shake(0.15F, 4));
        }
        this.at(SPIT - 1.4D, () -> SpitGlob.launch(this, this.center, EmperorFight.angleTo(this.ground(), this.center), 1.5D, SPIT, 1.4D, 1.2D));
        this.jab(7.6D, 8.9D, LAST_LUNGE);
    }

    private Vec3 place(int place) {
        return this.fight.onFloor(EmperorFight.off(this.center, this.angles[place], RADIUS));
    }

    private void takePlace(int place) {
        Vec3 spot = this.place(place);
        if (!this.fight.floor().open(spot.x, spot.z)) {
            return;
        }
        List<ScorpionEntity> riders = this.small.available();
        riders.removeAll(Arrays.asList(this.places));
        if (riders.isEmpty()) {
            this.places[place] = this.small.emerge(spot);
            if (this.places[place] != null) {
                this.small.reserve(this.places[place]);
            }
            return;
        }
        this.places[place] = riders.getFirst();
        this.small.leap(riders.getFirst(), spot, this.tick(FORMED), 3.0D, false);
    }

    private boolean here(int place) {
        return this.places[place] != null && this.small.ready(this.places[place]);
    }

    private void call(Order order) {
        this.sound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 2.0F, 0.7F);
        boolean last = order == ORDERS[ORDERS.length - 1];
        for (int line : order.lines()) {
            if (!this.here(line) && !this.here(line + 3)) {
                continue;
            }
            double angle = this.angles[line];
            Vec3 start = this.fight.onFloor(EmperorFight.off(this.center, angle + Math.PI, RADIUS + 0.4D));
            GroundMark mark = this.lane(start, angle, HALF, RADIUS * 2.0D + 0.8D, order.strike() - order.tell(), order.strike(), (last ? CLASH : CROSS) + 0.05D);
            if (!this.fight.staysFair(mark)) {
                continue;
            }
            List<ScorpionEntity> runners = Stream.of(this.places[line], this.places[line + 3]).filter(Objects::nonNull).toList();
            this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.DART, () -> {
                this.run(line, last);
                this.run(line + 3, last);
                if (!last) {
                    ScorpionEntity swap = this.places[line];
                    this.places[line] = this.places[line + 3];
                    this.places[line + 3] = swap;
                }
            }).by(runners));
            this.at(this.commit(order.strike(), SMALL_STING_PEAK_SECONDS), () -> this.sound(AntarchySoundEvents.SCORPION_ATTACK.get(), 1.2F, 1.0F));
            for (int place = line; place < PLACES; place += 3) {
                if (this.here(place)) {
                    this.small.aim(this.places[place], this.angles[place] + Math.PI, this.tick(order.strike()));
                }
            }
        }
        if (last) {
            this.strikeSound(order.strike() + 0.2D, 1.6F, 0.7F);
            this.at(order.strike() + 0.2D, () -> {
                this.fight.effects().crash(this.center);
                this.sound(BlockSounds.vanilla("block.deepslate.break"), 2.0F, 0.6F);
            });
        }
    }

    private void run(int place, boolean last) {
        if (!this.here(place)) {
            return;
        }
        ScorpionEntity scorpion = this.places[place];
        double angle = this.angles[place];
        if (!last) {
            Vec3 bend = this.fight.onFloor(EmperorFight.off(this.center, angle + Math.PI / 2.0D, 0.45D));
            this.small.cross(scorpion, bend, this.place((place + 3) % PLACES), this.span(CROSS));
            return;
        }
        this.small.cross(scorpion, this.fight.onFloor(EmperorFight.off(this.center, angle, 1.25D)),
                this.fight.onFloor(EmperorFight.off(this.center, angle, 1.8D)), this.span(CLASH));
        this.after(0.45D, () -> {
            if (this.small.ready(scorpion)) {
                this.small.daze(scorpion, (int) Math.round(DAZED_SECONDS * 20.0D));
            }
        });
    }

    private record Order(double strike, double tell, int... lines) {
    }
}
