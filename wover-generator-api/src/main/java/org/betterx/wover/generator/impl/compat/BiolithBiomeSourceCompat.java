package org.betterx.wover.generator.impl.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;

public final class BiolithBiomeSourceCompat {
    private BiolithBiomeSourceCompat() {
    }

    public static @Nullable BiomeSource createEndSource(RegistryAccess registries, Holder<DimensionType> dimensionType) {
        Class<?> biolithBiomeSource;
        try {
            biolithBiomeSource = Class.forName("com.terraformersmc.biolith.impl.biome.InterfaceBiomeSource");
        } catch (ClassNotFoundException ignored) {
            return null;
        }

        // This vanilla source runs Biolith's End placement against the world's climate sampler.
        BiomeSource source = TheEndBiomeSource.create(registries.lookupOrThrow(Registries.BIOME));
        try {
            biolithBiomeSource.getMethod("biolith$setDimensionType", Holder.class).invoke(source, dimensionType);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException("Biolith rejected the End biome source", exception.getCause());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not initialize Biolith End biome placement", exception);
        }
        return source;
    }
}
