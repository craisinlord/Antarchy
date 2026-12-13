package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.ant.BaseAntEntity;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

public final class AntSwarms {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<UUID, WeakReference<AntSwarmEntity>> SWARMS = new HashMap<>();

    private static final ResourceLocation GUARD = Antarchy.id("ant_colony_guard");
    private static final ResourceLocation GUARD_TOUGHNESS = Antarchy.id("ant_colony_guard_toughness");
    public static final double COLONY_ARMOR = 19.0D;
    public static final double COLONY_TOUGHNESS = 12.0D;
    private static final int IRRADIATE_TICKS = 4 * 20;
    public static final float BLAST_TAKEN = 0.4F;
    private static final String HOME_TAG = "antarchy_colony_home";

    private AntSwarms() {
    }

    static void guard(ServerPlayer wearer, List<BaseAntEntity> ants) {
        double share = Math.min(1.0D, ants.size() / (double) mostAnts());
        keep(wearer.getAttribute(Attributes.ARMOR), GUARD, Math.round(COLONY_ARMOR * share * 2.0D) / 2.0D);
        keep(wearer.getAttribute(Attributes.ARMOR_TOUGHNESS), GUARD_TOUGHNESS, Math.round(COLONY_TOUGHNESS * share * 2.0D) / 2.0D);
    }

    private static void keep(@Nullable AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(id);
        if (amount <= 0.0D) {
            if (current != null) {
                attribute.removeModifier(id);
            }
        } else if (current == null || current.amount() != amount) {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void onHit(LivingEntity attacker, LivingEntity victim) {
        double chance = 0.0D;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (attacker.getItemBySlot(slot).getItem() instanceof AntzillaArmorItem) {
                chance += irradiateChance(slot);
            }
        }
        if (chance > 0.0D && attacker.getRandom().nextDouble() < chance) {
            irradiate(attacker, victim);
        }
    }

    public static double irradiateChance(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0.06D;
            case CHEST -> 0.08D;
            case LEGS -> 0.07D;
            case FEET -> 0.05D;
            default -> 0.0D;
        };
    }

    private static void irradiate(LivingEntity attacker, LivingEntity victim) {
        victim.addEffect(new MobEffectInstance(AntarchyObjects.IRRADIATED_EFFECT.get(), IRRADIATE_TICKS, 0), attacker);
        if (victim.level() instanceof ServerLevel level) {
            level.sendParticles(AntarchyObjects.ANTZILLA_ACID_PUFF.get(), victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(),
                    6, victim.getBbWidth() * 0.4D, victim.getBbHeight() * 0.3D, victim.getBbWidth() * 0.4D, 0.02D);
        }
    }

    public static boolean fullSet(LivingEntity wearer) {
        return piecesWorn(wearer) >= ARMOR_SLOTS.length;
    }

    public static int piecesWorn(LivingEntity wearer) {
        int pieces = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (wearer.getItemBySlot(slot).getItem() instanceof AntzillaArmorItem) {
                pieces++;
            }
        }
        return pieces;
    }

    public static int antsFor(LivingEntity wearer) {
        return piecesWorn(wearer) * AntarchySettings.antzillaArmorAntsPerPiece();
    }

    public static int mostAnts() {
        return ARMOR_SLOTS.length * AntarchySettings.antzillaArmorAntsPerPiece();
    }

    public static void upkeep(ServerPlayer wearer) {
        if (antsFor(wearer) <= 0 || wearer.isSpectator() || sentHome(wearer)) {
            return;
        }
        AntSwarmEntity swarm = of(wearer);
        if (swarm == null) {
            SWARMS.put(wearer.getUUID(), new WeakReference<>(AntSwarmEntity.call(wearer)));
        }
    }

    public static void command(ServerPlayer wearer) {
        if (piecesWorn(wearer) <= 0) {
            return;
        }
        if (wearer.isShiftKeyDown()) {
            toggleHome(wearer);
            return;
        }
        if (sentHome(wearer)) {
            wearer.displayClientMessage(Component.translatable("message.antarchy.ant_swarm.away"), true);
            return;
        }
        if (piecesWorn(wearer) < ARMOR_SLOTS.length) {
            wearer.displayClientMessage(Component.translatable("message.antarchy.ant_swarm.full_set"), true);
            return;
        }
        AntSwarmEntity swarm = of(wearer);
        if (swarm != null) {
            swarm.command(wearer);
        }
    }

    private static boolean sentHome(ServerPlayer wearer) {
        return wearer.getTags().contains(HOME_TAG);
    }

    private static void toggleHome(ServerPlayer wearer) {
        if (sentHome(wearer)) {
            wearer.removeTag(HOME_TAG);
            wearer.displayClientMessage(Component.translatable("message.antarchy.ant_swarm.called"), true);
            return;
        }
        wearer.addTag(HOME_TAG);
        AntSwarmEntity swarm = of(wearer);
        if (swarm != null) {
            swarm.discard();
        }
        wearer.displayClientMessage(Component.translatable("message.antarchy.ant_swarm.home"), true);
    }

    @Nullable
    static AntSwarmEntity of(ServerPlayer wearer) {
        WeakReference<AntSwarmEntity> held = SWARMS.get(wearer.getUUID());
        AntSwarmEntity swarm = held == null ? null : held.get();
        if (swarm == null || swarm.isRemoved() || swarm.level() != wearer.level()) {
            SWARMS.remove(wearer.getUUID());
            return null;
        }
        return swarm;
    }

    static void forget(AntSwarmEntity swarm) {
        SWARMS.values().removeIf(held -> held.get() == null || held.get() == swarm);
    }
}
