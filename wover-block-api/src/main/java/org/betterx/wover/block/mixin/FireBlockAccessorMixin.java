package org.betterx.wover.block.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FireBlock.class)
public interface FireBlockAccessorMixin {
    @Invoker("getBurnOdds")
    int wover$getBurnOdds(BlockState state);

    @Invoker("setFlammable")
    void wover$setFlammable(Block block, int igniteOdds, int burnOdds);
}
