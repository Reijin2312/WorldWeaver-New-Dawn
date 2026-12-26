package org.betterx.wover.generator.api.biomesource;

import org.betterx.wover.biome.api.data.BiomeData;
import org.betterx.wover.entrypoint.LibWoverWorldGenerator;
import org.betterx.wover.state.api.WorldState;
import org.betterx.wover.util.RandomizedWeightedList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.WorldgenRandom;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

public class WoverBiomePicker {
    private static final Comparator<BiomeData> BY_BIOME_ID =
            Comparator.comparing(data -> data.biomeKey.location().toString());
    private final Map<BiomeData, PickableBiome> registeredBiomes = new LinkedHashMap<>();
    public final HolderGetter<Biome> biomeRegistry;
    private final Set<PickableBiome> biomes = new LinkedHashSet<>();
    public final PickableBiome fallbackBiome;
    private RandomizedWeightedList<PickableBiome>.SearchTree tree;

    private volatile BiomeRegionSampler<PickableBiome> regions;

    public boolean hasCustomBiomeSizes() {
        return regions != null;
    }

    @Nullable
    public PickableBiome getSizedBiome(long seed, double x, double z, boolean hexagonal) {
        BiomeRegionSampler<PickableBiome> sampler = regions;
        if (sampler == null) return null;
        PickableBiome parent = sampler.sample(seed, x, z, hexagonal, fallbackBiome);
        return parent.sampleSubBiome(seed, x, z, hexagonal);
    }

    private static String biomeId(PickableBiome biome) {
        return biome.biomeData.biomeKey.location().toString();
    }

    private static BiomeRegionSampler<PickableBiome> regionSampler(RandomizedWeightedList<PickableBiome> list) {
        BiomeRegionSampler<PickableBiome> sampler = new BiomeRegionSampler<>();
        list.forEach((biome, weight) -> sampler.add(biome, biomeId(biome), weight, biome.sizeMultiplier));
        sampler.finish();
        return sampler;
    }

    public WoverBiomePicker(ResourceKey<Biome> fallbackBiome) {
        this(
                WorldState.allStageRegistryAccess() == null
                        ? null
                        : WorldState.allStageRegistryAccess().registry(Registries.BIOME).orElse(null),
                fallbackBiome
        );
    }

    public WoverBiomePicker(Registry<Biome> biomeRegistry, ResourceKey<Biome> fallbackBiome) {
        this(biomeRegistry != null ? biomeRegistry.asLookup() : null, fallbackBiome);
    }

    public WoverBiomePicker(HolderGetter<Biome> biomeRegistry, ResourceKey<Biome> fallbackBiome) {
        this.biomeRegistry = biomeRegistry;
        this.fallbackBiome = create(BiomeData.tempOf(fallbackBiome));
    }

    public static void consumeSubBiomesForSource(
            BiomeData sourceBiome,
            BiConsumer<BiomeData, Float> consumeChild
    ) {
        final Registry<BiomeData> reg = WoverBiomeData.tryGetDataRegistry("biome alternatives", sourceBiome.biomeKey);
        if (reg == null) return;

        reg.entrySet().stream()
           .map(Map.Entry::getValue)
           .filter(data -> data instanceof WoverBiomeData b && sourceBiome.isSame(b.parent) && b.genChance() > 0)
           .sorted(BY_BIOME_ID)
           .map(data -> (WoverBiomeData) data)
           .forEach(data -> consumeChild.accept(data, data.genChance()));
    }

    private boolean isAllowed(BiomeData biomeData) {
        if (biomeData == null) return false;
        return biomeData.isEnabled();
    }

    private BiomeData nullIfNotAllowed(BiomeData biomeData) {
        return isAllowed(biomeData) ? biomeData : null;
    }

    private PickableBiome create(BiomeData biomeData) {
        if (biomeData == null) return null;
        PickableBiome e = registeredBiomes.get(biomeData);

        //the current instance is only a temporary object which we can replace with
        //real one now
        if (e != null && e.biomeData.isTemp() && !biomeData.isTemp()) {
            registeredBiomes.remove(e);
            e = null;
        }

        if (e != null) return e;
        return new PickableBiome(biomeData);
    }

    public void addBiome(BiomeData biome) {
        if (isAllowed(biome))
            biomes.add(create(biome));
    }

    public PickableBiome getBiome(WorldgenRandom random) {
        return tree.getRandomValue(random);
    }

    public boolean isEmpty() {
        return biomes.isEmpty();
    }

    public boolean hasSelectableBiome(Predicate<Holder<Biome>> predicate) {
        return biomes.stream()
                     .filter(biome -> biome.isValid)
                     .map(biome -> biome.biome)
                     .anyMatch(predicate);
    }

    public void rebuild() {
        final RandomizedWeightedList<PickableBiome> list = new RandomizedWeightedList<>();

        biomes.stream()
              .filter(biome -> biome.isValid)
              .sorted(Comparator.comparing(biome -> biome.biomeData, BY_BIOME_ID))
              .forEach(biome -> list.add(biome, biome.biomeData.genChance()));

        //no Biomes? Make sure we add at least one, otherwise bad things will happen
        if (list.isEmpty()) {
            list.add(fallbackBiome, 1);
        }

        //make sure we load all subBiomes as well
        if (WorldState.allStageRegistryAccess() != null) {
            ;
            final int beforeSize = registeredBiomes.size();
            final ArrayList<PickableBiome> beforeList = new ArrayList<>(registeredBiomes.values());
            for (PickableBiome builtBiome : beforeList) {
                consumeSubBiomesForSource(
                        builtBiome.biomeData,
                        (biomeData, weight) -> {
                            PickableBiome subBiome = create(nullIfNotAllowed(biomeData));
                            if (subBiome != null) builtBiome.subbiomes.add(subBiome, weight);
                        }
                );
            }

            if (registeredBiomes.size() != beforeSize) {
                LibWoverWorldGenerator.C.log.verbose("Added " + (registeredBiomes.size() - beforeSize) + " Biomes");

                for (PickableBiome builtBiome : new ArrayList<>(registeredBiomes.values())) {
                    if (!beforeList.contains(builtBiome)) {
                        LibWoverWorldGenerator.C.log.verbose(" - " + builtBiome.biomeData.biomeKey.location() + ", subbiomes=" + builtBiome.subbiomes.size());
                    }
                }
            }
        }

        //we do not actually want the list, but the search tree for it
        regions = null;
        if (registeredBiomes.values().stream().anyMatch(biome -> biome.sizeMultiplier != 1.0f)) {
            BiomeRegionSampler<PickableBiome> sampler = regionSampler(list);
            boolean customSize = sampler.hasCustomSize();
            for (PickableBiome biome : registeredBiomes.values()) {
                biome.subRegions = regionSampler(biome.subbiomes);
                customSize |= biome.subRegions.hasCustomSize();
            }
            if (customSize) regions = sampler;
        }
        tree = list.buildSearchTree();
    }

    public class PickableBiome {
        public final BiomeData biomeData;
        public final Holder<Biome> biome;

        private final RandomizedWeightedList<PickableBiome> subbiomes;
        public final PickableBiome edge;
        public final PickableBiome parent;
        public final boolean isValid;
        public final int edgeSize;
        public final boolean isVertical;

        public final float sizeMultiplier;
        private BiomeRegionSampler<PickableBiome> subRegions;

        private PickableBiome sampleSubBiome(long seed, double x, double z, boolean hexagonal) {
            return subRegions == null ? this : subRegions.sample(seed ^ 0x36FAC798AB3DF637L, x * 4, z * 4, hexagonal, this);
        }

        private PickableBiome(BiomeData biomeData) {
            registeredBiomes.put(biomeData, this);

            this.biomeData = biomeData;
            this.sizeMultiplier = biomeData instanceof WoverBiomeData data ? data.horizontalSizeMultiplier() : 1.0f;

            this.biome = (biomeRegistry != null) ? biomeRegistry.getOrThrow(biomeData.biomeKey) : null;
            this.isValid = biome != null && biome.isBound();

            this.subbiomes = new RandomizedWeightedList<>();

            if (biomeData instanceof WoverBiomeData wData) {
                subbiomes.add(this, wData.genChance);
                edge = create(nullIfNotAllowed(wData.getEdgeData()));
                parent = create(nullIfNotAllowed(wData.getParentData()));
                edgeSize = wData.edgeSize;
                isVertical = wData.vertical;
            } else {
                subbiomes.add(this, 1.0f);
                edge = null;
                parent = null;
                edgeSize = 0;
                isVertical = false;
            }
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            PickableBiome entry = (PickableBiome) o;
            return biomeData.equals(entry.biomeData);
        }

        @Override
        public int hashCode() {
            return Objects.hash(biomeData);
        }

        public PickableBiome getSubBiome(WorldgenRandom random) {
            return subbiomes.getRandomValue(random);
        }

        public PickableBiome getEdge() {
            return edge;
        }

        public PickableBiome getParentBiome() {
            return parent;
        }

        public boolean isSame(PickableBiome e) {
            return biomeData.isSame(e.biomeData);
        }

        @Override
        public String toString() {
            return "PickableBiome{" +
                    "key=" + biomeData.biomeKey.location() +
                    ", alternatives=" + subbiomes.size() +
                    ", edge=" + (edge != null ? edge.biomeData.biomeKey.location() : "null") +
                    ", parent=" + (parent != null ? parent.biomeData.biomeKey.location() : "null") +
                    ", isValid=" + isValid +
                    '}';
        }
    }

    @Override
    public String toString() {
        return "BiomePicker{" +
                "biomes=" + biomes.size() + " (" + registeredBiomes.size() + ")" +
                ", biomeRegistry=" + biomeRegistry +
                ", type=" + super.toString() +
                '}';
    }


    public static @Nullable Holder<Biome> getBiomeAt(WorldGenLevel world, BlockPos testPos) {
        final ChunkPos chunkPos = new ChunkPos(testPos);
        final ChunkAccess chunk = world.getChunkSource().getChunk(chunkPos.x, chunkPos.z, ChunkStatus.BIOMES, false);
        if (chunk != null) {
            return chunk.getNoiseBiome(
                    QuartPos.fromBlock(testPos.getX()),
                    QuartPos.fromBlock(testPos.getY()),
                    QuartPos.fromBlock(testPos.getZ())
            );
        } else {
            return null;
        }
    }
}
