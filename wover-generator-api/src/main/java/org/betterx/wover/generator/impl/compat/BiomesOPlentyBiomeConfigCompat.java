package org.betterx.wover.generator.impl.compat;

import org.betterx.wover.core.api.IntegrationCore;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Predicate;

public final class BiomesOPlentyBiomeConfigCompat {
    private static final String MOD_ID = "biomesoplenty";

    private BiomesOPlentyBiomeConfigCompat() {
    }

    public static Predicate<ResourceKey<Biome>> enabledBiomes() {
        if (!IntegrationCore.hasMod(MOD_ID)) return key -> true;

        final Method isBiomeEnabled;
        try {
            isBiomeEnabled = Class.forName("biomesoplenty.init.ModConfig")
                    .getMethod("isBiomeEnabled", ResourceKey.class);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to read Biomes O' Plenty biome toggles", e);
        }

        return key -> {
            if (!MOD_ID.equals(key.identifier().getNamespace())) return true;

            try {
                return (boolean) isBiomeEnabled.invoke(null, key);
            } catch (InvocationTargetException e) {
                throw new IllegalStateException("Unable to read Biomes O' Plenty biome toggle for " + key, e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Unable to read Biomes O' Plenty biome toggle for " + key, e);
            }
        };
    }
}
