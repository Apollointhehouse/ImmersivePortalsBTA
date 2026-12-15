package qouteall.imm_ptl.peripheral.alternate_dimension;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.TilePos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.level.World;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.core.entity.MobCategory;
import net.minecraft.core.world.LevelHeightAccessor;
import net.minecraft.core.world.NoiseColumn;
import net.minecraft.core.world.StructureManager;
import net.minecraft.core.world.WorldGenLevel;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.BiomeGenerationSettings;
import net.minecraft.core.world.biome.BiomeManager;
import net.minecraft.core.world.biome.BiomeSource;
import net.minecraft.core.world.biome.MobSpawnSettings;
import net.minecraft.core.world.chunk.ChunkAccess;
import net.minecraft.core.world.chunk.ChunkGenerator;
import net.minecraft.core.world.chunk.ChunkGeneratorStructureState;
import net.minecraft.core.world.levelgen.GenerationStep;
import net.minecraft.core.world.levelgen.Heightmap;
import net.minecraft.core.world.levelgen.RandomState;
import net.minecraft.core.world.levelgen.blending.Blender;
import net.minecraft.core.world.levelgen.structure.Structure;
import net.minecraft.core.world.levelgen.structure.StructureSet;
import net.minecraft.core.world.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@IPVanillaCopy
public abstract class DelegatedChunkGenerator extends ChunkGenerator {

    protected ChunkGenerator delegate;
    protected BiomeSource biomeSource_;

    public DelegatedChunkGenerator(
        BiomeSource biomeSource,
        ChunkGenerator delegate
    ) {
        super(biomeSource);
        this.delegate = delegate;
        this.biomeSource_ = biomeSource;
    }

    @Override
    public void applyCarvers(WorldGenRegion worldGenRegion, long l, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunkAccess, GenerationStep.Carving carving) {
        delegate.applyCarvers(worldGenRegion, l, randomState, biomeManager, structureManager, chunkAccess, carving);
    }

    @Override
    public void buildSurface(WorldGenRegion worldGenRegion, StructureManager structureManager, RandomState randomState, ChunkAccess chunkAccess) {
        delegate.buildSurface(worldGenRegion, structureManager, randomState, chunkAccess);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        delegate.spawnOriginalMobs(region);
    }

    @Override
    public int getGenDepth() {
        return delegate.getGenDepth();
    }

    @Override
    public @NotNull CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunkAccess) {
        return delegate.fillFromNoise(blender, randomState, structureManager, chunkAccess);
    }

    @Override
    public int getSeaLevel() {
        return delegate.getSeaLevel();
    }

    @Override
    public int getMinY() {
        return delegate.getMinY();
    }

    @Override
    public int getBaseHeight(int i, int j, Heightmap.Types types, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        return delegate.getBaseHeight(i, j, types, levelHeightAccessor, randomState);
    }

    @Override
    public NoiseColumn getBaseColumn(int i, int j, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        return delegate.getBaseColumn(i, j, levelHeightAccessor, randomState);
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, TilePos TilePos) {
        delegate.addDebugScreenInfo(list, randomState, TilePos);
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> holderLookup, RandomState randomState, long l) {
        return super.createState(holderLookup, randomState, l);
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState randomState, Blender blender, StructureManager structureManager, ChunkAccess chunkAccess) {
        return super.createBiomes(randomState, blender, structureManager, chunkAccess);
    }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState chunkGeneratorStructureState, StructureManager structureManager, ChunkAccess chunkAccess, StructureTemplateManager structureTemplateManager) {
        super.createStructures(registryAccess, chunkGeneratorStructureState, structureManager, chunkAccess, structureTemplateManager);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel worldGenLevel, ChunkAccess chunkAccess, StructureManager structureManager) {
        delegate.applyBiomeDecoration(worldGenLevel, chunkAccess, structureManager);
    }

    @Override
    public Optional<BtaResourceKey<MapCodec<? extends ChunkGenerator>>> getTypeNameForDataFixer() {
        return delegate.getTypeNameForDataFixer();
    }

    @Nullable
    @Override
    public Pair<TilePos, Holder<Structure>> findNearestMapStructure(World serverLevel, HolderSet<Structure> holderSet, TilePos TilePos, int i, boolean bl) {
        return delegate.findNearestMapStructure(serverLevel, holderSet, TilePos, i, bl);
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return delegate.getSpawnHeight(level);
    }

    @Override
    public BiomeSource getBiomeSource() {
        return delegate.getBiomeSource();
    }

    @Override
    public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(Holder<Biome> holder, StructureManager structureManager, MobCategory mobCategory, TilePos TilePos) {
        return delegate.getMobsAt(holder, structureManager, mobCategory, TilePos);
    }

    @Override
    public void createReferences(WorldGenLevel worldGenLevel, StructureManager structureManager, ChunkAccess chunkAccess) {
        delegate.createReferences(worldGenLevel, structureManager, chunkAccess);
    }

    @Override
    public int getFirstFreeHeight(int i, int j, Heightmap.Types types, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        return delegate.getFirstFreeHeight(i, j, types, levelHeightAccessor, randomState);
    }

    @Override
    public int getFirstOccupiedHeight(int i, int j, Heightmap.Types types, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        return delegate.getFirstOccupiedHeight(i, j, types, levelHeightAccessor, randomState);
    }

    @Override
    public BiomeGenerationSettings getBiomeGenerationSettings(Holder<Biome> holder) {
        return delegate.getBiomeGenerationSettings(holder);
    }
}
