package com.craisinlord.antarchy.content.block.entity;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;

public record StatuePose(
        float headYaw,
        float pitch,
        float walkPosition,
        float walkSpeed,
        float attackAnim,
        int tick,
        String entityPose,
        float width,
        float height
) {
    public static final StatuePose DEFAULT = new StatuePose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, Pose.STANDING.name(), 0.6F, 1.0F);

    private static final String HEAD_YAW = "HeadYaw";
    private static final String PITCH = "Pitch";
    private static final String WALK_POSITION = "WalkPosition";
    private static final String WALK_SPEED = "WalkSpeed";
    private static final String ATTACK_ANIM = "AttackAnim";
    private static final String TICK = "Tick";
    private static final String ENTITY_POSE = "EntityPose";
    private static final String WIDTH = "Width";
    private static final String HEIGHT = "Height";

    public static StatuePose capture(LivingEntity entity) {
        Pose pose = entity.getPose() == Pose.DYING ? Pose.STANDING : entity.getPose();
        return new StatuePose(
                Mth.wrapDegrees(entity.yHeadRot - entity.yBodyRot),
                entity.getXRot(),
                entity.walkAnimation.position(),
                entity.walkAnimation.speed(),
                entity.attackAnim,
                entity.tickCount,
                pose.name(),
                entity.getBbWidth(),
                entity.getBbHeight()
        );
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat(HEAD_YAW, this.headYaw);
        tag.putFloat(PITCH, this.pitch);
        tag.putFloat(WALK_POSITION, this.walkPosition);
        tag.putFloat(WALK_SPEED, this.walkSpeed);
        tag.putFloat(ATTACK_ANIM, this.attackAnim);
        tag.putInt(TICK, this.tick);
        tag.putString(ENTITY_POSE, this.entityPose);
        tag.putFloat(WIDTH, this.width);
        tag.putFloat(HEIGHT, this.height);
        return tag;
    }

    public static StatuePose load(CompoundTag tag) {
        return new StatuePose(
                tag.getFloatOr(HEAD_YAW, 0.0F),
                tag.getFloatOr(PITCH, 0.0F),
                tag.getFloatOr(WALK_POSITION, 0.0F),
                tag.getFloatOr(WALK_SPEED, 0.0F),
                tag.getFloatOr(ATTACK_ANIM, 0.0F),
                tag.getIntOr(TICK, 0),
                tag.getStringOr(ENTITY_POSE, Pose.STANDING.name()),
                tag.getFloatOr(WIDTH, DEFAULT.width),
                tag.getFloatOr(HEIGHT, DEFAULT.height)
        );
    }

    public void applyFrozenState(Entity entity) {
        entity.tickCount = this.tick;
        entity.setPose(this.resolvePose());
        if (entity instanceof LivingEntity living) {
            living.hurtTime = 0;
            living.deathTime = 0;
            living.attackAnim = this.attackAnim;
            living.oAttackAnim = this.attackAnim;
            living.walkAnimation.update(this.walkPosition - this.walkSpeed, 1.0F, 1.0F);
            living.walkAnimation.update(this.walkSpeed, 1.0F, 1.0F);
        }
    }

    public void applyRotation(Entity entity, float bodyYaw) {
        float headYaw = bodyYaw + this.headYaw;
        entity.setYRot(bodyYaw);
        entity.yRotO = bodyYaw;
        entity.setXRot(this.pitch);
        entity.xRotO = this.pitch;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = bodyYaw;
            living.yBodyRotO = bodyYaw;
            living.yHeadRot = headYaw;
            living.yHeadRotO = headYaw;
        }
    }

    private Pose resolvePose() {
        try {
            Pose pose = Pose.valueOf(this.entityPose.toUpperCase(Locale.ROOT));
            return pose == Pose.DYING ? Pose.STANDING : pose;
        } catch (IllegalArgumentException exception) {
            return Pose.STANDING;
        }
    }
}
