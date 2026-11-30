package org.betterx.wover.entrypoint;

import org.betterx.wover.common.generator.api.chunkgenerator.RebuildableFeaturesPerStep;
import org.betterx.wover.core.api.ModCore;
import org.betterx.wover.core.impl.registry.ModCoreImpl;
import org.betterx.wover.ui.api.VersionChecker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.resources.ResourceLocation;

public class Wover implements ModInitializer {
    public static final ModCore C = ModCoreImpl.GLOBAL_MOD;
    private static final ResourceLocation AFTER_FEATURE_REWRITES = C.mk("after_feature_rewrites");

    @Override
    public void onInitialize() {
        VersionChecker.registerMod(C);

        // Terra-Diffusion replaces placed-feature values in the default world-load phase. Run in
        // a later phase so ChunkGenerator's identity-based feature index sees those replacements.
        ServerWorldEvents.LOAD.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_FEATURE_REWRITES);
        ServerWorldEvents.LOAD.register(AFTER_FEATURE_REWRITES, (server, level) -> {
            if (!FabricLoader.getInstance().isModLoaded("terra_diffusion")) return;

            final var generator = level.getChunkSource().getGenerator();
            if (generator instanceof RebuildableFeaturesPerStep<?> rebuildable) {
                rebuildable.wover_rebuildFeaturesPerStep();
                C.log.info(
                        "Rebuilt feature indices after Terra-Diffusion initialized {}",
                        level.dimension().location()
                );
            }
        });
    }
}
