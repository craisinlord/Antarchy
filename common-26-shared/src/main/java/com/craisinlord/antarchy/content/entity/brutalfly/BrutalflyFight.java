package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.block.CaterkillerEggBlock;
import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

final class BrutalflyFight {
    static final double TICKS = 20.0D;
    private static final double FOE_RANGE = 64.0D;
    private static final int PUDDLE_EFFECT_TICKS = 44;
    private static final int PUDDLE_SHOWN_TICKS = 50;
    private static final int FLOOR_REACH = 40;
    private static final int BROOD_SEARCH_TICKS = 200;
    private static final int BROOD_WAIT_TICKS = 20;
    private static final int RESTORED_HATCH_TICKS = 20;
    static final double SKY_RADIUS = 60.0D;

    private final BrutalflyEntity boss;
    private final ServerLevel level;
    private final BrutalflyEffects effects;
    private final BrutalflyChooser chooser;
    private final BossFightCore core = new BossFightCore();
    private final List<BrutalflyStrike> strikes = new ArrayList<>();
    private final List<BrutalflyOrbEntity> orbs = new ArrayList<>();
    private final List<BrutalflyTwister> twisters = new ArrayList<>();
    private final List<CaterkillerEntity> brood = new ArrayList<>();
    private final List<Clutch> clutches = new ArrayList<>();
    private final List<UUID> lostBrood = new ArrayList<>();
    private final List<BlockState> dropped = new ArrayList<>();
    private Vec3 droppedAt = Vec3.ZERO;
    private int broodSearch;

    record Clutch(BlockPos pos, Vec3 ground, int eggs, boolean laid, long hatchAt,
                  @Nullable BrutalflyAttack attack, @Nullable Consumer<List<CaterkillerEntity>> then) {
    }

    @Nullable
    private BrutalflyAttack attack;

    BrutalflyFight(BrutalflyEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new BrutalflyEffects(boss, level);
        this.chooser = new BrutalflyChooser(this);
    }

    BrutalflyEntity boss() {
        return this.boss;
    }

    ServerLevel level() {
        return this.level;
    }

    BrutalflyEffects effects() {
        return this.effects;
    }

    BrutalflyChooser chooser() {
        return this.chooser;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    void tick() {
        long now = this.now();
        this.findBrood();
        if (this.core.skipped(now)) {
            this.cancel();
        }
        if (this.attack != null && this.attack.interruptible() && this.boss.phaseWaiting()) {
            this.cancel();
        }
        if (this.attack != null) {
            if (this.attack.advance(now)) {
                this.finish();
            }
        } else if (this.boss.awake()) {
            BrutalflyAttack next = this.chooser.next();
            if (next == null && this.boss.airborne()) {
                next = new Cruise(this);
            }
            if (next != null) {
                this.start(next);
            }
        }
        this.hatchClutches(now);
        if (!this.dropped.isEmpty()) {
            BrutalflyTwister.putDown(this.level, this.droppedAt, this.dropped);
            this.dropped.clear();
        }
        for (BrutalflyTwister twister : List.copyOf(this.twisters)) {
            if (this.twisters.contains(twister) && twister.tick(now)) {
                this.twisters.remove(twister);
            }
        }
        this.runStrikes(now);
        this.orbs.removeIf(BrutalflyOrbEntity::isRemoved);
        this.core.expireDrawings(now);
        this.sendMarks();
    }

    void start(BrutalflyAttack next) {
        this.boss.getNavigation().stop();
        this.attack = next;
        next.begin(this.now());
    }

    private void finish() {
        BrutalflyAttack ended = this.attack;
        if (ended == null) {
            return;
        }
        this.attack = null;
        ended.stop();
        if (ended.follow() != null) {
            this.start(ended.follow());
            return;
        }
        if (!ended.filler()) {
            this.chooser.rest();
        }
        if (this.boss.airborne() && this.boss.awake()) {
            BrutalflyAttack picked = this.chooser.next();
            this.start(picked != null ? picked : new Cruise(this));
        } else {
            this.boss.endAction();
        }
    }

    void cancel() {
        BrutalflyAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        this.strikes.clear();
        this.orbs.forEach(BrutalflyOrbEntity::discard);
        this.orbs.clear();
        this.twisters.forEach(BrutalflyTwister::end);
        this.twisters.clear();
        this.boss.lean(0.0D);
        this.boss.showOverlay(BrutalflyOverlay.NONE, 0L);
        this.core.clearDrawings();
        this.boss.endAction();
        this.sendMarks();
    }

    void strike(BrutalflyStrike strike) {
        this.strikes.add(strike);
    }

    void twist(BrutalflyTwister twister) {
        this.twisters.add(twister);
    }

    void hatched(List<CaterkillerEntity> born) {
        LivingEntity target = this.target();
        for (CaterkillerEntity caterkiller : born) {
            this.brood.add(caterkiller);
            if (target != null) {
                caterkiller.setTarget(target);
            }
        }
    }

    void hatchLater(Clutch clutch) {
        this.clutches.add(clutch);
    }

    private void hatchClutches(long now) {
        for (Clutch clutch : List.copyOf(this.clutches)) {
            if (clutch.hatchAt() > now) {
                continue;
            }
            this.clutches.remove(clutch);
            List<CaterkillerEntity> born = clutch.laid() ? CaterkillerEggBlock.hatch(this.level, clutch.pos())
                    : BrutalflyClutch.spawn(this.level, clutch.ground(), clutch.eggs());
            for (CaterkillerEntity caterkiller : born) {
                GlimmerEchoes.markSummon(this.boss, caterkiller);
            }
            this.hatched(born);
            if (clutch.then() != null && clutch.attack() == this.attack) {
                clutch.then().accept(born);
            }
        }
    }

    void dropClutches() {
        for (Clutch clutch : this.clutches) {
            if (clutch.laid() && this.level.getBlockState(clutch.pos()).getBlock() instanceof CaterkillerEggBlock) {
                this.level.removeBlock(clutch.pos(), false);
            }
        }
        this.clutches.clear();
    }

    private void findBrood() {
        if (this.lostBrood.isEmpty()) {
            return;
        }
        this.lostBrood.removeIf(id -> {
            if (this.level.getEntity(id) instanceof CaterkillerEntity caterkiller && caterkiller.isAlive()) {
                this.brood.add(caterkiller);
                return true;
            }
            return false;
        });
        if (++this.broodSearch >= BROOD_SEARCH_TICKS) {
            this.lostBrood.clear();
        }
    }

    boolean findingBrood() {
        return !this.lostBrood.isEmpty() && this.broodSearch < BROOD_WAIT_TICKS;
    }

    void save(CompoundTag tag) {
        List<UUID> brood = new ArrayList<>();
        this.brood().forEach(caterkiller -> brood.add(caterkiller.getUUID()));
        brood.addAll(this.lostBrood);
        tag.store("Brood", UUIDUtil.CODEC.listOf(), brood);
        ListTag eggs = new ListTag();
        for (Clutch clutch : this.clutches) {
            if (clutch.laid()) {
                eggs.add(LongTag.valueOf(clutch.pos().asLong()));
            }
        }
        tag.put("Clutches", eggs);
        ListTag lifted = new ListTag();
        Vec3 at = this.droppedAt;
        this.dropped.forEach(state -> lifted.add(NbtUtils.writeBlockState(state)));
        for (BrutalflyTwister twister : this.twisters) {
            twister.lifted().forEach(state -> lifted.add(NbtUtils.writeBlockState(state)));
            at = twister.where(this.now());
        }
        if (!lifted.isEmpty()) {
            tag.put("Lifted", lifted);
            tag.putDouble("LiftedX", at.x);
            tag.putDouble("LiftedY", at.y);
            tag.putDouble("LiftedZ", at.z);
        }
    }

    void load(CompoundTag tag) {
        this.lostBrood.clear();
        this.broodSearch = 0;
        tag.read("Brood", UUIDUtil.CODEC.listOf()).ifPresent(this.lostBrood::addAll);
        this.clutches.clear();
        long hatchAt = this.now() + RESTORED_HATCH_TICKS;
        for (Tag pos : tag.getList("Clutches").orElseGet(ListTag::new)) {
            BlockPos at = BlockPos.of(((LongTag) pos).value());
            this.clutches.add(new Clutch(at, Vec3.atBottomCenterOf(at), 1, true, hatchAt, null, null));
        }
        this.dropped.clear();
        for (Tag state : tag.getList("Lifted").orElseGet(ListTag::new)) {
            this.dropped.add(NbtUtils.readBlockState(this.level.holderLookup(Registries.BLOCK), (CompoundTag) state));
        }
        this.droppedAt = new Vec3(tag.getDouble("LiftedX").orElse(0.0D), tag.getDouble("LiftedY").orElse(0.0D), tag.getDouble("LiftedZ").orElse(0.0D));
    }

    void dropBrood() {
        this.brood.forEach(CaterkillerEntity::discard);
        this.brood.clear();
    }

    List<CaterkillerEntity> brood() {
        this.brood.removeIf(caterkiller -> {
            if (caterkiller.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                this.lostBrood.add(caterkiller.getUUID());
                this.broodSearch = 0;
            }
            return !caterkiller.isAlive();
        });
        return this.brood;
    }

    void bossHurt(DamageSource source) {
        if (this.attack != null) {
            this.attack.bossHurt(source);
        }
    }

    boolean stuck(LivingEntity victim) {
        long now = this.now();
        for (BrutalflyStrike strike : this.strikes) {
            if (strike.kind == BrutalflyStrike.Kind.STICKY && strike.mark.live(now)
                    && strike.mark.containsAt(victim.getX(), victim.getZ(), 0.0D, now)) {
                return true;
            }
        }
        MobEffectInstance slowed = victim.getEffect(MobEffects.SLOWNESS);
        return slowed != null && slowed.getAmplifier() >= 2;
    }

    void draw(GroundMark mark) {
        this.core.draw(mark);
    }

    void lob(Vec3 from, Vec3 to, BrutalflyOrbEntity.Variant variant, long fire, long land) {
        BrutalflyOrbEntity orb = BrutalflyOrbEntity.lob(this.level, this.boss, variant, from, to, fire, land);
        this.orbs.add(orb);
        this.level.addFreshEntity(orb);
    }

    private void runStrikes(long now) {
        for (BrutalflyStrike strike : List.copyOf(this.strikes)) {
            if (this.strikes.isEmpty()) {
                return;
            }
            strike.land(now);
            if (strike.mark.live(now)) {
                boolean sticky = strike.kind == BrutalflyStrike.Kind.STICKY;
                if ((sticky || strike.kind == BrutalflyStrike.Kind.POISON) && refreshes(now - strike.mark.strike(), strike.mark.hold())) {
                    this.effects.puddle(strike.mark.center(), sticky);
                }
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), this.boss::canTargetEntity)) {
                    if (strike.touches(victim, this.floorHeight(victim.position()), now)) {
                        strike.struck(victim, now);
                        this.hit(victim, strike.kind, strike.mark.center());
                    }
                }
            }
            if (strike.mark.expired(now)) {
                this.strikes.remove(strike);
            }
        }
    }

    private static boolean refreshes(long age, int hold) {
        int last = hold - PUDDLE_SHOWN_TICKS;
        if (age <= 0L || age > last) {
            return false;
        }
        int times = Mth.ceil((double) last / PUDDLE_EFFECT_TICKS);
        return age * times / last > (age - 1L) * times / last;
    }

    boolean hit(LivingEntity victim, BrutalflyStrike.Kind kind, Vec3 from) {
        boolean hurt = true;
        if (kind.type != null && kind.damage > 0.0F) {
            DamageSource source = AntarchyDamageTypes.source(this.level, kind.type, this.boss);
            float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * kind.damage * this.boss.glimmerEchoDamageMultiplier();
            hurt = victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage));
        }
        MobEffectInstance effect = kind.effect();
        if (effect != null) {
            victim.addEffect(effect, this.boss);
        }
        if (hurt && kind.knockback > 0.0D) {
            Vec3 away = new Vec3(victim.getX() - from.x, 0.0D, victim.getZ() - from.z);
            away = away.lengthSqr() < 1.0E-4D ? this.boss.facing() : away.normalize();
            victim.push(away.x * kind.knockback, kind.lift, away.z * kind.knockback);
            EntityMotionSync.mark(victim);
        }
        return hurt;
    }

    private void sendMarks() {
        if (this.core.takeMarksChanged()) {
            this.boss.showMarks(this.core.drawings());
        }
    }

    List<Player> players() {
        return BossFightCore.players(this.level, this.boss.position(), FOE_RANGE, this.boss::canTargetEntity);
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.boss.getTarget();
        if (this.boss.canTargetEntity(target)) {
            return target;
        }
        LivingEntity nearest = null;
        for (Player player : this.players()) {
            if (nearest == null || player.distanceToSqr(this.boss) < nearest.distanceToSqr(this.boss)) {
                nearest = player;
            }
        }
        return nearest;
    }

    double floorHeight(Vec3 near) {
        int x = Mth.floor(near.x);
        int z = Mth.floor(near.z);
        double height = GroundSurface.height(this.level, x, z, near.y);
        if (!Double.isNaN(height) || !this.level.hasChunk(x >> 4, z >> 4)) {
            return Double.isNaN(height) ? near.y : height;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int from = Mth.floor(near.y);
        for (int drop = 0; drop <= FLOOR_REACH; drop++) {
            pos.set(x, from - drop, z);
            VoxelShape shape = GroundSurface.shape(this.level, pos);
            if (!shape.isEmpty()) {
                if (GroundSurface.shape(this.level, pos.move(0, 1, 0)).isEmpty()) {
                    return from - drop + shape.max(Direction.Axis.Y);
                }
                break;
            }
        }
        int surface = this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return surface <= near.y + GroundSurface.REACH_UP ? surface : near.y;
    }

    Vec3 onFloor(Vec3 at) {
        return new Vec3(at.x, this.floorHeight(at), at.z);
    }

    Vec3 inCourt(Vec3 at) {
        return this.within(at, BrutalflyEntity.COURT_RADIUS);
    }

    Vec3 inSky(Vec3 at) {
        return this.within(at, SKY_RADIUS);
    }

    private Vec3 within(Vec3 at, double radius) {
        Vec3 home = this.boss.home();
        Vec3 flat = new Vec3(at.x - home.x, 0.0D, at.z - home.z);
        return flat.length() <= radius ? at : this.onFloor(home.add(flat.normalize().scale(radius)));
    }
}
