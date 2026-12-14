package org.betterx.wover.generator.impl.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;

public final class BiolithBiomeSourceCompat {
    private static final String BIOME_SOURCE_INTERFACE =
            "com.terraformersmc.biolith.impl.biome.InterfaceBiomeSource";

    private BiolithBiomeSourceCompat() {
    }

    public static @Nullable BiomeSource createSource(
            RegistryAccess registries, Holder<DimensionType> dimensionType, ResourceKey<LevelStem> dimension
    ) {
        if (!LevelStem.NETHER.equals(dimension)) return null;

        Class<?> biolithBiomeSource;
        try {
            biolithBiomeSource = Class.forName(BIOME_SOURCE_INTERFACE);
        } catch (ClassNotFoundException ignored) {
            return null;
        }

        // Biolith instruments the vanilla sources, so keep its climate selection separate from WoVer's.
        BiomeSource source = MultiNoiseBiomeSource.createFromPreset(
                registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                        .getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER));
        try {
            biolithBiomeSource.getMethod("biolith$setDimensionType", Holder.class).invoke(source, dimensionType);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException("Biolith could not initialize biome placement for " + dimension,
                    exception.getCause());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not initialize Biolith biome placement for " + dimension, exception);
        }
        return source;
    }
}
