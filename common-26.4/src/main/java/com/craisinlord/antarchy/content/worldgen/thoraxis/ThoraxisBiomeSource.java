package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.content.worldgen.BiomeRegistrationLookup;
import com.craisinlord.antarchy.Antarchy;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

public final class ThoraxisBiomeSource extends BiomeSource {
    private static final int VERTICAL_NOISE_SCALE = 8;
    private static final double REGION_SPREAD = 0.64D;
    private static final double VERTICAL_SPREAD = 0.75D;
    private static final double DREAM_DUNES_SELECTOR_CUTOFF = 0.42D;
    private static final double HILLS_SELECTOR_CUTOFF = 0.31D;
    private static final double NADIR_FOREST_SELECTOR_MIN = 0.51D;
    private static final double NADIR_FOREST_SELECTOR_MAX = 0.57D;
    private static final double DREAM_PEAKS_MASK = 0.22D;
    private static final ResourceKey<Biome> NIGHTMARE_WASTES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("nightmare_wastes")
    );
    private static final ResourceKey<Biome> DREAM_DUNES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("dream_dunes")
    );
    private static final ResourceKey<Biome> DREAM_PEAKS = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("dream_peaks")
    );
    private static final ResourceKey<Biome> VORTEX_EXPANSE = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("vortex_expanse")
    );
    private static final ResourceKey<Biome> UMBRAL_HILLS = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("umbral_hills")
    );
    private static final ResourceKey<Biome> LUCID_POOLS = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("lucid_pools")
    );
    private static final ResourceKey<Biome> NADIR_FOREST = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("nadir_forest")
    );

    private static final Codec<Pair<Climate.ParameterPoint, Holder<Biome>>> BIOME_ENTRY_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Climate.ParameterPoint.CODEC.fieldOf("parameters").forGetter(Pair::getFirst),
                    Biome.CODEC.fieldOf("biome").forGetter(Pair::getSecond)
            ).apply(instance, Pair::of));

    private static final MapCodec<Climate.ParameterList<Holder<Biome>>> BIOME_PALETTE_CODEC =
            ExtraCodecs.nonEmptyList(BIOME_ENTRY_CODEC.listOf())
                    .xmap(Climate.ParameterList::new, Climate.ParameterList::values).fieldOf("biomes");

    public static final MapCodec<ThoraxisBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BIOME_PALETTE_CODEC.forGetter(ThoraxisBiomeSource::parameters),
            Codec.INT.optionalFieldOf("dream_dunes_max_y", 160).forGetter(ThoraxisBiomeSource::dreamDunesMaxY),
            Codec.INT.optionalFieldOf("umbral_hills_max_y", 160).forGetter(ThoraxisBiomeSource::umbralHillsMaxY),
            Codec.INT.optionalFieldOf("lucid_pools_min_y", 116).forGetter(ThoraxisBiomeSource::lucidPoolsMinY),
            Codec.INT.optionalFieldOf("nadir_forest_min_y", 128).forGetter(ThoraxisBiomeSource::nadirForestMinY),
            RegionalBiomeOverlay.CODEC.listOf().optionalFieldOf("regional_overlays", List.of()).forGetter(ThoraxisBiomeSource::regionalOverlays),
            RegistryOps.<Biome, ThoraxisBiomeSource>retrieveGetter(Registries.BIOME)
    ).apply(instance, ThoraxisBiomeSource::new));

    private final Climate.ParameterList<Holder<Biome>> parameters;
    private final MultiNoiseBiomeSource delegate;
    private final int dreamDunesMaxY;
    private final int umbralHillsMaxY;
    private final int lucidPoolsMinY;
    private final int nadirForestMinY;
    private final List<RegionalBiomeOverlay> regionalOverlays;
    private final int dreamDunesMaxQuartY;
    private final int umbralHillsMaxQuartY;
    private final int lucidPoolsMinQuartY;
    private final int nadirForestMinQuartY;
    private volatile boolean biomesResolved;
    private Holder<Biome> nightmareWastesBiome;
    private Holder<Biome> dreamDunesBiome;
    private Holder<Biome> dreamPeaksBiome;
    private Holder<Biome> vortexExpanseBiome;
    private Holder<Biome> umbralHillsBiome;
    private Holder<Biome> lucidPoolsBiome;
    private Holder<Biome> nadirForestBiome;
    private final List<ResolvedRegionalBiomeOverlay> resolvedRegionalOverlays;

    public ThoraxisBiomeSource(Climate.ParameterList<Holder<Biome>> parameters, int dreamDunesMaxY, int umbralHillsMaxY, int lucidPoolsMinY, int nadirForestMinY, List<RegionalBiomeOverlay> regionalOverlays, HolderGetter<Biome> biomes) {
        this.parameters = parameters;
        this.delegate = MultiNoiseBiomeSource.createFromList(parameters);
        this.dreamDunesMaxY = dreamDunesMaxY;
        this.umbralHillsMaxY = umbralHillsMaxY;
        this.lucidPoolsMinY = lucidPoolsMinY;
        this.nadirForestMinY = nadirForestMinY;
        this.regionalOverlays = regionalOverlays;
        this.resolvedRegionalOverlays = resolveRegionalOverlays(regionalOverlays, biomes);
        this.dreamDunesMaxQuartY = QuartPos.fromBlock(dreamDunesMaxY);
        this.umbralHillsMaxQuartY = QuartPos.fromBlock(umbralHillsMaxY);
        this.lucidPoolsMinQuartY = QuartPos.fromBlock(lucidPoolsMinY);
        this.nadirForestMinQuartY = QuartPos.fromBlock(nadirForestMinY);
    }

    private void resolveBiomesIfNeeded() {
        if (this.biomesResolved) {
            return;
        }
        synchronized (this) {
            if (this.biomesResolved) {
                return;
            }
            this.nightmareWastesBiome = this.findBiome(NIGHTMARE_WASTES);
            this.dreamDunesBiome = this.findBiome(DREAM_DUNES);
            this.dreamPeaksBiome = this.findBiome(DREAM_PEAKS);
            this.vortexExpanseBiome = this.findBiome(VORTEX_EXPANSE);
            this.umbralHillsBiome = this.findBiome(UMBRAL_HILLS);
            this.lucidPoolsBiome = this.findBiome(LUCID_POOLS);
            this.nadirForestBiome = this.findBiome(NADIR_FOREST);
            this.biomesResolved = true;
        }
    }

    private Climate.ParameterList<Holder<Biome>> parameters() {
        return this.parameters;
    }

    private int lucidPoolsMinY() {
        return this.lucidPoolsMinY;
    }

    private int nadirForestMinY() {
        return this.nadirForestMinY;
    }

    private int dreamDunesMaxY() {
        return this.dreamDunesMaxY;
    }

    private int umbralHillsMaxY() {
        return this.umbralHillsMaxY;
    }

    private List<RegionalBiomeOverlay> regionalOverlays() {
        return this.regionalOverlays;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(
                this.delegate.possibleBiomes().stream(),
                this.resolvedRegionalOverlays.stream().map(ResolvedRegionalBiomeOverlay::biome)
        ).distinct();
    }

    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
        NoiseBiomeResolver delegateResolver = this.delegate.createResolver(sampler);
        return (x, y, z) -> this.getNoiseBiome(x, y, z, sampler, delegateResolver);
    }

    private Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler, NoiseBiomeResolver delegateResolver) {
        this.resolveBiomesIfNeeded();
        int blockX = QuartPos.toBlock(x);
        int blockY = QuartPos.toBlock(y);
        int blockZ = QuartPos.toBlock(z);
        if (y < 0 && this.dreamDunesBiome != null) {
            if (this.dreamPeaksBiome != null && sampler.temperature().sampleValue(blockX, blockY, blockZ) >= DREAM_PEAKS_MASK) {
                return this.dreamPeaksBiome;
            }
            return this.dreamDunesBiome;
        }

        double region = Math.clamp(0.5D + sampler.continentalness().sampleValue(blockX, blockY, blockZ) * REGION_SPREAD, 0.0D, 1.0D);
        double vertical = sampleVertical(y, sampler.depth().sampleValue(blockX, blockY, blockZ));
        double dreamDunesSelector = region * 0.65D + (1.0D - vertical) * 0.35D;
        double umbralHillsSelector = region * 0.55D + vertical * 0.45D;
        double nadirForestSelector = region * 0.78D + vertical * 0.22D;

        if (this.nadirForestBiome != null
                && y >= this.nadirForestMinQuartY
                && nadirForestSelector >= NADIR_FOREST_SELECTOR_MIN
                && nadirForestSelector <= NADIR_FOREST_SELECTOR_MAX) {
            return this.nadirForestBiome;
        }

        if (y >= this.lucidPoolsMinQuartY && this.lucidPoolsBiome != null) {
            return this.lucidPoolsBiome;
        }

        if (this.dreamDunesBiome != null && y <= this.dreamDunesMaxQuartY && dreamDunesSelector <= DREAM_DUNES_SELECTOR_CUTOFF) {
            return this.dreamDunesBiome;
        }

        if (this.vortexExpanseBiome != null
                && ThoraxisTerrainRegimes.dominant(sampler.erosion().sampleValue(blockX, blockY, blockZ), sampler.weirdness().sampleValue(blockX, blockY, blockZ)) == ThoraxisTerrainRegimes.SPIRES) {
            return this.vortexExpanseBiome;
        }

        if (this.umbralHillsBiome != null && y <= this.umbralHillsMaxQuartY && umbralHillsSelector <= HILLS_SELECTOR_CUTOFF) {
            return this.umbralHillsBiome;
        }

        for (ResolvedRegionalBiomeOverlay overlay : this.resolvedRegionalOverlays) {
            if (region >= overlay.minNoise() && region < overlay.maxNoise()) {
                return overlay.biome();
            }
        }

        return this.nightmareWastesBiome != null ? this.nightmareWastesBiome : delegateResolver.getNoiseBiome(x, y, z);
    }

    @Override
    public void addDebugInfo(BiConsumer<String, String> debug, BlockPos pos, Climate.Sampler sampler) {
        this.delegate.addDebugInfo(debug, pos, sampler);
        debug.accept("Thoraxis selector", "seeded vertical/region noise");
        debug.accept("Thoraxis Lucid Pools", "y>=" + this.lucidPoolsMinY);
        debug.accept("Thoraxis Nadir Forest", "y>=" + this.nadirForestMinY);
    }

    private Holder<Biome> findBiome(ResourceKey<Biome> key) {
        return this.delegate.possibleBiomes().stream()
                .filter(holder -> holder.is(key))
                .findFirst()
                .orElse(null);
    }

    private static List<ResolvedRegionalBiomeOverlay> resolveRegionalOverlays(List<RegionalBiomeOverlay> overlays, HolderGetter<Biome> biomes) {
        return overlays.stream().flatMap(overlay -> BiomeRegistrationLookup.find(biomes, ResourceKey.create(Registries.BIOME, overlay.biome()))
                .map(holder -> new ResolvedRegionalBiomeOverlay(holder, overlay.minNoise(), overlay.maxNoise())).stream()).toList();
    }

    public record RegionalBiomeOverlay(Identifier biome, double minNoise, double maxNoise) {
        private static final Codec<RegionalBiomeOverlay> CODEC = RecordCodecBuilder.<RegionalBiomeOverlay>create(instance -> instance.group(
                Identifier.CODEC.fieldOf("biome").forGetter(RegionalBiomeOverlay::biome),
                Codec.DOUBLE.fieldOf("min_noise").forGetter(RegionalBiomeOverlay::minNoise),
                Codec.DOUBLE.fieldOf("max_noise").forGetter(RegionalBiomeOverlay::maxNoise)
        ).apply(instance, RegionalBiomeOverlay::new)).flatXmap(
                overlay -> overlay.minNoise() >= 0.0D && overlay.maxNoise() <= 1.0D && overlay.minNoise() < overlay.maxNoise()
                        ? DataResult.success(overlay)
                        : DataResult.error(() -> "Regional biome overlay noise bounds must satisfy 0 <= min_noise < max_noise <= 1"),
                DataResult::success
        );
    }

    private record ResolvedRegionalBiomeOverlay(Holder<Biome> biome, double minNoise, double maxNoise) {
    }

    private static double sampleVertical(int quartY, double noise) {
        double scaled = positiveMod((double) quartY / (double) VERTICAL_NOISE_SCALE, 1.0D);
        double detail = Math.clamp(0.5D + noise * VERTICAL_SPREAD, 0.0D, 1.0D);
        return scaled * 0.6D + detail * 0.4D;
    }

    private static double positiveMod(double value, double mod) {
        double result = value % mod;
        return result < 0.0D ? result + mod : result;
    }
}
