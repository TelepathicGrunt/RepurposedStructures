package com.telepathicgrunt.repurposedstructures.world.processors;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.telepathicgrunt.repurposedstructures.modinit.RSProcessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceCrystalBlock;
import net.minecraft.world.level.block.IcicleBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RUN ONLY AFTER THE NBT PIECE IS PLACED INTO THE WORLD
 */
public class IciclePostProcessor implements StructureProcessor {

    public static final MapCodec<IciclePostProcessor> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(
                Codec.FLOAT.fieldOf("probability").stable().forGetter((iciclePostProcessor) -> iciclePostProcessor.probability),
                Codec.intRange(1, 200).fieldOf("maxLength").forGetter(iciclePostProcessor -> iciclePostProcessor.maxLength))
        .apply(instance, instance.stable(IciclePostProcessor::new)));

    private final float probability;
    private final int maxLength;
    public IciclePostProcessor(float probability, int maxLength) {
        this.probability = probability;
        this.maxLength = maxLength;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo structureBlockInfoWorld, StructurePlaceSettings structurePlacementData) {
        // Place icicle only in air space
        if (structureBlockInfoWorld.state().isAir()) {

            RandomSource random = structurePlacementData.getRandom(structureBlockInfoWorld.pos());
            if (random.nextFloat() >= probability) {
                return structureBlockInfoWorld;
            }

            BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
            mutable.set(structureBlockInfoWorld.pos());

            random.setSeed(mutable.asLong() * mutable.getY());
            ChunkAccess centerChunk = level.getChunk(mutable);
            BlockState centerState = centerChunk.getBlockState(mutable);
            BlockPos abovePos = mutable.above();
            BlockState aboveState = centerChunk.getBlockState(abovePos);

            if (Block.isFaceFull(aboveState.getCollisionShape(level, abovePos), Direction.DOWN)) {
                int icicleLength = random.nextInt(maxLength);

                for (int i = 0; i <= icicleLength && centerState.isAir(); i++) {
                    if (icicleLength == 0 && random.nextFloat() < 0.8f) {
                        level.getChunk(mutable).setBlockState(mutable, Blocks.ICE_CRYSTAL.defaultBlockState().setValue(IceCrystalBlock.FACING, Direction.DOWN), Block.UPDATE_CLIENTS);
                    }
                    else {
                        level.getChunk(mutable).setBlockState(
                                mutable,
                                Blocks.ICICLE.defaultBlockState()
                                        .setValue(IcicleBlock.TIP_DIRECTION, Direction.DOWN)
                                        .setValue(BlockStateProperties.ATTACHED, i == 0)
                                        .setValue(IcicleBlock.THICKNESS,
                                                i == icicleLength ? SpeleothemThickness.TIP :
                                                (i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE)),
                                Block.UPDATE_CLIENTS);
                    }

                    mutable.move(Direction.DOWN);
                    centerState = centerChunk.getBlockState(mutable);
                }
            }
        }
        return structureBlockInfoWorld;
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
        return RSProcessors.ICICLE_POST_PROCESSOR.get();
    }
}
