package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.CaterkillerEggBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;

final class BrutalflyClutch {
    static final double FALL = 0.7D;
    static final double HATCH_AFTER = 1.6D;
    private static final int CLEAR_RISE = 6;

    private BrutalflyClutch() {
    }

    static void lay(BrutalflyAttack attack, double fire, Vec3 spot, int eggs, double after, Consumer<List<CaterkillerEntity>> hatched) {
        BrutalflyFight fight = attack.fight;
        ServerLevel level = fight.level();
        Vec3 ground = fight.onFloor(spot);
        BlockPos pos = BlockPos.containing(ground.x, ground.y + 0.01D, ground.z);
        double land = fire + FALL;
        attack.at(fire, () -> fight.effects().clutch(BrutalflyGlobs.tail(attack), ground));
        attack.at(land, () -> {
            boolean laid = CaterkillerEggBlock.lay(level, pos, eggs);
            level.playSound(null, pos, BrutalflySounds.THUMP, SoundSource.HOSTILE, 1.5F, 1.3F);
            fight.hatchLater(new BrutalflyFight.Clutch(pos, ground, eggs, laid, attack.tick(land + after), attack, hatched));
        });
    }

    static List<CaterkillerEntity> spawn(ServerLevel level, Vec3 at, int count) {
        List<CaterkillerEntity> born = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            CaterkillerEntity caterkiller = AntarchyObjects.CATERKILLER.get().create(level);
            if (caterkiller == null) {
                continue;
            }
            Vec3 open = at;
            for (int rise = 0; rise < CLEAR_RISE && !level.noCollision(caterkiller, caterkiller.getBoundingBox().move(open.x - caterkiller.getX(), open.y - caterkiller.getY(), open.z - caterkiller.getZ())); rise++) {
                open = open.add(0.0D, 1.0D, 0.0D);
            }
            caterkiller.moveTo(open.x, open.y, open.z, level.random.nextFloat() * 360.0F, 0.0F);
            caterkiller.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(caterkiller);
            born.add(caterkiller);
        }
        return born;
    }
}
