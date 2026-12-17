package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Manticores extends QueenHeadAttack {
    private static final double BESIDE = 9.0D;
    private static final double RISE = 1.5D;
    private static final int TEAR_LIFE_TICKS = 240;
    private static final int MOST_AT_ONCE = 2;
    private static final double RING_REACH = 14.0D;
    private static final double TEARS = 0.6D;
    private static final double CLIMBS = 1.7D;
    private static final double TEAR_RISE = 1.8D;
    private static final double DOOR_NEAREST = 9.0D;
    private static final double DOOR_FURTHEST = 28.0D;

    Manticores(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.room() > 0;
    }

    private int room() {
        if (this.fight.cage() != null) {
            return Math.min(Math.min(MOST_AT_ONCE, this.fight.manticoreRoom()), this.doors().size());
        }
        return Math.min(MOST_AT_ONCE, this.boss.manticoreCap() - this.fight.manticores());
    }

    @Override
    protected void script() {
        if (this.fight.cage() != null) {
            this.climbOut();
            return;
        }
        LivingEntity furthest = this.fight.foes().stream()
                .max(Comparator.comparingDouble(foe -> foe.distanceToSqr(this.boss)))
                .orElse(this.target);
        Vec3 aim = this.ground(furthest.position());
        Vec3 ringDoor = this.ringDoorNear(aim);
        double side;
        if (ringDoor != null) {
            side = QueenFight.flat(aim, ringDoor).dot(this.across(aim)) >= 0.0D ? 1.0D : -1.0D;
        } else {
            side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        }
        Vec3 first = ringDoor != null ? ringDoor : this.doorBeside(aim, side);
        Vec3 second = this.doorBeside(aim, -side);
        int room = this.room();
        DimensionalTearEntity one = this.open(first, aim, (room + 1) / 2);
        DimensionalTearEntity two = this.open(second, aim, room / 2);
        one.linkTo(two);
        two.linkTo(one);
        this.fight.level().addFreshEntity(one);
        this.fight.level().addFreshEntity(two);
        this.fight.recountManticores();
        this.shoot(0.0D);
        this.until(QueenMove.SHOOT.length());
    }

    private List<Integer> doors() {
        QueenCagePlates plates = this.fight.plates();
        Vec3 aim = this.aim();
        List<Integer> doors = new ArrayList<>();
        for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
            double away = plates.middle(plate).subtract(aim).horizontalDistance();
            if (away >= DOOR_NEAREST && away <= DOOR_FURTHEST && plates.free(plate) && plate != this.fight.herPlate()
                    && plates.accepts(plate, QueenCagePlates.Rune.TEAR) && !this.fight.burning(plate, this.up())) {
                doors.add(plate);
            }
        }
        return doors;
    }

    private void climbOut() {
        QueenCagePlates plates = this.fight.plates();
        List<Integer> doors = this.doors();
        int count = this.room();
        Vec3 aim = this.aim();
        this.move(QueenMove.PORTAL, TEARS - QueenMove.PORTAL_CUT);
        int first = doors.remove(this.fight.random().nextInt(doors.size()));
        List<Integer> chosen = new ArrayList<>(List.of(first));
        if (count > 1) {
            Vec3 way = QueenFight.flat(aim, plates.middle(first));
            doors.stream().min(Comparator.comparingDouble(plate -> QueenFight.flat(aim, plates.middle(plate)).dot(way))).ifPresent(chosen::add);
        }
        for (int plate : chosen) {
            Vec3 middle = plates.middle(plate);
            Vec3 spot = new Vec3(middle.x, (1.0D + TEAR_RISE) * this.up(), middle.z);
            plates.show(plate, QueenCagePlates.Rune.TEAR, this.fight.now(), this.tick(CLIMBS + 0.6D));
            this.at(TEARS, () -> {
                QueenTearEntity tear = this.prop(QueenTearEntity.open(this.fight.level(), spot, QueenFight.angleTo(middle, aim),
                        QueenTearEntity.Size.NORMAL, this.span(CLIMBS - TEARS + 0.6D)));
                tear.glow(this.fight.now(), this.tick(CLIMBS));
                this.fight.effects().dust(new Vec3(middle.x, this.up(), middle.z), 0.6F);
            });
            this.at(CLIMBS, () -> this.fight.leap(spot, QueenFight.flat(middle, this.aim()), this.target));
        }
        this.until(CLIMBS + 0.6D);
    }

    private DimensionalTearEntity open(Vec3 door, Vec3 aim, int count) {
        float yaw = (float) -Math.toDegrees(QueenFight.angleTo(door, aim));
        DimensionalTearEntity tear = DimensionalTearEntity.createQueenManticoreTear(this.fight.level(), door, yaw, TEAR_LIFE_TICKS,
                this.boss.getUUID(), count);
        GlimmerEchoes.markSummon(this.boss, tear);
        return tear;
    }

    @Nullable
    private Vec3 ringDoorNear(Vec3 aim) {
        for (QueenTearEntity ringTear : this.fight.ring()) {
            if (ringTear.center().subtract(aim).horizontalDistance() < RING_REACH) {
                return ringTear.center();
            }
        }
        return null;
    }

    private Vec3 across(Vec3 aim) {
        Vec3 toward = QueenFight.flat(this.boss.position(), aim);
        return new Vec3(-toward.z, 0.0D, toward.x);
    }

    private Vec3 doorBeside(Vec3 aim, double side) {
        Vec3 across = this.across(aim);
        Vec3 spot = aim.add(across.scale(BESIDE * side));
        if (!this.onFloor(spot)) {
            spot = aim.add(across.scale(BESIDE * 0.5D * side));
        }
        return this.ground(spot).add(0.0D, RISE * this.up(), 0.0D);
    }
}
