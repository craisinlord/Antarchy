package com.craisinlord.antarchy.content.entity.king;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;

/** What he does, one step after another. Steps that are added while a step runs come right after that step. */
final class KingScript {
    private final Deque<Step> steps = new ArrayDeque<>();
    private final List<Step> added = new ArrayList<>();
    private boolean running;
    private double clock;

    KingScript(double now) {
        this.clock = now;
    }

    private interface Step {
        boolean over(double now);
    }

    KingScript then(Runnable action) {
        return this.add(now -> {
            action.run();
            return true;
        });
    }

    KingScript hold(double seconds) {
        return this.during(seconds, share -> {
        });
    }

    KingScript during(double seconds, DoubleConsumer everyTick) {
        return this.add(new Step() {
            private double start = Double.NaN;

            @Override
            public boolean over(double now) {
                if (Double.isNaN(this.start)) {
                    this.start = KingScript.this.clock;
                }
                double gone = now - this.start;
                everyTick.accept(seconds <= 0.0D ? 1.0D : Math.min(1.0D, gone / seconds));
                if (gone < seconds - 1.0E-6D) {
                    return false;
                }
                KingScript.this.clock = this.start + seconds;
                return true;
            }
        });
    }

    KingScript until(BooleanSupplier done) {
        return this.add(now -> {
            if (!done.getAsBoolean()) {
                return false;
            }
            this.clock = now;
            return true;
        });
    }

    private KingScript add(Step step) {
        if (this.running) {
            this.added.add(step);
        } else {
            this.steps.addLast(step);
        }
        return this;
    }

    boolean tick(double now) {
        while (!this.steps.isEmpty()) {
            this.running = true;
            boolean over = this.steps.getFirst().over(now);
            this.running = false;
            if (!over) {
                return false;
            }
            this.steps.removeFirst();
            for (int i = this.added.size() - 1; i >= 0; i--) {
                this.steps.addFirst(this.added.get(i));
            }
            this.added.clear();
        }
        return true;
    }
}
