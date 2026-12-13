package com.telepathicgrunt.repurposedstructures.world.features;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceCrystalBlock;
import net.minecraft.world.level.block.IcicleBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;


public record StructureIcicle(
        int attempts,
        float chanceOfCrystal,
        int length,
        int xzRange,
        int heightRange
) implements Feature {

    public static final MapCodec<StructureIcicle> CODEC = RecordCodecBuilder.<StructureIcicle>mapCodec((structureVineInstance) -> structureVineInstance.group(
                    Codec.intRange(1, 1000000).fieldOf("attempts").forGetter(structureVine -> structureVine.attempts),
                    Codec.floatRange(0, 1).fieldOf("chanceOfCrystal").forGetter(structureVine -> structureVine.chanceOfCrystal),
                    Codec.intRange(1, 200).fieldOf("length").forGetter(structureVine -> structureVine.length),
                    Codec.intRange(1, 200).fieldOf("xz_range").forGetter(structureVine -> structureVine.xzRange),
                    Codec.intRange(1, 200).fieldOf("height_range").orElse(5).forGetter(structureVine -> structureVine.heightRange)
            ).apply(structureVineInstance, StructureIcicle::new))
            .validate((structureVine) -> structureVine.heightRange <= 0 ?
                    DataResult.error(() -> "height must be greater than 0") : DataResult.success(structureVine));

    @Override
    public MapCodec<StructureIcicle> codec() {
        return CODEC;
    }

    @Override
    public boolean place(final WorldGenLevel level, final ChunkGenerator chunkGenerator, final RandomSource random, final BlockPos origin) {

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int attempt = 0; attempt < attempts; attempt++) {
            mutable.set(origin).move(
                    random.nextInt((xzRange * 2) + 1) - xzRange,
                    random.nextInt(heightRange) - 1,
                    random.nextInt((xzRange * 2) + 1) - xzRange
            );

            if (!level.isEmptyBlock(mutable)) {
                continue;
            }

            ChunkAccess centerChunk = level.getChunk(mutable);
            BlockState centerState = centerChunk.getBlockState(mutable);
            BlockPos abovePos = mutable.above();
            BlockState aboveState = centerChunk.getBlockState(abovePos);

            int maxLength = length - random.nextInt(length);

            if (Block.isFaceFull(aboveState.getCollisionShape(level, abovePos), Direction.DOWN)) {
                if (random.nextFloat() < chanceOfCrystal) {
                    level.getChunk(mutable).setBlockState(
                            mutable,
                            Blocks.ICE_CRYSTAL.defaultBlockState().setValue(IceCrystalBlock.FACING, Direction.DOWN),
                            Block.UPDATE_CLIENTS);
                    continue;
                }

                int icicleLength = random.nextInt(maxLength);

                for (int i = 0; i <= icicleLength && centerState.isAir(); i++) {
                    level.getChunk(mutable).setBlockState(
                            mutable,
                            Blocks.ICICLE.defaultBlockState()
                                    .setValue(IcicleBlock.TIP_DIRECTION, Direction.DOWN)
                                    .setValue(BlockStateProperties.ATTACHED, i == 0)
                                    .setValue(IcicleBlock.THICKNESS,
                                            i == icicleLength ? SpeleothemThickness.TIP :
                                                    (i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE)),
                            Block.UPDATE_CLIENTS);

                    mutable.move(Direction.DOWN);
                    centerState = centerChunk.getBlockState(mutable);
                }
            }
        }

        return true;
    }
}