package com.craisinlord.antarchy.content.worldgen.elythia;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.registries.BuiltInRegistries;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;

public final class ElythiaSurfaceBuilder {
    private ElythiaSurfaceBuilder() {
    }

    public record Root(MaterialRule rule, int stoneFloor) implements MaterialRule {
        public static final MapCodec<Root> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                MaterialRule.CODEC.fieldOf("rule").forGetter(Root::rule),
                Codec.INT.fieldOf("stone_floor").forGetter(Root::stoneFloor)
        ).apply(instance, Root::new));

        @Override
        public MapCodec<Root> codec() {
            return CODEC;
        }

        @Override
        public RuleEvaluator compile(MaterialRuleContext context) {
            var rockite = BuiltInRegistries.BLOCK.getValue(Antarchy.id("rockite")).defaultBlockState();
            RuleEvaluator evaluator = this.rule.compile(context);
            return (x, y, z) -> {
                if (y > this.stoneFloor && y < context.getMinSurfaceLevel()) {
                    return rockite;
                }
                var state = evaluator.tryApply(x, y, z);
                return state != null ? state : rockite;
            };
        }
    }

}
