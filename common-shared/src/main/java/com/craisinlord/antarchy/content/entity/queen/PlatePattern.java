package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class PlatePattern extends QueenPlateAttack {
    private static final double RISES = 1.2D;
    private static final double HOVER = 9.0D;
    private static final double SHOWN = 1.5D;
    private static final double RELIT = 0.75D;
    private static final float[] TUNE = {1.0F, 1.189F, 1.335F, 1.498F, 1.335F, 1.782F, 1.498F, 2.0F};
    private static final int SIZE = QueenCageLayout.PLATES;
    private final List<List<Integer>> groups = new ArrayList<>();
    private double step = 0.75D;
    private double pause = 1.5D;
    private double beat = 0.8D;

    PlatePattern(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        if (this.plates != null) {
            this.choose();
        }
    }

    @Override
    protected double pace() {
        return 1.0D;
    }

    @Override
    boolean exclusive() {
        return true;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Override
    boolean fits() {
        return super.fits() && this.groups.size() >= 2;
    }

    private void choose() {
        int under = this.fight.plateUnder(this.target);
        int start = under >= 0 ? under : this.fight.herPlate();
        int stage = this.boss.stage();
        if (stage <= 1) {
            this.trail(start, this.fight.chooser().knowsPatterns() ? 4 : 3, this.fight.chooser().knowsPatterns() ? 2 : 1);
        } else if (stage == 2) {
            this.lines(start);
        } else if (this.fight.random().nextBoolean() || !this.fight.chooser().knowsPatterns()) {
            this.rings();
        } else {
            this.checker();
        }
        this.groups.forEach(group -> group.removeIf(plate -> this.plates.broken(plate)));
        this.groups.removeIf(List::isEmpty);
    }

    private void trail(int start, int count, int width) {
        List<Integer> left = new ArrayList<>();
        int spot = start;
        for (int i = 0; i < count; i++) {
            List<Integer> group = new ArrayList<>();
            for (int k = 0; k < width; k++) {
                int from = spot;
                List<Integer> options = new ArrayList<>();
                for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
                    int apart = Math.max(Math.abs(plate % SIZE - from % SIZE), Math.abs(plate / SIZE - from / SIZE));
                    if (apart <= 1 && !left.contains(plate)) {
                        options.add(plate);
                    }
                }
                if (options.isEmpty()) {
                    break;
                }
                spot = i == 0 && k == 0 ? start : options.get(this.fight.random().nextInt(options.size()));
                left.add(spot);
                group.add(spot);
            }
            this.groups.add(group);
        }
    }

    private void lines(int start) {
        this.beat = 0.8D;
        int row = start / SIZE;
        int column = start % SIZE;
        int otherRow = (row + 2) % SIZE;
        int otherColumn = (column + 3) % SIZE;
        this.groups.add(line(row, true));
        this.groups.add(line(column, false));
        this.groups.add(line(otherRow, true));
        this.groups.add(line(otherColumn, false));
    }

    private static List<Integer> line(int index, boolean row) {
        List<Integer> plates = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            plates.add(row ? index * SIZE + i : i * SIZE + index);
        }
        return plates;
    }

    private void rings() {
        this.pause = 1.1D;
        this.beat = 2.2D;
        int middle = SIZE / 2;
        for (int ring = middle; ring >= 0; ring--) {
            List<Integer> group = new ArrayList<>();
            for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
                if (Math.max(Math.abs(plate % SIZE - middle), Math.abs(plate / SIZE - middle)) == ring) {
                    group.add(plate);
                }
            }
            this.groups.add(group);
        }
    }

    private void checker() {
        this.pause = 1.6D;
        this.beat = 2.2D;
        for (int half = 0; half < 2; half++) {
            List<Integer> group = new ArrayList<>();
            for (int plate = half; plate < QueenCagePlates.COUNT; plate += 2) {
                group.add(plate);
            }
            this.groups.add(group);
        }
    }

    @Override
    protected void script() {
        Vec3 start = this.fight.awayFromWall(this.boss.position());
        this.boss.setFlying(true);
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.roar(start, 3.0F, 1.2F);
        this.glide(0.0D, RISES, this.under(start, HOVER), MotionPath.Ease.SMOOTH);
        double turns = RISES + (this.groups.size() - 1) * this.step + SHOWN + this.pause;
        for (int i = 0; i < this.groups.size(); i++) {
            List<Integer> group = this.groups.get(i);
            float note = TUNE[i % TUNE.length];
            double shows = RISES + i * this.step;
            double turn = turns + i * this.beat;
            this.at(shows, () -> {
                for (int plate : group) {
                    this.plates.show(plate, QueenCagePlates.Rune.TURN, this.fight.now(), this.tick(shows + SHOWN));
                }
                this.note(group, note);
            });
            this.at(turn - RELIT, () -> {
                for (int plate : group) {
                    this.plates.show(plate, QueenCagePlates.Rune.TURN, this.fight.now(), this.tick(turn));
                }
            });
            this.at(turn, () -> {
                for (int plate : group) {
                    this.plates.turnAt(plate, this.fight.now());
                }
                this.note(group, note);
            });
        }
        double ends = turns + (this.groups.size() - 1) * this.beat + 1.4D;
        this.at(ends, () -> this.glide(ends, ends + 1.0D, this.fight.ground(start), MotionPath.Ease.SMOOTH));
        this.touchDown(ends + 1.0D);
        this.until(ends + 1.0D + QueenMove.LAND.length() - QueenMove.SLAM);
    }

    private void note(List<Integer> group, float pitch) {
        for (int i = 0; i < Math.min(3, group.size()); i++) {
            this.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), this.plates.middle(group.get(i * group.size() / 3)), 4.0F, Math.min(2.0F, pitch * 0.8F));
        }
    }
}
