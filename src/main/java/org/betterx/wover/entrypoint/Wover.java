package org.betterx.wover.entrypoint;

import org.betterx.wover.common.generator.api.chunkgenerator.RebuildableFeaturesPerStep;
import org.betterx.wover.core.api.ModCore;
import org.betterx.wover.core.impl.registry.ModCoreImpl;
import org.betterx.wover.ui.api.VersionChecker;

import net.minecraft.server.level.ServerLevel;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

@Mod("wover")
public class Wover {
    public static final ModCore C = ModCoreImpl.GLOBAL_MOD;

    public Wover(IEventBus modEventBus) {
        C.registerDatapackListener(modEventBus);
        org.betterx.wover.block.api.BlockRegistry.hook(modEventBus);
        org.betterx.wover.item.api.ItemRegistry.hook(modEventBus);
        VersionChecker.registerMod(C);

        new LibWoverCommon(modEventBus);
        new LibWoverCore(modEventBus);
        new LibWoverMath(modEventBus);
        new LibWoverDatagen(modEventBus);
        new LibWoverEvents(modEventBus);
        new LibWoverUi(modEventBus);
        new LibWoverTag(modEventBus);
        new LibWoverItem(modEventBus);
        new LibWoverBlock(modEventBus);
        new LibWoverRecipe(modEventBus);
        new LibWoverWorldPreset(modEventBus);
        new LibWoverSurface(modEventBus);
        new LibWoverStructure(modEventBus);
        new LibWoverFeature(modEventBus);
        new LibWoverBiome(modEventBus);
        new LibWoverWorldGenerator(modEventBus);
        new LibWoverPottable(modEventBus);

        // Terra-Diffusion replaces placed-feature values during LevelEvent.Load. ChunkGenerator's
        // feature index is memoized before that event, so rebuild it after Terra-Diffusion finishes.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Wover::afterLevelLoad);
    }

    private static void afterLevelLoad(LevelEvent.Load event) {
        if (!ModList.get().isLoaded("terra_diffusion")
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        final var generator = level.getChunkSource().getGenerator();
        if (generator instanceof RebuildableFeaturesPerStep<?> rebuildable) {
            rebuildable.wover_rebuildFeaturesPerStep();
            C.log.info("Rebuilt feature indices after Terra-Diffusion initialized {}", level.dimension().location());
        }
    }
}
