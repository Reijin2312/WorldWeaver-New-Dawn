package org.betterx.wover.core.impl.registry;

import net.minecraft.core.HolderGetter;

public interface RegistryLoadTaskContextHolder {
    void wover_setRegistryInfoLookup(HolderGetter.Provider registryInfoLookup);
}
