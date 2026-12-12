package com.telepathicgrunt.repurposedstructures.world.processors;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.telepathicgrunt.repurposedstructures.modinit.RSProcessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * RUN ONLY AFTER THE NBT PIECE IS PLACED INTO THE WORLD
 */
public class WallVinePostProcessor implements StructureProcessor {
    public static final MapCodec<WallVinePostProcessor> CODEC = Codec.FLOAT.fieldOf("probability")
            .xmap(WallVinePostProcessor::new, (wallVinePostProcessor) -> wallVinePostProcessor.probability);

    private final float probability;
    public WallVinePostProcessor(float probability) {
        this.probability = probability;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo structureBlockInfoWorld, StructurePlaceSettings structurePlacementData) {
        // Place vines only in air space
        if (structureBlockInfoWorld.state().isAir()) {
            RandomSource random = structurePlacementData.getRandom(structureBlockInfoWorld.pos());
            if (random.nextFloat() >= probability) {
                return structureBlockInfoWorld;
            }

            ChunkAccess centerChunk = level.getChunk(structureBlockInfoWorld.pos());
            BlockState centerState = centerChunk.getBlockState(structureBlockInfoWorld.pos());
            if (centerState.isAir()) {

                BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
                for(Direction facing : Direction.Plane.HORIZONTAL) {

                    mutable.set(structureBlockInfoWorld.pos()).move(facing);
                    BlockState worldState = level.getChunk(mutable).getBlockState(mutable);

                    // Vines only get placed facing the side of 1 full block.
                    if(!worldState.is(Blocks.SPAWNER) && Block.isFaceFull(worldState.getCollisionShape(level, targetPosition), facing.getOpposite())) {
                        BlockState vineBlock = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(facing), true);
                        centerChunk.setBlockState(structureBlockInfoWorld.pos(), vineBlock, Block.UPDATE_CLIENTS);
                        break;
                    }
                }
            }
        }
        return structureBlockInfoWorld;
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
        return RSProcessors.WALL_VINE_POST_PROCESSOR.get();
    }
}
