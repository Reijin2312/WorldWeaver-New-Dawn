package org.betterx.wover.structure.mixin;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = StructureTemplateManager.class, remap = false)
public abstract class StructureTemplateManagerMixin {
    @Unique
    private long wover$templateCacheGeneration;

    @Redirect(method = "get", at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object wover$loadTemplateOutsideCache(Map<Identifier, Optional<StructureTemplate>> cache,
                                                 Object key, Function<Identifier, Optional<StructureTemplate>> loader) {
        Identifier id = (Identifier) key;
        while (true) {
            long generation;
            synchronized (cache) {
                Optional<StructureTemplate> cached = cache.get(id);
                if (cached != null) return cached;
                generation = wover$templateCacheGeneration;
            }

            // DataFixer can run another chunk worker while waiting on a rewrite.
            Optional<StructureTemplate> loaded = loader.apply(id);
            synchronized (cache) {
                if (generation == wover$templateCacheGeneration) {
                    Optional<StructureTemplate> existing = cache.putIfAbsent(id, loaded);
                    return existing == null ? loaded : existing;
                }
            }
        }
    }

    @Redirect(method = "onResourceManagerReload", at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V"))
    private void wover$clearTemplateCache(Map<?, ?> cache) {
        synchronized (cache) {
            cache.clear();
            wover$templateCacheGeneration++;
        }
    }

    @Redirect(method = "remove", at = @At(value = "INVOKE", target = "Ljava/util/Map;remove(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object wover$removeTemplate(Map<?, ?> cache, Object id) {
        synchronized (cache) {
            Object removed = cache.remove(id);
            wover$templateCacheGeneration++;
            return removed;
        }
    }
}
