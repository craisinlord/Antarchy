package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity.Behavior;
import com.craisinlord.antarchy.content.entity.royal.RoyalBossEntity.Phase;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class KingElementalAttacks {
    private static final int CHAIN_LIGHTNING_JUMPS = 4;
    private static final double CHAIN_LIGHTNING_JUMP_RANGE = 9.0D;
    private static final int ICE_FREEZE_PER_TICK = 7;
    private static final int ICE_SPIKE_AIM_LOCK_TICKS = 8;
    private static final int STAGGERED_VOLLEY_COOLDOWN_TICKS = 240;
    private static final int STAGGERED_VOLLEY_WINDUP_TICKS = 10;
    private static final int STAGGERED_VOLLEY_INTERVAL_TICKS = 15;
    private static final String STAGGERED_VOLLEY_HIT_WINDOW = "staggered_volley";
    private static final int STAGGERED_VOLLEY_HIT_WINDOW_TICKS = 80;
    private static final double STAGGERED_VOLLEY_MIN_RANGE = 14.0D;
    private static final double STAGGERED_VOLLEY_MAX_RANGE = 48.0D;
    private final KingEntity king;
    private Vec3 iceSpikeAimPoint = Vec3.ZERO;

    KingElementalAttacks(KingEntity king) {
        this.king = king;
    }

    void chainLightning(ServerLevel level, Vec3 origin) {
        Set<UUID> struck = new HashSet<>();
        Vec3 from = origin;
        float damage = this.king.scaleRoyalDamage(AntarchySettings.kingBeamDamage() * 0.6D);
        for (int jump = 0; jump < CHAIN_LIGHTNING_JUMPS; jump++) {
            LivingEntity next = null;
            double bestScore = Double.MAX_VALUE;
            for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(from, from).inflate(CHAIN_LIGHTNING_JUMP_RANGE),
                    e -> e.isAlive() && (e instanceof QueenEntity || !(e instanceof RoyalBossEntity)) && e.getType() != this.king.getType())) {
                if (struck.contains(candidate.getUUID())) {
                    continue;
                }
                double score = candidate.position().distanceToSqr(from) - (isConductive(candidate) ? 16.0D : 0.0D);
                if (score < bestScore) {
                    bestScore = score;
                    next = candidate;
                }
            }
            if (next == null) {
                break;
            }
            struck.add(next.getUUID());
            boolean canHurt = this.king.royalHitWindowOpen(RoyalBossEntity.BEAM_HIT_WINDOW, next);
            if (this.king.isGlimmerEcho()) {
                this.king.sendGlimmerLightning(level, next.getX(), next.getY(), next.getZ());
            } else {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(next.getX(), next.getY(), next.getZ());
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
            if (canHurt && next.hurt(this.king.damageSources().source(DamageTypes.LIGHTNING_BOLT, this.king), damage)) {
                this.king.claimRoyalHitWindow(RoyalBossEntity.BEAM_HIT_WINDOW, next, AntarchySettings.kingBeamDurationTicks());
            }
            from = next.position().add(0.0D, next.getBbHeight() * 0.5D, 0.0D);
            if (isConductive(next)) {
                jump--;
            }
        }
    }

    private static boolean isConductive(LivingEntity entity) {
        for (ItemStack stack : entity.getArmorSlots()) {
            if (stack.getItem() instanceof ArmorItem armor) {
                var material = armor.getMaterial();
                if (material == ArmorMaterials.IRON || material == ArmorMaterials.NETHERITE || material == ArmorMaterials.CHAIN) {
                    return true;
                }
            }
        }
        return false;
    }

    void applyIceFreezePressure(LivingEntity target) {
        int buildup = this.king.iceBuildup.merge(target.getUUID(), ICE_FREEZE_PER_TICK, Integer::sum);
        target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, target.getTicksFrozen() + ICE_FREEZE_PER_TICK * 2));
        if (buildup >= 60) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, true));
            this.king.iceBuildup.put(target.getUUID(), 20);
        }
    }

    private int kingElementalCooldown(int baseTicks) {
        double scale = switch (this.king.phase()) {
            case ONE -> 1.0D;
            case TWO -> 0.88D;
            case THREE -> 0.75D;
        };
        return Math.max(1, Mth.floor(baseTicks * scale));
    }

    private boolean tryStartStaggeredVolley(ServerLevel level, LivingEntity target, double distance) {
        if (this.king.phase() != Phase.THREE
                || distance < STAGGERED_VOLLEY_MIN_RANGE || distance > STAGGERED_VOLLEY_MAX_RANGE
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.LEFT_HEAD)
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.CENTER_HEAD)
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.RIGHT_HEAD)) {
            return false;
        }
        return this.king.beginRoyalAttack("staggered_volley", RoyalAttackLane.HAZARD, STAGGERED_VOLLEY_COOLDOWN_TICKS,
                STAGGERED_VOLLEY_WINDUP_TICKS, STAGGERED_VOLLEY_INTERVAL_TICKS * 2 + 1, 12,
                new RoyalAttackScheduler.Action() {
                    @Override public void onStart() {
                        KingElementalAttacks.this.king.playRoyalSound(AntarchySoundEvents.KING_DECREE_CAST.get(), 0.3F, 1.2F);
                    }
                    @Override public void onActive(int elapsedTicks) {
                        if (!target.isAlive() || target.level() != level || elapsedTicks % STAGGERED_VOLLEY_INTERVAL_TICKS != 0) {
                            return;
                        }
                        KingElementalAttacks.this.fireStaggeredVolleyShot(level, target, switch (elapsedTicks / STAGGERED_VOLLEY_INTERVAL_TICKS) {
                            case 0 -> RoyalHead.Slot.LEFT;
                            case 1 -> RoyalHead.Slot.CENTER;
                            default -> RoyalHead.Slot.RIGHT;
                        });
                    }
                });
    }

    private void fireStaggeredVolleyShot(ServerLevel level, LivingEntity target, RoyalHead.Slot slot) {
        RoyalHead head = this.king.royalHead(slot);
        if (head.readyToAttack() && !this.king.attackScheduler.laneBusy(this.king.headLane(head))) {
            this.king.triggerAnim(slot.controllerName(), "shoot");
        }
        Vec3 origin = this.king.headAnchor(head);
        if (slot == RoyalHead.Slot.CENTER) {
            Vec3 direction = target.getEyePosition().subtract(origin).normalize();
            RoyalBoltEntity bolt = new RoyalBoltEntity(AntarchyObjects.ROYAL_BOLT.get(), level);
            bolt.setOwner(this.king);
            bolt.setElement(RoyalBeamElement.KING_GOLD);
            bolt.setPos(origin.x, origin.y, origin.z);
            bolt.shoot(direction.x, direction.y, direction.z, 1.55F, 1.0F);
            bolt.setRoyalHitWindow(STAGGERED_VOLLEY_HIT_WINDOW, STAGGERED_VOLLEY_HIT_WINDOW_TICKS);
            GlimmerEchoes.markSummon(this.king, bolt);
            level.addFreshEntity(bolt);
            this.king.playRoyalSound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), 1.15F);
            return;
        }
        RoyalBeamElement element = slot == RoyalHead.Slot.LEFT ? RoyalBeamElement.FIRE : RoyalBeamElement.ICE;
        Vec3 direction = RoyalElementalProjectileEntity.aimDirection(origin, target, element);
        RoyalElementalProjectileEntity projectile = RoyalElementalProjectileEntity.create(level, this.king, element, origin, direction);
        projectile.setRoyalHitWindow(STAGGERED_VOLLEY_HIT_WINDOW, STAGGERED_VOLLEY_HIT_WINDOW_TICKS);
        level.addFreshEntity(projectile);
        this.king.playRoyalSound(slot == RoyalHead.Slot.LEFT
                ? AntarchySoundEvents.KING_FIREBALL_SHOOT.get() : AntarchySoundEvents.KING_BEAM_SHOOT.get(), 0.6F);
    }

    void tickKingElementalProjectiles(ServerLevel level, LivingEntity target) {
        double distance = this.king.distanceTo(target);
        if (this.tryStartStaggeredVolley(level, target, distance)) {
            return;
        }
        String[] candidates = {"fireball", "iceball", "ice_spikes"};
        String selected = this.king.attackScheduler.chooseWeighted(candidates, id -> {
            boolean ready = switch (id) {
                case "fireball" -> distance >= 14.0D && distance <= 48.0D && this.king.fireballCooldownTicks <= 0
                        && this.king.royalHead(RoyalHead.Slot.LEFT).readyToAttack();
                case "iceball" -> distance >= 10.0D && distance <= 42.0D && this.king.iceballCooldownTicks <= 0
                        && this.king.royalHead(RoyalHead.Slot.RIGHT).readyToAttack();
                default -> distance <= 36.0D && this.king.iceSpikeCooldownTicks <= 0
                        && this.king.royalHead(RoyalHead.Slot.RIGHT).readyToAttack();
            };
            if (!ready) {
                return 0;
            }
            return switch (id) {
                case "fireball" -> this.king.behaviorScore(Behavior.KEEPING_FAR) + 4;
                case "iceball" -> this.king.behaviorScore(Behavior.RETREATING) + 4;
                default -> this.king.behaviorScore(Behavior.HUGGING) + 3;
            };
        }, this.king.getRandom());
        if (selected == null) {
            return;
        }
        if ("fireball".equals(selected)) {
            if (!this.king.beginRoyalAttack("fireball", RoyalAttackLane.LEFT_HEAD,
                    this.kingElementalCooldown(AntarchySettings.kingFireballCooldownTicks()), 14, 1, 5,
                    new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            KingElementalAttacks.this.king.triggerAnim(RoyalHead.Slot.LEFT.controllerName(), "shoot");
                        }
                        @Override public void onActive(int elapsedTicks) {
                            Vec3 origin = KingElementalAttacks.this.king.headAnchor(KingElementalAttacks.this.king.royalHead(RoyalHead.Slot.LEFT));
                            Vec3 direction = RoyalElementalProjectileEntity.aimDirection(
                                    origin, target, RoyalBeamElement.FIRE);
                            RoyalElementalProjectileEntity fireball = RoyalElementalProjectileEntity.create(level, KingElementalAttacks.this.king,
                                    RoyalBeamElement.FIRE, origin, direction);
                            level.addFreshEntity(fireball);
                            if (KingElementalAttacks.this.king.getRandom().nextInt(5) == 0) {
                                KingElementalAttacks.this.king.playRoyalSound(AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), 0.18F, 0.9F);
                            }
                        }
                    })) return;
            this.king.fireballCooldownTicks = this.king.scaledRoyalCooldown(this.kingElementalCooldown(AntarchySettings.kingFireballCooldownTicks()));
        } else if ("iceball".equals(selected)) {
            if (!this.king.beginRoyalAttack("iceball", RoyalAttackLane.RIGHT_HEAD,
                    this.kingElementalCooldown(AntarchySettings.kingIceballCooldownTicks()), 16, 1, 5,
                    new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            KingElementalAttacks.this.king.triggerAnim(RoyalHead.Slot.RIGHT.controllerName(), "shoot");
                        }
                        @Override public void onActive(int elapsedTicks) {
                            Vec3 origin = KingElementalAttacks.this.king.headAnchor(KingElementalAttacks.this.king.royalHead(RoyalHead.Slot.RIGHT));
                            Vec3 direction = RoyalElementalProjectileEntity.aimDirection(
                                    origin, target, RoyalBeamElement.ICE);
                            RoyalElementalProjectileEntity iceball = RoyalElementalProjectileEntity.create(level, KingElementalAttacks.this.king,
                                    RoyalBeamElement.ICE, origin, direction);
                            level.addFreshEntity(iceball);
                            KingElementalAttacks.this.king.playRoyalSound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), 1.2F);
                        }
                    })) return;
            this.king.iceballCooldownTicks = this.king.scaledRoyalCooldown(this.kingElementalCooldown(AntarchySettings.kingIceballCooldownTicks()));
        } else {
            if (!this.king.beginRoyalAttack("ice_spikes", RoyalAttackLane.RIGHT_HEAD,
                    this.kingElementalCooldown(AntarchySettings.kingIceSpikeCooldownTicks()), 20, 1, 5,
                    new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            KingElementalAttacks.this.iceSpikeAimPoint = target.position();
                            KingElementalAttacks.this.king.triggerAnim(RoyalHead.Slot.RIGHT.controllerName(), "shoot");
                        }
                        @Override public void onWindup(int elapsedTicks, int remainingTicks) {
                            if (remainingTicks > ICE_SPIKE_AIM_LOCK_TICKS && target.isAlive() && target.level() == level) {
                                KingElementalAttacks.this.iceSpikeAimPoint = target.position();
                            }
                            if (elapsedTicks % 2 == 0) {
                                KingElementalAttacks.this.sendIceSpikeMarkers(level);
                            }
                        }
                        @Override public void onActive(int elapsedTicks) {
                            KingElementalAttacks.this.raiseIceSpikes(level);
                            KingElementalAttacks.this.king.playRoyalSound(AntarchySoundEvents.KING_ICE_SPIKES.get(), 0.28F, 0.8F);
                        }
                    })) return;
            this.king.iceSpikeCooldownTicks = this.king.scaledRoyalCooldown(this.kingElementalCooldown(AntarchySettings.kingIceSpikeCooldownTicks()));
        }
    }

    private List<Vec3> iceSpikePoints() {
        Vec3 start = this.king.position();
        Vec3 end = this.iceSpikeAimPoint;
        List<Vec3> points = new ArrayList<>();
        Vec3 line = end.subtract(start).multiply(1.0D, 0.0D, 1.0D);
        double reach = line.length();
        if (reach < 6.0D) {
            for (int index = 0; index < 8; index++) {
                double angle = Mth.TWO_PI * index / 8.0D;
                double x = end.x + Math.cos(angle) * 2.5D;
                double z = end.z + Math.sin(angle) * 2.5D;
                points.add(new Vec3(x, this.king.groundYBelow(x, z, end.y + 1.0D) + 0.1D, z));
            }
            return points;
        }
        line = line.scale(1.0D / reach);
        Vec3 side = new Vec3(-line.z, 0.0D, line.x);
        double firstDistance = Math.max(4.0D, reach - 16.0D);
        for (int i = 0; i < 5; i++) {
            Vec3 center = start.add(line.scale(firstDistance + i * 4.0D));
            double[] offsets = i % 2 == 1 ? new double[]{-2.0D, 0.0D, 2.0D} : new double[]{0.0D};
            for (double offset : offsets) {
                Vec3 point = center.add(side.scale(offset));
                points.add(new Vec3(point.x, this.king.groundYBelow(point.x, point.z, end.y + 1.0D) + 0.1D, point.z));
            }
        }
        return points;
    }

    private void sendIceSpikeMarkers(ServerLevel level) {
        for (Vec3 point : this.iceSpikePoints()) {
            level.sendParticles(this.king.royalParticle(ParticleTypes.SNOWFLAKE), point.x, point.y + 0.2D, point.z,
                    2, 0.5D, 0.05D, 0.5D, 0.0D);
        }
    }

    private void raiseIceSpikes(ServerLevel level) {
        for (Vec3 point : this.iceSpikePoints()) {
            level.addFreshEntity(RoyalIceSpikeEntity.create(level, point, this.king));
        }
    }
}
