package org.betterx.wover.generator.api.biomesource;

import java.util.Random;

public final class BiomeRegionSamplerTest {
    private static final long SEED = 4359651L;

    public static void main(String[] args) {
        for (boolean hexagonal : new boolean[]{false, true}) {
            weightChangesCoverage(hexagonal);
            largerBiomesAreMoreCoherent(hexagonal);
            samplingIsOrderIndependent(hexagonal);
        }
    }

    private static void weightChangesCoverage(boolean hexagonal) {
        BiomeRegionSampler<String> original = sampler(1.0, 1.0f);
        BiomeRegionSampler<String> weighted = sampler(3.0, 1.0f);
        check(!original.hasCustomSize(), "Neutral sizes should use the existing biome map");
        Random random = new Random(SEED);
        int originalHits = 0;
        int weightedHits = 0;
        for (int i = 0; i < 10_000; i++) {
            double x = random.nextDouble() * 2_000 - 1_000;
            double z = random.nextDouble() * 2_000 - 1_000;
            boolean originalHit = sample(original, x, z, hexagonal);
            boolean weightedHit = sample(weighted, x, z, hexagonal);
            if (originalHit) originalHits++;
            if (weightedHit) weightedHits++;
            check(!originalHit || weightedHit, "Increasing the weight can only add coverage");
        }
        check(originalHits > 4_700 && originalHits < 5_300, "Equal biome weights should have similar coverage");
        check(weightedHits > 7_200 && weightedHits < 7_800, "A 3:1 ratio should cover about 75 percent");
    }

    private static void largerBiomesAreMoreCoherent(boolean hexagonal) {
        BiomeRegionSampler<String> small = sampler(1.0, 0.25f);
        BiomeRegionSampler<String> large = sampler(1.0, 4.0f);
        check(small.hasCustomSize() && large.hasCustomSize(), "Custom sizes should select the scaled map");
        Random random = new Random(SEED);
        int smallHits = 0;
        int largeHits = 0;
        int smallPairs = 0;
        int largePairs = 0;
        for (int i = 0; i < 10_000; i++) {
            double x = random.nextDouble() * 2_000 - 1_000;
            double z = random.nextDouble() * 2_000 - 1_000;
            if (sample(small, x, z, hexagonal)) {
                smallHits++;
                if (sample(small, x + 0.5, z, hexagonal)) smallPairs++;
            }
            if (sample(large, x, z, hexagonal)) {
                largeHits++;
                if (sample(large, x + 0.5, z, hexagonal)) largePairs++;
            }
        }
        check(Math.abs(smallHits - largeHits) < 400, "Size should have little effect on total biome coverage");
        check(largePairs / (double) largeHits - smallPairs / (double) smallHits > 0.07,
                "Neighboring columns should share a larger biome more often");
    }

    private static void samplingIsOrderIndependent(boolean hexagonal) {
        BiomeRegionSampler<String> original = sampler(2.0, 1.5f);
        BiomeRegionSampler<String> reversed = new BiomeRegionSampler<>();
        reversed.add("other", "test:other", 1.0, 1.0f);
        reversed.add("target", "test:target", 2.0, 1.5f);
        reversed.add("excluded", "test:excluded", 0.0, 4.0f);
        reversed.finish();
        for (int x = -64; x <= 64; x++) {
            for (int z = 64; z >= -64; z--) {
                String actual = reversed.sample(SEED, x / 7.0, z / 7.0, hexagonal, "fallback");
                String expected = original.sample(SEED, x / 7.0, z / 7.0, hexagonal, "fallback");
                check(expected.equals(actual), "Selection changed with registration order or included zero weight");
            }
        }
    }

    private static BiomeRegionSampler<String> sampler(double weight, float size) {
        BiomeRegionSampler<String> sampler = new BiomeRegionSampler<>();
        sampler.add("target", "test:target", weight, size);
        sampler.add("other", "test:other", 1.0, 1.0f);
        sampler.finish();
        return sampler;
    }

    private static boolean sample(BiomeRegionSampler<String> sampler, double x, double z, boolean hexagonal) {
        return "target".equals(sampler.sample(SEED, x, z, hexagonal, "fallback"));
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
