package org.betterx.wover.generator.api.biomesource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A seed-stable weighted pick in map coordinates, with a separate cell scale for each biome. */
final class BiomeRegionSampler<T> {
    private final List<Region<T>> regions = new ArrayList<>();

    void add(T biome, String id, double weight, float size) {
        if (Double.isFinite(weight) && weight > 0) {
            regions.add(new Region<>(biome, id, salt(id), weight, size));
        }
    }

    void finish() {
        regions.sort(Comparator.comparing(Region::id));
    }

    boolean hasCustomSize() {
        return regions.stream().anyMatch(region -> region.size() != 1.0f);
    }

    T sample(long seed, double x, double z, boolean hexagonal, T fallback) {
        if (regions.size() == 1) {
            return regions.get(0).biome();
        }
        double best = Double.POSITIVE_INFINITY;
        T selected = fallback;
        for (Region<T> region : regions) {
            double px = x / region.size();
            double pz = z / region.size();
            long cellZ = (long) Math.floor(pz);
            long cellX = (long) Math.floor(px);
            if (hexagonal) {
                double offset = (cellZ & 1) * 0.5;
                cellX = (long) Math.floor(px + offset);
                double dx = px + offset - cellX - 0.5;
                double dz = pz - cellZ - 0.5;
                if (Math.abs(dz) > (1.0 - Math.abs(dx)) / 1.5) {
                    cellX = (long) Math.floor(px + 0.5 - offset);
                    cellZ += dz < 0 ? -1 : 1;
                }
            }

            long bits = mix(seed ^ region.salt() ^ mix(cellX * 0x9E3779B97F4A7C15L + cellZ * 0xD1B54A32D192ED03L));
            double uniform = ((bits >>> 12) + 0.5) * 0x1.0p-52;
            // Independent exponential scores give a selection probability proportional to weight.
            double score = -Math.log(uniform) / region.weight();
            if (score < best) {
                best = score;
                selected = region.biome();
            }
        }
        return selected;
    }

    private static long salt(String id) {
        long result = 0xcbf29ce484222325L;
        for (int i = 0; i < id.length(); i++) {
            result = (result ^ id.charAt(i)) * 0x100000001b3L;
        }
        return mix(result);
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }

    private record Region<T>(T biome, String id, long salt, double weight, float size) {}
}
