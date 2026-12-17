package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.ant.BaseAntEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntColony {
    private static final int REPATH = 10;
    private static final double LOST = 20.0D;
    private static final double CLOSE = 3.5D;
    private static final double WALK = 1.35D;
    private static final double RUN = 2.3D;
    private static final int REJOIN_TICKS = 20;
    private static final int RESPAWN_TICKS = 30 * 20;
    private static final int FULL_SET_RESPAWN_TICKS = 10 * 20;

    private final List<Slot> slots = new ArrayList<>();
    private int ticks;

    static final class Slot {
        @Nullable
        BaseAntEntity ant;
        int waiting;
        final int index;

        Slot(int index) {
            this.index = index;
        }
    }

    void upkeep(ServerPlayer wearer, int wanted, boolean fullSet) {
        this.ticks++;
        while (this.slots.size() < wanted) {
            this.slots.add(new Slot(this.slots.size()));
        }
        while (this.slots.size() > wanted) {
            Slot gone = this.slots.remove(this.slots.size() - 1);
            dismiss(gone.ant);
        }
        for (Slot slot : this.slots) {
            if (slot.ant != null && (slot.ant.isRemoved() || !slot.ant.isAlive())) {
                boolean killed = slot.ant.getRemovalReason() == Entity.RemovalReason.KILLED || !slot.ant.isAlive();
                slot.ant = null;
                slot.waiting = killed ? (fullSet ? FULL_SET_RESPAWN_TICKS : RESPAWN_TICKS) : REJOIN_TICKS;
            }
            if (slot.ant == null && --slot.waiting <= 0) {
                slot.ant = hatch(wearer, slot.index);
            }
        }
    }

    @Nullable
    private static BaseAntEntity hatch(ServerPlayer wearer, int index) {
        ServerLevel level = (ServerLevel) wearer.level();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Antarchy.id(kind(wearer.getRandom()))).orElseThrow();
        if (!(type.create(level, EntitySpawnReason.MOB_SUMMONED) instanceof BaseAntEntity ant)) {
            return null;
        }
        ant.pledge(wearer.getUUID());
        Vec3 at = wearer.position().add(ring(index, 1.5D));
        ant.teleportTo(at.x, wearer.getY(), at.z);
        ant.finalizeSpawn(level, level.getCurrentDifficultyAt(ant.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
        ant.setPersistenceRequired();
        level.addFreshEntity(ant);
        level.sendParticles(ParticleTypes.POOF, ant.getX(), ant.getY() + 0.2D, ant.getZ(), 4, 0.2D, 0.1D, 0.2D, 0.01D);
        return ant;
    }

    private static String kind(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 35 ? "brown_ant" : roll < 65 ? "red_ant" : roll < 88 ? "termite" : "rainbow_ant";
    }

    void dismissAll() {
        this.slots.forEach(slot -> dismiss(slot.ant));
        this.slots.clear();
    }

    private static void dismiss(@Nullable BaseAntEntity ant) {
        if (ant != null && !ant.isRemoved()) {
            if (ant.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.POOF, ant.getX(), ant.getY() + 0.2D, ant.getZ(), 3, 0.2D, 0.1D, 0.2D, 0.01D);
            }
            ant.colonyCarry(ItemStack.EMPTY);
            ant.discard();
        }
    }

    List<BaseAntEntity> ants() {
        List<BaseAntEntity> ants = new ArrayList<>(this.slots.size());
        for (Slot slot : this.slots) {
            if (slot.ant != null && slot.ant.isAlive()) {
                ants.add(slot.ant);
            }
        }
        return ants;
    }

    void forEach(Consumer<BaseAntEntity> action) {
        this.ants().forEach(action);
    }

    void follow(ServerPlayer wearer, boolean running) {
        for (Slot slot : this.slots) {
            BaseAntEntity ant = slot.ant;
            if (ant == null || !ant.isAlive()) {
                continue;
            }
            if (ant.tucked()) {
                release(ant);
                rejoin(ant, wearer, slot.index);
                continue;
            }
            release(ant);
            if (ant.distanceTo(wearer) > LOST) {
                rejoin(ant, wearer, slot.index);
                continue;
            }
            double radius = running ? 1.2D + (slot.index % 3) * 0.6D : 1.4D + (slot.index % 3) * 0.7D;
            Vec3 spot = wearer.position().add(ring(slot.index, radius));
            if (running) {
                spot = spot.add(wearer.getDeltaMovement().multiply(6.0D, 0.0D, 6.0D));
            }
            double away = ant.position().distanceTo(spot);
            if (this.due(slot) && away > (running ? 0.8D : CLOSE)) {
                ant.getNavigation().moveTo(spot.x, spot.y, spot.z, running ? RUN : WALK);
            }
        }
    }

    void tuckUnder(ServerPlayer wearer) {
        for (Slot slot : this.slots) {
            BaseAntEntity ant = slot.ant;
            if (ant != null && ant.isAlive() && (!ant.tucked() || this.due(slot))) {
                ant.tuck(true);
                ant.teleportTo(wearer.getX(), wearer.getY(), wearer.getZ());
            }
        }
    }

    void surface(ServerPlayer wearer) {
        for (Slot slot : this.slots) {
            if (slot.ant != null && slot.ant.tucked()) {
                release(slot.ant);
                rejoin(slot.ant, wearer, slot.index);
            }
        }
    }

    int goTo(Vec3 spot, double near, boolean running) {
        int there = 0;
        for (Slot slot : this.slots) {
            BaseAntEntity ant = slot.ant;
            if (ant == null || !ant.isAlive()) {
                continue;
            }
            release(ant);
            Vec3 mine = spot.add(ring(slot.index, 0.6D + (slot.index % 3) * 0.4D));
            if (ant.position().distanceTo(spot) <= near) {
                there++;
            } else if (this.due(slot)) {
                ant.getNavigation().moveTo(mine.x, mine.y, mine.z, running ? RUN : WALK);
            }
        }
        return there;
    }

    private static void rejoin(BaseAntEntity ant, ServerPlayer wearer, int index) {
        Vec3 at = wearer.position().add(ring(index, 1.5D));
        ant.getNavigation().stop();
        ant.teleportTo(at.x, wearer.getY(), at.z);
        ant.resetFallDistance();
    }

    static void release(BaseAntEntity ant) {
        if (ant.tucked()) {
            ant.tuck(false);
        }
        if (ant.isNoGravity()) {
            ant.setNoGravity(false);
        }
    }

    private boolean due(Slot slot) {
        return (this.ticks + slot.index) % REPATH == 0;
    }

    int size() {
        return this.slots.size();
    }

    static Vec3 ring(int index, double radius) {
        float angle = index * 2.3999632F;
        return new Vec3(Mth.cos(angle) * radius, 0.0D, Mth.sin(angle) * radius);
    }
}
