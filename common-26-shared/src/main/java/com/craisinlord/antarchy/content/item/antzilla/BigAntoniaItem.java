package com.craisinlord.antarchy.content.item.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.item.BigBerthaItem;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BigAntoniaItem extends BigBerthaItem {
    private static final Identifier TEXTURE = Antarchy.id("textures/item/big_bertha/big_antonia.png");
    private static final int BURST_HITS = 3;
    private static final double BURST_SHARE = 0.35D;
    private static final double BURST_RADIUS = 3.5D;
    private static final double BURST_PUSH = 0.6D;
    private static final String TARGET_KEY = "AcidTarget";
    private static final String HITS_KEY = "AcidHits";

    public BigAntoniaItem(ToolMaterial tier, Item.Properties properties) {
        super(tier, properties, TEXTURE, AntarchySettings::bigAntoniaAttackDamage);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player && attacker.level() instanceof ServerLevel level && player.getMainHandItem() == stack) {
            this.coat(stack, target, player, level);
        }
    }

    @Override
    protected double nightmareBonusPercent() {
        return AntarchySettings.bigBerthaNoneModeDamageBonusPercent();
    }

    @Override
    protected double herculesBonusPercent() {
        return AntarchySettings.bigBerthaNoneModeDamageBonusPercent();
    }

    private void coat(ItemStack stack, LivingEntity target, Player player, ServerLevel level) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        UUID last = data.contains(TARGET_KEY) ? UUIDUtil.CODEC.parse(NbtOps.INSTANCE, data.get(TARGET_KEY)).result().orElse(null) : null;
        int hits = target.getUUID().equals(last) ? data.getIntOr(HITS_KEY, 0) + 1 : 1;
        Vec3 at = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        if (hits >= BURST_HITS) {
            this.burst(target, player, level, at);
            data.remove(TARGET_KEY);
            data.remove(HITS_KEY);
        } else {
            level.sendParticles(AntarchyObjects.ANTZILLA_ACID_PUFF.get(), at.x, at.y, at.z, 3 * hits, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.0D);
            data.put(TARGET_KEY, UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, target.getUUID()).getOrThrow());
            data.putInt(HITS_KEY, hits);
        }
        CustomData.set(DataComponents.CUSTOM_DATA, stack, data);
    }

    private static boolean splashes(LivingEntity entity, LivingEntity target, Player player) {
        if (entity == player || !entity.isAlive() || entity.isAlliedTo(player) || entity.isPassengerOfSameVehicle(player)
                || entity == player.getVehicle()) {
            return false;
        }
        return entity == target || entity instanceof Enemy;
    }

    private void burst(LivingEntity target, Player player, ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 1.2F, 0.6F);
        level.sendParticles(AntarchyObjects.ANTZILLA_ACID_PUFF.get(), at.x, at.y, at.z, 24, BURST_RADIUS * 0.4D, 0.4D, BURST_RADIUS * 0.4D, 0.0D);
        AABB area = target.getBoundingBox().inflate(BURST_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, entity -> splashes(entity, target, player))) {
            victim.hurtServer(level, AntarchyDamageTypes.source(level, AntarchyDamageTypes.BIG_ANTONIA_SPLASH, player), (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * BURST_SHARE));
            Vec3 away = victim.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
            if (away.lengthSqr() > 1.0E-4D) {
                away = away.normalize().scale(BURST_PUSH);
                victim.push(away.x, 0.2D, away.z);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.antarchy.big_antonia.acid").withStyle(ChatFormatting.GREEN));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
