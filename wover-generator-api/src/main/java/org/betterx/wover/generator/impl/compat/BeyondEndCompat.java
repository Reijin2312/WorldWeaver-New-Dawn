package org.betterx.wover.generator.impl.compat;

import com.thebeyond.api.worldgen.BeyondEndBiomeSourceApi;
import org.betterx.wover.biome.api.data.BiomeData;
import org.betterx.wover.biome.api.data.BiomeDataRegistry;
import org.betterx.wover.common.generator.api.chunkgenerator.RebuildableFeaturesPerStep;
import org.betterx.wover.tag.api.predefined.CommonBiomeTags;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class BeyondEndCompat {
    private BeyondEndCompat() {
    }

    public static boolean ownsEnd(ChunkGenerator generator) {
        return generator.getBiomeSource() instanceof BeyondEndBiomeSourceApi;
    }

    public static void addBetterEndBiomes(RegistryAccess registries) {
        LevelStem end = registries.registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.END);
        if (end == null || !(end.generator().getBiomeSource() instanceof BeyondEndBiomeSourceApi beyond)) return;

        var biomes = registries.registryOrThrow(Registries.BIOME);
        var data = registries.registryOrThrow(BiomeDataRegistry.BIOME_DATA_REGISTRY);
        List<Holder<Biome>> candidates = data.stream()
                .filter(entry -> entry.biomeKey.location().getNamespace().equals("betterend"))
                .filter(BiomeData::isEnabled)
                .map(entry -> entry.biomeKey)
                .distinct()
                .sorted(Comparator.comparing(key -> key.location()))
                .map(biomes::getHolder)
                .flatMap(Optional::stream)
                .filter(holder -> holder.is(CommonBiomeTags.IS_END_LAND)
                        || holder.is(CommonBiomeTags.IS_END_HIGHLAND)
                        || holder.is(CommonBiomeTags.IS_END_MIDLAND)
                        || holder.is(CommonBiomeTags.IS_END_BARRENS))
                .map(holder -> (Holder<Biome>) holder)
                .toList();
        if (beyond.injectBiomesIntoTaintedPool(candidates) > 0
                && end.generator() instanceof RebuildableFeaturesPerStep<?> rebuildable) {
            rebuildable.wover_rebuildFeaturesPerStep();
        }
    }
}
