package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

public final class EmperorDefeat {
    public static final int LOOT_TICK = 112;
    public static final int LENGTH = 192;
    private static final int FALL_TICK = 62;
    private static final int WALK_TICK = 84;
    private static final int BOW_TICK = 144;
    private static final int DIG_TICK = 166;
    private static final int MOST_MOURNERS = 4;
    private static final double FAR = 13.0D;
    private static final double NEAR = 5.2D;
    private static final double[] SIDES = {2.5D, 3.8D, 1.5D, 4.8D};

    private final EmperorFight fight;
    private final EmperorScorpionEntity boss;
    private final List<ScorpionEntity> mourners = new ArrayList<>();

    EmperorDefeat(EmperorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    public void begin() {
        for (ScorpionEntity scorpion : this.fight.small().all()) {
            this.fight.small().sendHome(scorpion);
        }
        this.boss.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.6F);
    }

    public void tick(int tick) {
        this.fight.small().tick();
        if (tick == FALL_TICK) {
            Vec3 at = this.fight.onFloor(this.boss.position());
            this.fight.effects().slam(at, 3.0D);
            this.boss.shake(0.6F, 10);
            this.boss.sound(BlockSounds.vanilla("block.deepslate.break"), 2.5F, 0.4F);
            this.boss.sound(AntarchySoundEvents.EMPEROR_SCORPION_HURT.get(), 1.6F, 0.6F);
            EmptyShellEntity shell = this.boss.shell();
            if (shell != null) {
                shell.crumble();
            }
        } else if (tick == WALK_TICK) {
            this.fight.lookAgain();
            this.bringMourners();
        } else if (tick == BOW_TICK) {
            this.mourners.forEach(mourner -> mourner.setStance(SmallStance.BOW, 0));
        } else if (tick == DIG_TICK) {
            for (ScorpionEntity mourner : this.mourners) {
                Vec3 at = mourner.position();
                this.fight.effects().dig(at);
                mourner.followPath(MotionPath.from(this.fight.now(), at).to(16.0D, at.add(0.0D, -1.3D, 0.0D), MotionPath.Ease.IN).build(), this.fight.now() + 100L);
            }
        }
    }

    private void bringMourners() {
        long now = this.fight.now();
        Vec3 center = this.boss.position();
        for (int i = 0; i < Math.min(MOST_MOURNERS, this.boss.spared()); i++) {
            double angle = this.boss.facingAngle() + SIDES[i];
            double far = this.fight.run(center, angle, FAR);
            if (far < NEAR) {
                continue;
            }
            ScorpionEntity mourner = AntarchyObjects.SCORPION.get().create(this.fight.level(), EntitySpawnReason.MOB_SUMMONED);
            if (mourner == null) {
                return;
            }
            Vec3 from = this.fight.onFloor(EmperorFight.off(center, angle, far));
            Vec3 to = this.fight.onFloor(EmperorFight.off(center, angle, NEAR));
            mourner.snapTo(from.x, from.y, from.z, 0.0F, 0.0F);
            mourner.assignRandomTextureVariant();
            GlimmerEchoes.markSummon(this.boss, mourner);
            mourner.setSummonOwner(this.boss.getUUID());
            EntityMotionSync.makeInvulnerable(mourner);
            mourner.enlist();
            mourner.setStance(SmallStance.WAIT, 0);
            mourner.turnTo(angle + Math.PI);
            int late = i * 6;
            mourner.followPath(MotionPath.from(now + late, from).to(40.0D, to, MotionPath.Ease.LINEAR).build(), now + late + 40L);
            this.fight.effects().dig(from);
            this.fight.level().addFreshEntity(mourner);
            this.mourners.add(mourner);
        }
    }

    public void end() {
        for (ScorpionEntity mourner : this.mourners) {
            this.fight.effects().dig(this.fight.onFloor(mourner.position()));
            mourner.discard();
        }
        this.mourners.clear();
        this.fight.small().discardAll();
    }
}
