package org.betterx.wover.poi.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiSection;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(PoiManager.class)
public abstract class PoiManagerMixin {
    @ModifyExpressionValue(
            method = "checkConsistencyWithBlocks",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/village/poi/PoiManager;getOrLoad(J)Ljava/util/Optional;")
    )
    private Optional<PoiSection> wover_removeLegacyBedFootHomes(
            Optional<PoiSection> stored, SectionPos sectionPos, LevelChunkSection blocks
    ) {
        stored.ifPresent(section -> {
            var invalidHomes = section.getRecords(type -> type.is(PoiTypes.HOME), PoiManager.Occupancy.ANY)
                    .map(PoiRecord::getPos)
                    .filter(pos -> {
                        var state = blocks.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
                        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.FOOT
                                && PoiTypes.forState(state).filter(type -> type.is(PoiTypes.HOME)).isEmpty();
                    })
                    .toList();
            invalidHomes.forEach(section::remove);
        });
        return stored;
    }
}
