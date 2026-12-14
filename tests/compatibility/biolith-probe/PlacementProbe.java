package audit;

import com.terraformersmc.biolith.api.biome.BiomePlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.fml.common.Mod;

@Mod("biolith_placement_probe")
public final class PlacementProbe {
    public PlacementProbe() {
        BiolithPlacement.register();
    }

    private static class BiolithPlacement {
        static void register() {
            BiomePlacement.replaceOverworld(Biomes.PLAINS, probe("overworld"), 1.0);
            BiomePlacement.replaceNether(Biomes.NETHER_WASTES, probe("the_nether"), 1.0);
            BiomePlacement.replaceEnd(Biomes.END_HIGHLANDS, probe("the_end"), 1.0);
        }

        static ResourceKey<Biome> probe(String dimension) {
            return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("audit", dimension));
        }
    }
}
