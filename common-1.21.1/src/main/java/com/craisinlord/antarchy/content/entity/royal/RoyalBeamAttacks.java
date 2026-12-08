package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.royal.RoyalBossEntity.Phase;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import com.craisinlord.anthology.beam.BeamController;
import com.craisinlord.anthology.beam.BeamSettings;
import com.craisinlord.anthology.beam.BeamTerrainMode;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RoyalBeamAttacks {
    private static final int RECOVERY_AFTER_BEAM_TICKS = 30;
    private final RoyalBossEntity boss;
    private final int[] beamLoopSoundTicks = new int[3];
    private int beamVolleyLimit;
    private int nextBeamHeadIndex;
    @Nullable
    private Phase beamVolleyPhase;

    RoyalBeamAttacks(RoyalBossEntity boss) {
        this.boss = boss;
    }

    void tickRoyalBeam(LivingEntity primaryTarget, boolean allowScheduling) {
        Phase phase = this.boss.phase();
        int activeBeams = 0;
        for (RoyalHead head : this.boss.heads) {
            if (head.beamActive()) {
                activeBeams++;
            }
        }
        if (activeBeams == 0 || this.beamVolleyPhase != phase) {
            this.beamVolleyPhase = phase;
            this.beamVolleyLimit = Math.max(1, this.boss.selectBeamVolleyLimit(phase));
        }
        for (RoyalHead head : this.boss.heads) {
            int index = head.slot().ordinal();
            BeamController controller = this.boss.beamControllers[index];
            if (controller.isFiring()) {
                LivingEntity beamTarget = head.target(this.boss.level());
                if (!head.shooting() || beamTarget == null || !beamTarget.isAlive()
                        || this.boss.distanceTo(beamTarget) < this.boss.royalBeamMinimumRange()) {
                    this.stopRoyalBeam(head);
                    continue;
                }
                if (this.beamLoopSoundTicks[index]-- <= 0) {
                    this.beamLoopSoundTicks[index] = 20;
                    this.boss.playRoyalSound(this.boss.royalBeamLoopSound(), 1.0F);
                }
                boolean glimmerPierce = this.boss.isGlimmerEcho();
                Vec3 anchor = this.boss.beamAnchor(head);
                BeamSettings settings = this.boss.royalBeamSettings();
                controller.tick(
                        anchor,
                        this.boss.beamDirection(head),
                        beamTarget,
                        withoutBeamDamage(settings),
                        glimmerPierce ? BeamTerrainMode.NONE : this.boss.royalBeamTerrainMode(head),
                        end -> this.boss.setRoyalBeamEndPosition(head.slot(), end),
                        this.boss.royalBeamUsesTrackedAim());
                Vec3 beamEnd = controller.beamEndPosition();
                if (beamEnd != null) {
                    this.hurtAlongRoyalBeam(anchor, beamEnd, settings);
                }
                if (glimmerPierce && beamEnd != null) {
                    Vec3 piercedEnd = this.glimmerPiercedBeamEnd(controller, anchor, beamEnd, beamTarget, settings);
                    if (piercedEnd != beamEnd) {
                        this.hurtAlongGlimmerPierce(anchor, beamEnd, piercedEnd, settings);
                        this.boss.setRoyalBeamEndPosition(head.slot(), piercedEnd);
                        beamEnd = piercedEnd;
                    }
                }
                if (beamEnd != null) {
                    this.boss.tickRoyalBeamEffects(head, this.boss.beamAnchor(head), beamEnd);
                }
                if (!controller.isFiring()) {
                    this.stopRoyalBeam(head);
                }
                continue;
            }
        }
        if (!allowScheduling || this.boss.recoveryWindowTicks > 0 || this.boss.beamVolleyGapTicks > 0) {
            return;
        }
        boolean volleyStarted = false;
        int firstHead = this.nextBeamHeadIndex;
        for (int offset = 0; offset < this.boss.heads.length; offset++) {
            RoyalHead head = this.boss.heads[(firstHead + offset) % this.boss.heads.length];
            int index = head.slot().ordinal();
            if (activeBeams >= this.beamVolleyLimit) {
                continue;
            }
            LivingEntity target = head.target(this.boss.level());
            if (!head.readyToAttack() || this.boss.attackScheduler.laneBusy(this.boss.headLane(head))
                    || target == null || !this.boss.canAttack(target)
                    || this.boss.distanceTo(target) < this.boss.royalBeamMinimumRange()
                    || this.boss.headWithinBiteReach(head, target)
                    || !this.boss.targetInBeamLine(head, target)) {
                continue;
            }
            BeamSettings beamSettings = this.boss.royalBeamSettings();
            int duration = Math.max(1, beamSettings.durationTicks());
            int cooldown = Math.max(1, Mth.floor(beamSettings.cooldownTicks() * phase.cooldownScale()));
            int windup = Math.max(0, AntarchySettings.queenBeamWindupTicks());
            if (this.boss instanceof KingEntity) {
                windup = Math.max(0, AntarchySettings.kingBeamWindupTicks());
            }
            LivingEntity committedTarget = target;
            if (!this.boss.beginRoyalAttack("beam_" + head.slot().name(), this.boss.headLane(head), cooldown,
                    windup, duration, 8, new RoyalAttackScheduler.Action() {
                        @Override
                        public void onStart() {
                            head.startShoot();
                            RoyalBeamAttacks.this.boss.triggerAnim(head.slot().controllerName(), "shoot");
                        }

                        @Override
                        public void onActive(int elapsedTicks) {
                            if (elapsedTicks != 0 || RoyalBeamAttacks.this.boss.beamControllers[index].isFiring()) {
                                return;
                            }
                            RoyalBeamAttacks.this.boss.beamControllers[index].start(
                                    RoyalBeamAttacks.this.boss.beamAnchor(head), committedTarget.getEyePosition(), duration);
                            RoyalBeamAttacks.this.boss.getEntityData().set(RoyalBossEntity.BEAM_ELEMENT[index], RoyalBeamAttacks.this.boss.royalBeamElement(head).ordinal());
                            RoyalBeamAttacks.this.boss.getEntityData().set(RoyalBossEntity.BEAM_ACTIVE[index], true);
                            RoyalBeamAttacks.this.beamLoopSoundTicks[index] = 20;
                            RoyalBeamAttacks.this.boss.playRoyalSound(RoyalBeamAttacks.this.boss.royalBeamStartSound(head),
                                    RoyalBeamAttacks.this.boss.royalBeamStartSoundVolume(head), 1.0F);
                            RoyalBeamAttacks.this.boss.playRoyalSound(RoyalBeamAttacks.this.boss.royalBeamShootSound(), 1.0F);
                        }

                        @Override
                        public void onComplete() {
                            RoyalBeamAttacks.this.stopRoyalBeam(head);
                            RoyalBeamAttacks.this.boss.startRoyalRecovery(RECOVERY_AFTER_BEAM_TICKS);
                        }
                    })) {
                continue;
            }
            head.setBeamActive(true);
            activeBeams++;
            this.nextBeamHeadIndex = (index + 1) % this.boss.heads.length;
            if (!volleyStarted) {
                volleyStarted = true;
                int gap = this.boss.royalBeamVolleyGapTicks();
                if (gap > 0) {
                    // Shared across heads: the gap only starts counting once this volley has fired.
                    this.boss.beamVolleyGapTicks = windup + duration + RECOVERY_AFTER_BEAM_TICKS
                            + Math.max(1, Mth.floor(gap * phase.cooldownScale()));
                }
            }
        }
    }

    private Vec3 glimmerPiercedBeamEnd(BeamController controller, Vec3 anchor, Vec3 clipEnd,
                                       LivingEntity target, BeamSettings settings) {
        Vec3 toEnd = clipEnd.subtract(anchor);
        double clipLength = toEnd.length();
        if (clipLength < 1.0E-4D) {
            return clipEnd;
        }
        Vec3 direction = toEnd.scale(1.0D / clipLength);
        BlockPos blockedPos = BlockPos.containing(clipEnd.add(direction.scale(0.05D)));
        if (this.boss.level().getBlockState(blockedPos).getCollisionShape(this.boss.level(), blockedPos).isEmpty()) {
            return clipEnd;
        }
        double committed = Math.min(settings.range(), Math.max(settings.pathStep(),
                target.getEyePosition().subtract(anchor).dot(direction)));
        int age = settings.durationTicks() - controller.beamTicks();
        double progress = Mth.clamp(age / (double) settings.travelTicks(), 0.0D, 1.0D);
        double piercedLength = Math.max(settings.pathStep(), committed * progress);
        if (piercedLength <= clipLength + 0.05D) {
            return clipEnd;
        }
        return anchor.add(direction.scale(piercedLength));
    }

    private static BeamSettings withoutBeamDamage(BeamSettings settings) {
        return new BeamSettings(settings.range(), settings.targetTracking(), settings.pathStep(), settings.durationTicks(),
                settings.travelTicks(), settings.cooldownTicks(), settings.pathDamageRadius(), settings.impactDamageRadius(),
                0.0F, settings.knockback(), settings.terrainIntervalTicks(), settings.maxTerrainDistance(),
                settings.pathTerrainRadius(), settings.impactTerrainRadius(), settings.maxTerrainMutationsPerTick(),
                settings.terrainMutationChance(), settings.terrainDropChance(), settings.maxTerrainResistance(),
                settings.terrainEnabled(), settings.requireLineOfSightForDamage());
    }

    private void hurtAlongRoyalBeam(Vec3 anchor, Vec3 end, BeamSettings settings) {
        if (this.boss.level().isClientSide) {
            return;
        }
        float damage = this.boss.scaleBeamDamage(settings.damage());
        DamageSource source = this.boss.damageSources().mobAttack(this.boss);
        Set<Integer> damaged = new HashSet<>();
        boolean lineOfSight = settings.requireLineOfSightForDamage();
        Vec3 delta = end.subtract(anchor);
        double distance = delta.length();
        if (distance > 1.0E-4D) {
            Vec3 direction = delta.scale(1.0D / distance);
            double reach = Math.min(distance, settings.range());
            for (double walked = settings.pathStep(); walked < reach; walked += settings.pathStep()) {
                this.hurtRoyalBeamAround(anchor.add(direction.scale(walked)), settings.pathDamageRadius(),
                        damage, settings.knockback(), source, damaged, lineOfSight, settings.durationTicks());
            }
        }
        this.hurtRoyalBeamAround(end, settings.impactDamageRadius(), damage, settings.knockback(), source, damaged,
                lineOfSight, settings.durationTicks());
    }

    private void hurtAlongGlimmerPierce(Vec3 anchor, Vec3 clipEnd, Vec3 piercedEnd, BeamSettings settings) {
        Vec3 direction = piercedEnd.subtract(anchor).normalize();
        double start = anchor.distanceTo(clipEnd);
        double length = anchor.distanceTo(piercedEnd);
        float damage = this.boss.scaleBeamDamage(settings.damage());
        DamageSource source = this.boss.damageSources().mobAttack(this.boss);
        Set<Integer> damaged = new HashSet<>();
        for (double walked = start; walked < length; walked += settings.pathStep()) {
            this.hurtRoyalBeamAround(anchor.add(direction.scale(walked)), settings.pathDamageRadius(),
                    damage, settings.knockback(), source, damaged, false, settings.durationTicks());
        }
        this.hurtRoyalBeamAround(piercedEnd, settings.impactDamageRadius(), damage, settings.knockback(), source, damaged,
                false, settings.durationTicks());
    }

    private void hurtRoyalBeamAround(Vec3 center, float radius, float damage, float knockback,
                                     DamageSource source, Set<Integer> damaged, boolean requireLineOfSight,
                                     int hitWindowTicks) {
        if (radius <= 0.0F || damage <= 0.0F) {
            return;
        }
        for (LivingEntity living : this.boss.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), EntitySelector.NO_CREATIVE_OR_SPECTATOR)) {
            if (damaged.contains(living.getId()) || living == this.boss || this.boss.isAlliedTo(living)
                    || living.getType() == this.boss.getType() || !this.boss.canBeamDamage(living)
                    || !this.boss.royalHitWindowOpen(RoyalBossEntity.BEAM_HIT_WINDOW, living)) {
                continue;
            }
            AABB box = living.getBoundingBox();
            Vec3 nearest = new Vec3(Mth.clamp(center.x, box.minX, box.maxX), Mth.clamp(center.y, box.minY, box.maxY),
                    Mth.clamp(center.z, box.minZ, box.maxZ));
            if (nearest.distanceToSqr(center) > radius * radius) {
                continue;
            }
            if (requireLineOfSight && nearest.distanceToSqr(center) >= 1.0E-6D
                    && this.boss.level().clip(new ClipContext(center, nearest.lerp(box.getCenter(), 0.05D),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss)).getType() != HitResult.Type.MISS) {
                continue;
            }
            if (!living.hurt(source, damage)) {
                continue;
            }
            damaged.add(living.getId());
            this.boss.claimRoyalHitWindow(RoyalBossEntity.BEAM_HIT_WINDOW, living, hitWindowTicks);
            double strength = knockback * Math.max(0.0D, 1.0D - living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (strength > 0.0D) {
                Vec3 push = living.position().subtract(this.boss.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(strength);
                Vec3 movement = living.getDeltaMovement();
                living.setDeltaMovement(movement.x * 0.5D + push.x, Math.min(0.4D, movement.y * 0.5D + strength),
                        movement.z * 0.5D + push.z);
                living.hasImpulse = true;
            }
        }
    }

    void stopRoyalBeam(RoyalHead head) {
        int index = head.slot().ordinal();
        head.setBeamActive(false);
        head.stopShoot();
        this.boss.beamControllers[index].stop();
        this.boss.getEntityData().set(RoyalBossEntity.BEAM_ACTIVE[index], false);
        this.boss.getEntityData().set(RoyalBossEntity.BEAM_ELEMENT[index], RoyalBeamElement.GENERIC.ordinal());
        this.boss.playRoyalSound(this.boss.royalBeamEndSound(), 1.0F);
        this.boss.setRoyalBeamEndPosition(head.slot(), null);
    }
}
