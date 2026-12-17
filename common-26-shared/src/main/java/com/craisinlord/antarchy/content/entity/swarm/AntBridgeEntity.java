package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AntBridgeEntity extends Entity {
    public static final float THICKNESS = 0.3F;
    private static final int LONGEST_LIFE = 20 * 60;

    public AntBridgeEntity(EntityType<? extends AntBridgeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static AntBridgeEntity hold(Level level, Vec3 top) {
        AntBridgeEntity piece = new AntBridgeEntity(AntarchyObjects.ANT_BRIDGE.get(), level);
        piece.setPos(top.x, top.y - THICKNESS, top.z);
        level.addFreshEntity(piece);
        return piece;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount > LONGEST_LIFE) {
            this.discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity entity) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
