package com.craisinlord.antarchy.content.dispenser;

import com.craisinlord.antarchy.Antarchy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AntarchyDispenserBehaviors {
    private static final DispenseBehavior MINECART = new AntimetalMinecartDispenseBehavior();
    private static final DispenseBehavior SIZE_RAY = new SizeRayDispenseBehavior();
    private static final Map<Identifier, DispenseBehavior> ITEMS = Map.of(
            Antarchy.id("anvil_cannon"), new AnvilCannonDispenseBehavior(),
            Antarchy.id("bug_spray"), new BugSprayDispenseBehavior(),
            Antarchy.id("eye_of_the_storm"), new EyeOfTheStormDispenseBehavior(),
            Antarchy.id("growth_ray"), SIZE_RAY,
            Antarchy.id("rpo_launcher"), new RpoLauncherDispenseBehavior(),
            Antarchy.id("shrink_ray"), SIZE_RAY,
            Antarchy.id("squidzooka"), new SquidzookaDispenseBehavior(),
            Antarchy.id("vortex_charge"), new VortexChargeDispenseBehavior(),
            Antarchy.id("water_cannon"), new WaterCannonDispenseBehavior()
    );

    private AntarchyDispenserBehaviors() {
    }

    public static List<DispenseBehavior> withAntarchyBehavior(ItemStack stack, List<DispenseBehavior> vanilla) {
        DispenseBehavior behavior = ITEMS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (behavior == null && (stack.is(Items.MINECART) || stack.is(Items.CHEST_MINECART)
                || stack.is(Items.FURNACE_MINECART) || stack.is(Items.TNT_MINECART)
                || stack.is(Items.HOPPER_MINECART) || stack.is(Items.COMMAND_BLOCK_MINECART))) {
            behavior = MINECART;
        }
        if (behavior == null) {
            return vanilla;
        }

        List<DispenseBehavior> result = new ArrayList<>(vanilla.size() + 1);
        result.add(behavior);
        result.addAll(vanilla);
        return result;
    }
}
