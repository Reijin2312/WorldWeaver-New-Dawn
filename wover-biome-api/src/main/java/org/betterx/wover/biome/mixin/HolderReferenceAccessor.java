package org.betterx.wover.biome.mixin;

import java.util.Collection;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import net.minecraft.core.Holder.Reference;
import net.minecraft.tags.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Reference.class})
public interface HolderReferenceAccessor<T> {
   @Accessor("tags")
   ReferenceSet<TagKey<T>> wover_getTags();

   @Invoker("bindTags")
   void wover_bindTags(Collection<TagKey<T>> tags);
}
