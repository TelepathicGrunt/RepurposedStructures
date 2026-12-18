package com.telepathicgrunt.repurposedstructures.world.structures;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.telepathicgrunt.repurposedstructures.RepurposedStructures;
import com.telepathicgrunt.repurposedstructures.modinit.RSStructures;
import com.telepathicgrunt.repurposedstructures.utils.GeneralUtils;
import com.telepathicgrunt.repurposedstructures.world.structures.codecs.YRangeAllowance;
import com.telepathicgrunt.repurposedstructures.world.structures.pieces.PieceLimitedJigsawManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;


public class MineshaftEndStructure extends Structure {

    public static final MapCodec<MineshaftEndStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            MineshaftEndStructure.settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            Codec.intRange(0, 30).fieldOf("size").forGetter(structure -> structure.size),
            YRangeAllowance.CODEC.optionalFieldOf("y_allowance").forGetter(structure -> structure.yAllowance),
            HeightProvider.CODEC.fieldOf("start_height").forGetter(structure -> structure.startHeight),
            Codec.intRange(1, 100).optionalFieldOf("valid_biome_radius_check").forGetter(structure -> structure.biomeRadius),
            Identifier.CODEC.listOf().fieldOf("pools_that_ignore_boundaries").orElse(new ArrayList<>()).xmap(HashSet::new, ArrayList::new).forGetter(structure -> structure.poolsThatIgnoreBoundaries),
            Codec.intRange(1, 128).optionalFieldOf("max_distance_from_center").forGetter(structure -> structure.maxDistanceFromCenter),
            Codec.intRange(1, 1000).optionalFieldOf("min_island_thickness_allowed").forGetter(config -> config.minIslandThickness),
            LiquidSettings.CODEC.optionalFieldOf("liquid_settings", JigsawStructure.DEFAULT_LIQUID_SETTINGS).forGetter(structure -> structure.liquidSettings)
    ).apply(instance, MineshaftEndStructure::new));

    public final Holder<StructureTemplatePool> startPool;
    public final int size;
    public final Optional<YRangeAllowance> yAllowance;
    public final HeightProvider startHeight;
    public final Optional<Integer> biomeRadius;
    public final HashSet<Identifier> poolsThatIgnoreBoundaries;
    public final Optional<Integer> maxDistanceFromCenter;
    public final Optional<Integer> minIslandThickness;
    public final LiquidSettings liquidSettings;

    public MineshaftEndStructure(Structure.StructureSettings config,
                                  Holder<StructureTemplatePool> startPool,
                                  int size,
                                 Optional<YRangeAllowance> yAllowance,
                                  HeightProvider startHeight,
                                  Optional<Integer> biomeRadius,
                                  HashSet<Identifier> poolsThatIgnoreBoundaries,
                                  Optional<Integer> maxDistanceFromCenter,
                                  Optional<Integer> minIslandThickness,
                                 LiquidSettings liquidSettings)
    {
        super(config);
        this.startPool = startPool;
        this.size = size;
        this.yAllowance = yAllowance;
        this.startHeight = startHeight;
        this.biomeRadius = biomeRadius;
        this.poolsThatIgnoreBoundaries = poolsThatIgnoreBoundaries;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.minIslandThickness = minIslandThickness;
        this.liquidSettings = liquidSettings;

        if (yAllowance.isPresent() && yAllowance.get().maxYAllowed.isPresent() && yAllowance.get().minYAllowed.isPresent() && yAllowance.get().maxYAllowed.get() < yAllowance.get().minYAllowed.get()) {
            throw new RuntimeException("""
                Repurposed Structures: maxYAllowed cannot be less than minYAllowed.
                Please correct this error as there's no way to spawn this structure properly
                    Structure pool of problematic structure: %s
            """.formatted(startPool.value()));
        }
    }


    protected boolean extraSpawningChecks(GenerationContext context, BlockPos blockPos, BlockPos.MutableBlockPos islandTopBottomThickness) {
        if(this.minIslandThickness.isEmpty()) {
            return true;
        }

        int xPos = blockPos.getX();
        int zPos = blockPos.getZ();

        int landHeight = Integer.MAX_VALUE;
        // Surrounding far terrain is more likely to fail the check and exit early.
        for(int i = 2; i >= 1; i--) {
            for(Direction direction : Direction.Plane.HORIZONTAL) {
                Vector3f offsetPos = direction.step();
                offsetPos.mul(30f * i);
                landHeight = getHeightAt(context, xPos + (int)offsetPos.x(), zPos + (int)offsetPos.z(), landHeight);
                if(landHeight - context.chunkGenerator().getMinY() < this.minIslandThickness.get()) return false;
            }
        }

        analyzeLand(context, xPos, zPos, islandTopBottomThickness, context.heightAccessor());
        return islandTopBottomThickness.getZ() >= this.minIslandThickness.get();
    }

    private static int getHeightAt(GenerationContext context, int xPos, int zPos, int landHeight) {
        landHeight = Math.min(landHeight, GeneralUtils.getCachedFreeHeight(context.chunkGenerator(), xPos, zPos, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - 1);
        return landHeight;
    }

    private static void analyzeLand(GenerationContext context, int xPos, int zPos, BlockPos.MutableBlockPos islandTopBottomThickness, LevelHeightAccessor heightLimitView) {
        NoiseColumn columnOfBlocks = context.chunkGenerator().getBaseColumn(xPos, zPos, heightLimitView, context.randomState());
        int minY = context.chunkGenerator().getMinY();
        int rangeHeight = GeneralUtils.getMaxTerrainLimit(context.chunkGenerator());
        int maxY = minY + rangeHeight;
        BlockPos.MutableBlockPos currentPos = new BlockPos.MutableBlockPos(xPos, maxY, zPos);
        boolean isInIsland = false;

        while(currentPos.getY() >= minY) {
            BlockState state = columnOfBlocks.getBlock(currentPos.getY());

            // Detects top of island
            if(state != NoiseColumn.AIR && !isInIsland) {
                isInIsland = true;
                int topIslandY = Math.min(currentPos.getY(), islandTopBottomThickness.getX());
                islandTopBottomThickness.set(topIslandY, islandTopBottomThickness.getY(), islandTopBottomThickness.getZ());
            }

            // Detects bottom of island or land
            else if((state == NoiseColumn.AIR && isInIsland) || currentPos.getY() == minY) {
                int bottomIslandY = Math.max(currentPos.getY(), islandTopBottomThickness.getY());
                islandTopBottomThickness.set(islandTopBottomThickness.getX(), bottomIslandY, islandTopBottomThickness.getZ());
                break;
            }

            currentPos.move(Direction.DOWN);
        }

        // Never hit land since isInIsland was never set to true for terrain top.
        if(!isInIsland) {
            islandTopBottomThickness.set(0, 0, 0);
        }

        int thickness = islandTopBottomThickness.getX() - islandTopBottomThickness.getY();
        islandTopBottomThickness.set(islandTopBottomThickness.getX(), islandTopBottomThickness.getY(), thickness);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        BlockPos.MutableBlockPos blockpos = new BlockPos.MutableBlockPos(context.chunkPos().getMinBlockX(), 0, context.chunkPos().getMinBlockZ());
        BlockPos.MutableBlockPos islandTopBottomThickness = new BlockPos.MutableBlockPos(Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
        if (!extraSpawningChecks(context, blockpos, islandTopBottomThickness)) {
            return Optional.empty();
        }

        int maxY = 53;
        int minY = 15;
        if(this.minIslandThickness.isEmpty()) {
            blockpos.move(Direction.UP, 35);
        }
        else{
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
            random.setLargeFeatureSeed(context.seed(), context.chunkPos().x(), context.chunkPos().z());
            int structureStartHeight = random.nextInt(Math.max(islandTopBottomThickness.getZ() - this.minIslandThickness.get() + 1, 1)) + islandTopBottomThickness.getY() + (this.minIslandThickness.get() / 2);
            blockpos.move(Direction.UP, structureStartHeight);
            maxY = islandTopBottomThickness.getX() - 10;
            minY = islandTopBottomThickness.getY();
            if(maxY - minY <= 10) {
                minY = maxY - 10;
            }
        }

        int finalMaxY = maxY;
        HolderGetter<Structure> registry = context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        return PieceLimitedJigsawManager.assembleJigsawStructure(
                context,
                this.startPool,
                this.size,
                registry instanceof MappedRegistry<Structure> mappedRegistry ? mappedRegistry.getKey(this) : Identifier.fromNamespaceAndPath(RepurposedStructures.MODID, "unknown"),
                blockpos,
                false,
                Optional.empty(),
                maxY,
                minY,
                this.poolsThatIgnoreBoundaries,
                this.maxDistanceFromCenter,
                Optional.empty(),
                this.liquidSettings,
                (structurePiecesBuilder, pieces) -> {
                    Optional<PoolElementStructurePiece> highestPiece = pieces.stream().max(Comparator.comparingInt(p -> p.getBoundingBox().maxY()));
                    int topY = highestPiece.map(poolElementStructurePiece -> poolElementStructurePiece.getBoundingBox().maxY()).orElseGet(blockpos::getY);
                    if(topY > finalMaxY) {
                        int newOffset = finalMaxY - topY;
                        for (StructurePiece piece : pieces) {
                            GeneralUtils.movePieceProperly(piece, 0, newOffset, 0);
                        }
                    }
                });
    }

    @Override
    public StructureType<?> type() {
        return RSStructures.MINESHAFT_END.get();
    }
}
