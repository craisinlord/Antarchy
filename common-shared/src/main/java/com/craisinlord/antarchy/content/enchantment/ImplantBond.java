package com.craisinlord.antarchy.content.enchantment;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class ImplantBond {
    private static final String TAG = "antarchy_implant_hatchling";
    private static final int LIFETIME = 20 * 20;

    private final UUID owner;
    private int age;

    public ImplantBond(UUID owner) {
        this.owner = owner;
    }

    public boolean ownedBy(UUID player) {
        return this.owner.equals(player);
    }

    public boolean mayAttack(Mob hatchling, LivingEntity target) {
        if (target == hatchling || target instanceof Player || !target.canBeSeenAsEnemy() || isHatchling(target)) {
            return false;
        }
        if (target instanceof OwnableEntity pet && pet.getOwner() != null) {
            return false;
        }
        LivingEntity prey = target instanceof Mob mob ? mob.getTarget() : null;
        if (prey != null && (prey == hatchling || this.ownedBy(prey.getUUID()))) {
            return true;
        }
        return target instanceof Enemy && !(target instanceof NeutralMob);
    }

    public static void begin(Mob hatchling) {
        hatchling.addTag(TAG);
        HatchlingGrowth.begin(hatchling);
    }

    public static void tick(Mob hatchling, ImplantBond bond) {
        if (!(hatchling.level() instanceof ServerLevel level)) {
            return;
        }
        if (bond == null) {
            if (hatchling.tickCount <= 1 && hatchling.removeTag(TAG)) {
                hatchling.discard();
            }
            return;
        }
        if (!hatchling.isAlive()) {
            return;
        }
        bond.age++;
        HatchlingGrowth.tick(hatchling, bond.age);
        if (bond.age >= LIFETIME) {
            hatchling.setHealth(0.0F);
            hatchling.die(hatchling.damageSources().generic());
            return;
        }
        Player player = bond.age % 10 == 0 ? level.getPlayerByUUID(bond.owner) : null;
        if (player != null) {
            LivingEntity wanted = player.getLastHurtMob();
            if (wanted != null && wanted.isAlive() && wanted.distanceToSqr(hatchling) < 256.0D && bond.mayAttack(hatchling, wanted)) {
                hatchling.setTarget(wanted);
            }
        }
    }

    public static boolean isHatchling(LivingEntity entity) {
        return entity instanceof ImplantHatched hatched && hatched.implantBond() != null;
    }
}
