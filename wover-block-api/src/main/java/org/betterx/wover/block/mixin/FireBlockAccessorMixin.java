package org.betterx.wover.block.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FireBlock.class)
public interface FireBlockAccessorMixin {
    @Accessor("burnOdds")
    Object2IntMap<Block> wover$getBurnOdds();

    @Invoker("setFlammable")
    void wover$setFlammable(Block block, int igniteOdds, int burnOdds);
}
