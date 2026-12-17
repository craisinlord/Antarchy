package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import java.util.List;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

final class MarkedPlates extends QueenHeadAttack {
    private static final double LASTS = 9.0D;
    private static final double STANDS_AFTER = 2.8D;
    private static final double MOST_STAND_AFTER = 3.6D;
    private static final int STOPPED_TICKS = 100;
    private static final int SAFE_TILES = 9;
    private static final int SIZE = QueenCageLayout.PLATES;
    private final QueenCagePlates.Rune rune;

    private MarkedPlates(QueenFight fight, LivingEntity target, QueenHead head, QueenCagePlates.Rune rune) {
        super(fight, target, head);
        this.rune = rune;
    }

    static MarkedPlates heavy(QueenFight fight, LivingEntity target, QueenHead head) {
        return new MarkedPlates(fight, target, head, QueenCagePlates.Rune.HEAVY);
    }

    static MarkedPlates slow(QueenFight fight, LivingEntity target, QueenHead head) {
        return new MarkedPlates(fight, target, head, QueenCagePlates.Rune.SLOW);
    }

    static MarkedPlates stopped(QueenFight fight, LivingEntity target, QueenHead head) {
        return new MarkedPlates(fight, target, head, QueenCagePlates.Rune.STOP);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Override
    boolean fits() {
        return super.fits() && this.fight.plates() != null && this.place() >= 0;
    }

    private int place() {
        int under = this.fight.plateUnder(this.target);
        if (under < 0 || this.takes(under)) {
            return under;
        }
        if (this.rune == QueenCagePlates.Rune.SLOW) {
            for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
                if (beside(under, plate) && this.takes(plate)) {
                    return plate;
                }
            }
        }
        return -1;
    }

    private boolean takes(int plate) {
        QueenCagePlates plates = this.fight.plates();
        return plates.free(plate) && (this.rune != QueenCagePlates.Rune.STOP || plate != this.fight.herPlate())
                && !plates.has(plate, this.rune) && plates.accepts(plate, this.rune);
    }

    @Override
    protected void script() {
        QueenCagePlates plates = this.fight.plates();
        int under = this.place();
        this.move(this.rune == QueenCagePlates.Rune.HEAVY ? QueenMove.WRING : QueenMove.SHELL_BLOW, 0.0D);
        long now = this.fight.now();
        if (this.rune == QueenCagePlates.Rune.STOP) {
            boolean most = this.fight.chooser().stopsMost();
            double after = most ? MOST_STAND_AFTER : STANDS_AFTER;
            long stands = this.tick(after);
            List<Integer> area = new ArrayList<>(most ? this.allButSafe(under) : square(under, 2));
            area.removeIf(plate -> !plates.free(plate) || plate == this.fight.herPlate() || !plates.accepts(plate, this.rune));
            for (int plate : area) {
                plates.show(plate, this.rune, now, stands);
            }
            this.sound(SoundEvents.BELL_RESONATE, plates.middle(under), 3.0F, 0.6F);
            this.at(after, () -> {
                for (int plate : area) {
                    if (plates.accepts(plate, this.rune)) {
                        plates.stand(plate, 20, stands + STOPPED_TICKS);
                    }
                }
            });
            this.until(after + 0.1D);
            return;
        }
        for (int plate : this.area(under)) {
            if (!plates.broken(plate)) {
                plates.clear(plate, this.rune);
                plates.show(plate, this.rune, now, this.tick(LASTS));
            }
        }
        this.sound(this.rune == QueenCagePlates.Rune.HEAVY ? SoundEvents.ANVIL_LAND : SoundEvents.AMETHYST_BLOCK_RESONATE, plates.middle(under), 2.0F, 0.5F);
        this.until(QueenMove.SHELL_BLOW.length());
    }

    private List<Integer> area(int under) {
        if (this.boss.stage() <= 1) {
            return square(under, 2);
        }
        return switch (this.fight.random().nextInt(3)) {
            case 0 -> square(under, 2);
            case 1 -> row(under);
            default -> square(under, 3);
        };
    }

    static List<Integer> square(int under, int side) {
        int half = side / 2;
        int fromI = Mth.clamp(under % SIZE - half, 0, SIZE - side);
        int fromK = Mth.clamp(under / SIZE - half, 0, SIZE - side);
        List<Integer> plates = new ArrayList<>(side * side);
        for (int k = fromK; k < fromK + side; k++) {
            for (int i = fromI; i < fromI + side; i++) {
                plates.add(i + k * SIZE);
            }
        }
        return plates;
    }

    static List<Integer> row(int under) {
        List<Integer> plates = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            plates.add(i + under / SIZE * SIZE);
        }
        return plates;
    }

    private List<Integer> allButSafe(int under) {
        QueenCagePlates plates = this.fight.plates();
        ObjectArrayList<Integer> every = new ObjectArrayList<>();
        for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
            if (plate != under && plates.free(plate)) {
                every.add(plate);
            }
        }
        Util.shuffle(every, this.fight.random());
        List<Integer> safe = new ArrayList<>();
        for (LivingEntity foe : this.fight.foes()) {
            int at = this.fight.plateUnder(foe);
            every.stream().filter(plate -> at >= 0 && beside(at, plate)).findFirst().ifPresent(safe::add);
        }
        for (int plate : every) {
            if (safe.size() < SAFE_TILES && !safe.contains(plate)) {
                safe.add(plate);
            }
        }
        every.removeAll(safe);
        every.add(under);
        return every;
    }

    static boolean beside(int from, int plate) {
        return Math.abs(from % SIZE - plate % SIZE) + Math.abs(from / SIZE - plate / SIZE) == 1;
    }
}
