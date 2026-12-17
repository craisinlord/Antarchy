package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLeave;
import com.craisinlord.anthology.gravity.GravityApi;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenCageClient {
    private static final double HOLD_REACH = 6.0D;
    private static final double PUSHING = 0.01D;
    private static final double SHOVE = 0.4D;
    private static final int RELEASE_TICKS = 40;
    private static final int CHIME_TICKS = 16;
    private static final QueenCageLeave LEAVE = new QueenCageLeave();
    private static WeakReference<Level> level = new WeakReference<>(null);
    private static List<QueenCageLayout> cages = List.of();
    private static Map<Long, Integer> stages = Map.of();
    @Nullable
    private static QueenCageLayout holding;
    private static int released;

    private QueenCageClient() {
    }

    public static void receive(Level from, List<Integer> entries) {
        if (level.get() != from) {
            letGo();
        }
        List<QueenCageLayout> received = new ArrayList<>(entries.size() / 3);
        Map<Long, Integer> fightStages = new HashMap<>();
        for (int index = 0; index + 2 < entries.size(); index += 3) {
            QueenCageLayout cage = QueenCageLayout.custom(entries.get(index), entries.get(index + 1));
            received.add(cage);
            if (entries.get(index + 2) > 0) {
                fightStages.put(cage.id(), entries.get(index + 2));
            }
        }
        level = new WeakReference<>(from);
        cages = List.copyOf(received);
        stages = Map.copyOf(fightStages);
    }

    public static List<QueenCageLayout> cages(@Nullable Level current) {
        if (current == null || level.get() != current) {
            return List.of();
        }
        return cages;
    }

    @Nullable
    public static QueenCageLayout leaving() {
        return LEAVE.ticks() > 0 ? holding : null;
    }

    public static float leaveProgress(float partialTick) {
        return LEAVE.progress(partialTick);
    }

    private static void letGo() {
        holding = null;
        released = 0;
        LEAVE.reset();
    }

    @Nullable
    private static QueenCageLayout fightAround(Player player) {
        for (QueenCageLayout cage : cages(player.level())) {
            if (stages.containsKey(cage.id()) && cage.inCage(player.getX(), player.getY(), player.getZ())) {
                return cage;
            }
        }
        return null;
    }

    public static void tick() {
        Player player = Minecraft.getInstance().player;
        if (player == null || level.get() != player.level() || player.isSpectator()
                || player.getAbilities().instabuild || !player.isAlive()) {
            letGo();
            return;
        }
        QueenCageLayout inside = fightAround(player);
        if (inside != null) {
            if (holding == null || holding.id() != inside.id()) {
                letGo();
                holding = inside;
            }
            if (released > 0 && --released == 0) {
                LEAVE.reset();
            } else if (released == 0) {
                LEAVE.tick(false);
            }
            return;
        }
        if (holding == null) {
            return;
        }
        Entity mover = player.getRootVehicle();
        Vec3 pos = mover.position();
        Vec3 held = holding.heldInside(pos);
        Vec3 over = pos.subtract(held);
        if (released > 0 || !stages.containsKey(holding.id())
                || over.lengthSqr() > HOLD_REACH * HOLD_REACH || !mover.isLocalInstanceAuthoritative()) {
            letGo();
            return;
        }
        double depth = over.length();
        if (depth < 1.0E-6D) {
            LEAVE.tick(false);
            return;
        }
        Vec3 out = over.scale(1.0D / depth);
        boolean done = LEAVE.tick(depth > PUSHING);
        Vec3 velocity = GravityApi.getWorldVelocity(mover);
        double along = velocity.dot(out);
        if (done) {
            released = RELEASE_TICKS;
            GravityApi.setWorldVelocity(mover, velocity.add(out.scale(Math.max(0.0D, SHOVE - along))));
            player.playSound(BlockSounds.vanilla("block.amethyst_cluster.break"), 1.0F, 1.2F);
            return;
        }
        mover.setPos(held.x, held.y, held.z);
        if (along > 0.0D) {
            GravityApi.setWorldVelocity(mover, velocity.subtract(out.scale(along)));
        }
        if (LEAVE.ticks() % CHIME_TICKS == 1) {
            player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.7F + 0.8F * LEAVE.ticks() / QueenCageLeave.LEAVE_TICKS);
        }
    }
}
