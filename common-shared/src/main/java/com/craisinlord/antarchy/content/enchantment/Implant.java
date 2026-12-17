package com.craisinlord.antarchy.content.enchantment;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.brood.BroodVfx;
import com.craisinlord.antarchy.content.entity.CrawlingBlightEntity;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class Implant {
    private static final int INCUBATION = 10 * 20;
    private static final int BROOD_LIMIT = 3;
    private static final double FLYING_HEIGHT = 3.0D;
    private static final Map<LivingEntity, Egg> EGGS = new WeakHashMap<>();

    private Implant() {
    }

    public static void plant(Entity shooter, LivingEntity host) {
        if (!(shooter instanceof Player player) || !(host instanceof Mob)
                || !(host.level() instanceof ServerLevel world) || ImplantBond.isHatchling(host)) {
            return;
        }
        Egg current = EGGS.get(host);
        if (current != null && current.hatched) {
            return;
        }
        EGGS.put(host, new Egg(player.getUUID(), world.getGameTime() + INCUBATION));
        if (host.isDeadOrDying()) {
            hostDied(host);
        }
    }

    public static void hostDied(LivingEntity host) {
        if (!host.isDeadOrDying() || !(host.level() instanceof ServerLevel world)) {
            return;
        }
        Egg egg = EGGS.get(host);
        if (egg == null || egg.hatched || world.getGameTime() > egg.expires) {
            return;
        }
        egg.hatched = true;
        if (world.getDifficulty() != Difficulty.PEACEFUL && brood(world, egg.owner) < BROOD_LIMIT) {
            hatch(world, host, egg.owner);
        }
    }

    private static int brood(ServerLevel world, UUID owner) {
        return world.getEntities(EntityTypeTest.forClass(Mob.class), mob -> mob.isAlive()
                && mob instanceof ImplantHatched hatched && hatched.implantBond() != null
                && hatched.implantBond().ownedBy(owner)).size();
    }

    private static void hatch(ServerLevel world, LivingEntity host, UUID owner) {
        Mob hatchling = airborne(world, host)
                ? new SkulkingFrightEntity(AntarchyObjects.SKULKING_FRIGHT.get(), world)
                : new CrawlingBlightEntity(AntarchyObjects.CRAWLING_BLIGHT.get(), world);
        hatchling.setPos(host.getX(), host.getY(), host.getZ());
        hatchling.setYRot(host.getYRot());
        ((ImplantHatched) hatchling).hatch(new ImplantBond(owner));
        world.addFreshEntity(hatchling);
        BroodVfx.hatch(world, host.getBoundingBox().getCenter());
        world.playSound(null, host.getX(), host.getY(), host.getZ(), AntarchySoundEvents.BROOD_WOMB_RUPTURE.get(),
                SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    private static boolean airborne(ServerLevel world, LivingEntity host) {
        if (host.onGround() || host.isInWater()) {
            return false;
        }
        var below = GravityRotationUtil.vecPlayerToWorld(0.0D, -FLYING_HEIGHT, 0.0D, GravityApi.getGravityDirection(host));
        return world.noCollision(host, host.getBoundingBox().expandTowards(below));
    }

    private static final class Egg {
        private final UUID owner;
        private final long expires;
        private boolean hatched;

        private Egg(UUID owner, long expires) {
            this.owner = owner;
            this.expires = expires;
        }
    }
}
