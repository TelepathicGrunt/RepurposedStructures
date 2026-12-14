package com.telepathicgrunt.repurposedstructures.world.processors;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.telepathicgrunt.repurposedstructures.modinit.RSProcessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * For fixing https://bugs.mojang.com/browse/MC-213695 bug
 */
public class ForcePlaceBlocksProcessor implements StructureProcessor {

    public static final MapCodec<ForcePlaceBlocksProcessor> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("force_place_blocks").orElse(new ArrayList<>()).xmap(HashSet::new, ArrayList::new).forGetter(config -> config.forcePlaceBlocks)
    ).apply(instance, instance.stable(ForcePlaceBlocksProcessor::new)));

    private final HashSet<Block> forcePlaceBlocks;

    public ForcePlaceBlocksProcessor(HashSet<Block> forcePlaceBlocks) {
        this.forcePlaceBlocks = forcePlaceBlocks;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo structureBlockInfoWorld, StructurePlaceSettings structurePlacementData) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos().set(structureBlockInfoWorld.pos());
        if (forcePlaceBlocks.contains(structureBlockInfoWorld.state().getBlock())) {
            level.getChunk(mutable).setBlockState(mutable, structureBlockInfoWorld.state(), Block.UPDATE_CLIENTS);
            return null;
        }

        return structureBlockInfoWorld;
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
        return RSProcessors.FORCE_PLACE_BLOCKS_PROCESSOR.get();
    }
}
