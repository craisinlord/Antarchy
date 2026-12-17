package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

final class DeathPools {
    static final int APPEAR_TICKS = 206;
    static final double RADIUS = 1.7D;
    private static final int FEWEST = 10;
    private static final int SPREAD_OF_COUNT = 21;
    private static final int TRIES = 8;
    private static final double SPREAD = 18.0D;
    private static final double APART = 3.0D;
    private static final double CLEAR_OF_PIECES = 4.0D;
    private static final int BURNS_FROM = 30;
    private static final int BURNS_UNTIL = 510;
    private static final int REPEAT_TICKS = 10;
    private static final double STEP = 1.5D;

    private final List<Vec3> spots = new ArrayList<>();
    private final Map<UUID, Integer> burned = new HashMap<>();
    private int age;

    DeathPools(ServerLevel level, Vec3 center, List<Vec3> pieces, RandomSource random) {
        AntzillaGround ground = new AntzillaGround(level);
        int count = FEWEST + random.nextInt(SPREAD_OF_COUNT);
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < TRIES; attempt++) {
                Vec3 flat = AntzillaFight.off(center, random.nextDouble() * Math.PI * 2.0D, Math.sqrt(random.nextDouble()) * SPREAD);
                if (clear(flat, pieces, CLEAR_OF_PIECES) && clear(flat, this.spots, APART)) {
                    this.spots.add(ground.onGround(flat));
                    break;
                }
            }
        }
        AntzillaEffects effects = new AntzillaEffects(level);
        this.spots.forEach(effects::deathPool);
    }

    private static boolean clear(Vec3 at, List<Vec3> others, double gap) {
        for (Vec3 other : others) {
            if (other.subtract(at).horizontalDistance() < gap) {
                return false;
            }
        }
        return true;
    }

    boolean tick(ServerLevel level) {
        if (++this.age < BURNS_FROM) {
            return true;
        }
        if (this.age > BURNS_UNTIL) {
            return false;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator() && player.onGround()
                    && this.age - this.burned.getOrDefault(player.getUUID(), -REPEAT_TICKS) >= REPEAT_TICKS && this.covers(player.position())) {
                this.burned.put(player.getUUID(), this.age);
                burn(level, player);
            }
        }
        return true;
    }

    private boolean covers(Vec3 feet) {
        for (Vec3 spot : this.spots) {
            if (Math.abs(feet.y - spot.y) < STEP && spot.subtract(feet).horizontalDistance() < RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static void burn(ServerLevel level, ServerPlayer player) {
        AntzillaStrike.Kind acid = AntzillaStrike.Kind.ACID;
        DamageSource source = AntarchyDamageTypes.source(level, acid.type, null);
        float damage = (float) AntarchySettings.antzillaAttackDamage() * acid.damage * AntzillaFight.HIT_SCALE;
        player.hurt(source, BossArmor.soften(level, player, source, damage));
        player.addEffect(new MobEffectInstance(AntarchyObjects.IRRADIATED_EFFECT.get(), acid.irradiates, acid.irradiateLevel));
    }
}
