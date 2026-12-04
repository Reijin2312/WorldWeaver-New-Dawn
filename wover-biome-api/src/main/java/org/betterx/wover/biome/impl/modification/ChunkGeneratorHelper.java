package org.betterx.wover.biome.impl.modification;

import org.betterx.wover.biome.mixin.ChunkGeneratorAccessor;
import org.betterx.wover.entrypoint.LibWoverBiome;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;

import net.neoforged.neoforge.common.util.Lazy;

import java.util.List;

public class ChunkGeneratorHelper {
    public static void rebuildFeaturesPerStep(ChunkGenerator generator, BiomeSource biomeSource) {
        if (generator instanceof ChunkGeneratorAccessor accessor) {
            accessor.wover_setFeaturesPerStep(Lazy.of(() -> {
                try {
                    return FeatureSorter.buildFeaturesPerStep(
                            List.copyOf(biomeSource.possibleBiomes()),
                            biome -> biome.value().getGenerationSettings().features(),
                            true
                    );
                } catch (IllegalStateException failure) {
                    try {
                        LibWoverBiome.C.LOG.error("Failed to rebuild features per step", failure);
                        logFeatureOrder(biomeSource, failure.getMessage());
                    } catch (RuntimeException diagnosticFailure) {
                        if (diagnosticFailure != failure) {
                            failure.addSuppressed(diagnosticFailure);
                        }
                    }
                    throw failure;
                }
            }));
        }
    }

    private static void logFeatureOrder(BiomeSource biomeSource, String message) {
        for (Holder<Biome> biome : biomeSource.possibleBiomes()) {
            var id = biome.unwrapKey().map(key -> key.identifier().toString());
            if (id.isPresent() && message != null && !message.contains(id.get())) continue;

            LibWoverBiome.C.LOG.verbose(id.orElse("<inline biome>"));
            var features = biome.value().getGenerationSettings().features();
            for (int step = 0; step < features.size(); step++) {
                LibWoverBiome.C.LOG.verbose("  -------" + step + "-------");
                for (var feature : features.get(step)) {
                    LibWoverBiome.C.LOG.verbose("    + " + feature.unwrapKey()
                            .map(key -> key.identifier().toString())
                            .orElse("<inline placed feature>"));
                }
            }
        }
    }
}
