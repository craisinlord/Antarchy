package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.bloodglass.BloodglassAccess;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class BloodglassMixin extends LivingEntity implements BloodglassAccess {
    @Unique private static final int ANTARCHY_HIT_COOLDOWN = 20;

    @Unique private int antarchy$armorShieldsActive;
    @Unique private int antarchy$armorShieldLostCount;
    @Unique private int antarchy$armorRechargeTimer;
    @Unique private int antarchy$appleShieldsActive;
    @Unique private int antarchy$appleShieldLostCount;
    @Unique private int antarchy$appleRechargeTimer;

    @Override public int antarchy$getArmorShieldsActive()    { return antarchy$armorShieldsActive; }
    @Override public void antarchy$setArmorShieldsActive(int v) {
        antarchy$armorShieldsActive = Math.max(0, v);
    }
    @Override public int antarchy$getArmorShieldLostCount()  { return antarchy$armorShieldLostCount; }
    @Override public void antarchy$setArmorShieldLostCount(int v) {
        antarchy$armorShieldLostCount = Math.max(0, v);
    }
    @Override public int antarchy$getArmorRechargeTimer()    { return antarchy$armorRechargeTimer; }
    @Override public void antarchy$setArmorRechargeTimer(int v) {
        antarchy$armorRechargeTimer = Math.max(0, v);
    }

    @Override public int antarchy$getAppleShieldsActive()    { return antarchy$appleShieldsActive; }
    @Override public void antarchy$setAppleShieldsActive(int v) {
        antarchy$appleShieldsActive = Math.max(0, v);
    }
    @Override public int antarchy$getAppleShieldLostCount()  { return antarchy$appleShieldLostCount; }
    @Override public void antarchy$setAppleShieldLostCount(int v) {
        antarchy$appleShieldLostCount = Math.max(0, v);
    }
    @Override public int antarchy$getAppleRechargeTimer()    { return antarchy$appleRechargeTimer; }
    @Override public void antarchy$setAppleRechargeTimer(int v) {
        antarchy$appleRechargeTimer = Math.max(0, v);
    }

    protected BloodglassMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Override public boolean antarchy$isSafeFrom(DamageSource source, float amount) {
        return EntityMotionSync.invulnerableTime(this) > ANTARCHY_HIT_COOLDOWN / 2 && amount <= this.lastHurt && !source.is(DamageTypeTags.BYPASSES_COOLDOWN);
    }
    @Override public void antarchy$startSafeTime(float amount) {
        EntityMotionSync.invulnerableTime(this, ANTARCHY_HIT_COOLDOWN);
        this.lastHurt = amount;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void antarchy$saveBloodglass(ValueOutput tag, CallbackInfo ci) {
        tag.putInt("antarchy.ArmorShieldsActive", antarchy$armorShieldsActive);
        tag.putInt("antarchy.ArmorShieldLostCount", antarchy$armorShieldLostCount);
        tag.putInt("antarchy.ArmorRechargeTimer", antarchy$armorRechargeTimer);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void antarchy$loadBloodglass(ValueInput tag, CallbackInfo ci) {
        antarchy$armorShieldsActive = Math.max(0, tag.getIntOr("antarchy.ArmorShieldsActive", 0));
        antarchy$armorShieldLostCount = Math.max(0, tag.getIntOr("antarchy.ArmorShieldLostCount", 0));
        antarchy$armorRechargeTimer = Math.max(0, tag.getIntOr("antarchy.ArmorRechargeTimer", 0));
    }
}
