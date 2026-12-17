package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class AntzillaCarcassEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> MINED = SynchedEntityData.defineId(AntzillaCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BLAST_AT = SynchedEntityData.defineId(AntzillaCarcassEntity.class, EntityDataSerializers.INT);
    public static final float BLAST_TICKS = 48.0F;
    public static final float BLAST_REACH = 30.0F;
    private static final int LASTS_TICKS = 6000;
    private static final float SETTLES_TICKS = 1500.0F;
    private static final int SPARKLE_TICKS = 25;
    private static final int SMOULDER_TICKS = 200;
    private static final int SEEP_TICKS = 6;
    private static final int HISS_TICKS = 70;
    private static final SoundEvent BONE_HIT = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.bone_block.hit"));
    private static final SoundEvent BONE_BREAK = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.bone_block.break"));
    private static final RawAnimation CARCASS = RawAnimation.begin().thenLoop("carcass");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int age;
    @Nullable
    private DeathPools pools;

    public AntzillaCarcassEntity(EntityType<? extends AntzillaCarcassEntity> type, Level level) {
        super(type, level);
    }

    static AntzillaCarcassEntity of(Level level, Vec3 at, float yaw) {
        AntzillaCarcassEntity carcass = new AntzillaCarcassEntity(AntarchyObjects.ANTZILLA_CARCASS.get(), level);
        carcass.setPos(at.x, at.y, at.z);
        carcass.setYRot(yaw);
        carcass.setXRot(0.0F);
        return carcass;
    }

    void blasted() {
        this.entityData.set(BLAST_AT, (int) this.level().getGameTime());
    }

    public float sinceBlast(float partialTick) {
        int at = this.entityData.get(BLAST_AT);
        return at < 0 ? -1.0F : (float) (this.level().getGameTime() - at) + partialTick;
    }

    public boolean mined(Piece piece) {
        return (this.entityData.get(MINED) & 1 << piece.ordinal()) != 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MINED, 0);
        builder.define(BLAST_AT, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            if (this.sinceBlast(0.0F) >= 0.0F) {
                AntzillaStorm.blasted(this);
                if (this.sinceBlast(0.0F) < SETTLES_TICKS) {
                    AntzillaEffects.follow(this);
                }
            }
            return;
        }
        if (this.sinceBlast(0.0F) == DeathPools.APPEAR_TICKS) {
            this.pools = new DeathPools(level, this.position(), Arrays.stream(Piece.values()).map(this::piecePosition).toList(), this.random);
        }
        if (this.pools != null && !this.pools.tick(level)) {
            this.pools = null;
        }
        if (++this.age >= LASTS_TICKS) {
            this.crumble();
            return;
        }
        if (this.age < SMOULDER_TICKS && this.age % 4 == 0) {
            new AntzillaEffects(level).smoulder(this.position().add(0.0D, 3.0D, 0.0D));
        }
        if (this.age % SEEP_TICKS == 0) {
            this.seep(level);
        }
        if (this.age % SPARKLE_TICKS == 0) {
            for (Piece piece : Piece.values()) {
                if (!this.mined(piece)) {
                    Vec3 at = this.piecePosition(piece);
                    level.sendParticles(ParticleTypes.WAX_OFF, at.x, at.y, at.z, 3, 0.6D, 0.6D, 0.6D, 0.0D);
                }
            }
        }
    }

    private void seep(ServerLevel level) {
        Piece[] pieces = Piece.values();
        Vec3 at = this.random.nextInt(3) == 0 ? this.position().add(0.0D, 3.0D, 0.0D)
                : this.piecePosition(pieces[this.random.nextInt(pieces.length)]);
        level.sendParticles(AntarchyObjects.STINKY_GAS.get(), at.x, at.y, at.z, 2, 0.8D, 0.4D, 0.8D, 0.01D);
        if (this.age % HISS_TICKS == 0 || this.random.nextInt(HISS_TICKS) == 0 && this.random.nextBoolean()) {
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, this.getSoundSource(),
                    0.7F, 0.45F + this.random.nextFloat() * 0.2F);
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player) {
            Piece piece = this.aimedAt(player);
            if (piece != null) {
                Vec3 at = this.piecePosition(piece);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 8, 0.6D, 0.6D, 0.6D, 0.1D);
                this.playSound(BONE_HIT, 1.5F, 0.7F);
            }
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Piece piece = this.aimedAt(player);
        if (piece == null) {
            return InteractionResult.PASS;
        }
        Vec3 at = this.piecePosition(piece);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 30, 0.8D, 0.8D, 0.8D, 0.15D);
        this.mine(level, piece, player);
        return InteractionResult.CONSUME;
    }

    private void mine(ServerLevel level, Piece piece, Player player) {
        this.entityData.set(MINED, this.entityData.get(MINED) | 1 << piece.ordinal());
        this.playSound(BONE_BREAK, 2.5F, 0.6F);
        Vec3 at = this.piecePosition(piece);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(piece.lootTable());
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, at)
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);
        for (ItemStack stack : table.getRandomItems(params)) {
            this.spawnAtLocation(level, stack, (float) (at.y - this.getY()));
        }
        if (this.entityData.get(MINED) == (1 << Piece.values().length) - 1) {
            this.crumble();
        }
    }

    @Nullable
    private Piece aimedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Piece best = null;
        double closest = Double.MAX_VALUE;
        for (Piece piece : Piece.values()) {
            if (this.mined(piece)) {
                continue;
            }
            Vec3 to = this.piecePosition(piece).subtract(eye);
            double along = Math.max(0.0D, to.dot(look));
            double off = to.subtract(look.scale(along)).lengthSqr();
            if (off < closest) {
                closest = off;
                best = piece;
            }
        }
        return best;
    }

    private Vec3 piecePosition(Piece piece) {
        double angle = -Math.toRadians(this.getYRot());
        return AntzillaFight.local(this.position(), angle, piece.right, piece.ahead).add(0.0D, piece.up, 0.0D);
    }

    private void crumble() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                    this.getX(), this.getY() + 2.0D, this.getZ(), 120, 5.0D, 2.0D, 5.0D, 0.1D);
        }
        this.discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(CARCASS)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(MINED, input.getIntOr("Mined", 0));
        this.age = input.getIntOr("Age", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Mined", this.entityData.get(MINED));
        output.putInt("Age", this.age);
    }

    public enum Piece {
        HEAD(0.0D, 6.0D, 2.0D, "jaw", "head"),
        CHEST(0.0D, 0.5D, 2.5D, "upper_torso"),
        ABDOMEN(0.0D, -6.0D, 2.0D, "abdomen"),
        RIGHT_CLAW(9.0D, 2.5D, 1.0D, "right_arm3"),
        LEFT_CLAW(-9.0D, 2.5D, 1.0D, "left_arm3");

        private final double right;
        private final double ahead;
        private final double up;
        private final String[] bones;

        Piece(double right, double ahead, double up, String... bones) {
            this.right = right;
            this.ahead = ahead;
            this.up = up;
            this.bones = bones;
        }

        public String[] bones() {
            return this.bones;
        }

        public boolean takesAttachedBones() {
            return this != CHEST;
        }

        ResourceKey<LootTable> lootTable() {
            return ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/antzilla_carcass/" + this.name().toLowerCase(Locale.ROOT)));
        }
    }
}
