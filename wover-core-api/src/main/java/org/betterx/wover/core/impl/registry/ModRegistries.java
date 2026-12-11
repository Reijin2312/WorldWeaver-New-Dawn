package org.betterx.wover.core.impl.registry;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Shares one monitor because creating a block registry also looks up the item registry. */
public final class ModRegistries {
    private ModRegistries() {
    }

    public static synchronized <K, V> V getOrCreate(
            Map<K, V> registries, K key, Function<? super K, ? extends V> factory
    ) {
        return registries.computeIfAbsent(key, factory);
    }

    public static synchronized <V> List<V> snapshot(Map<?, V> registries) {
        return List.copyOf(registries.values());
    }
}
