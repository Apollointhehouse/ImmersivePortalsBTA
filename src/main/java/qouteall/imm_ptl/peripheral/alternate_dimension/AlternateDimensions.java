package qouteall.imm_ptl.peripheral.alternate_dimension;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import qouteall.imm_ptl.core.compat.bta.BtaRegistries;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.World;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.chunk.ChunkGenerator;
import net.minecraft.core.world.dimension.DimensionType;
import net.minecraft.core.world.dimension.LevelStem;
import net.minecraft.core.world.levelgen.FlatLevelSource;
import net.minecraft.core.world.levelgen.flat.FlatLayerInfo;
import net.minecraft.core.world.levelgen.flat.FlatLevelGeneratorSettings;
import org.jetbrains.annotations.Nullable;
import qouteall.dimlib.DimensionTemplate;
import qouteall.dimlib.api.DimensionAPI;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.ducks.IEWorld;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackInfo;
import qouteall.imm_ptl.peripheral.dim_stack.DimensionStackAPI;

import java.util.List;
import java.util.Optional;

public class AlternateDimensions {

    public static final BtaResourceKey<DimensionType> SURFACE_TYPE = BtaResourceKey.create(
        BtaRegistries.DIMENSION_TYPE,
        McHelper.newResourceLocation("immersive_portals:surface_type")
    );

    public static final BtaResourceKey<DimensionType> SURFACE_TYPE_BRIGHT = BtaResourceKey.create(
        BtaRegistries.DIMENSION_TYPE,
        McHelper.newResourceLocation("immersive_portals:surface_type_bright")
    );

    public static final BtaResourceKey<World> SKYLAND = BtaResourceKey.create(
        BtaRegistries.DIMENSION,
        McHelper.newResourceLocation("immersive_portals:skyland")
    );

    public static final BtaResourceKey<World> BRIGHT_SKYLAND = BtaResourceKey.create(
        BtaRegistries.DIMENSION,
        McHelper.newResourceLocation("immersive_portals:bright_skyland")
    );

    public static final BtaResourceKey<World> CHAOS = BtaResourceKey.create(
        BtaRegistries.DIMENSION,
        McHelper.newResourceLocation("immersive_portals:chaos")
    );

    public static final BtaResourceKey<World> VOID = BtaResourceKey.create(
        BtaRegistries.DIMENSION,
        McHelper.newResourceLocation("immersive_portals:void")
    );

    public static final BtaResourceKey<World> BRIGHT_VOID = BtaResourceKey.create(
        BtaRegistries.DIMENSION,
        McHelper.newResourceLocation("immersive_portals:bright_void")
    );

    public static final DimensionTemplate SKYLAND_TEMPLATE = new DimensionTemplate(
        SURFACE_TYPE,
        (server, dimensionTypeHolder) -> new LevelStem(
            dimensionTypeHolder,
            createSkylandGenerator(
                server.registryAccess(), server.getWorldData().worldGenOptions().seed()
            )
        )
    );

    public static final DimensionTemplate BRIGHT_SKYLAND_TEMPLATE = new DimensionTemplate(
        SURFACE_TYPE_BRIGHT,
        (server, dimensionTypeHolder) -> new LevelStem(
            dimensionTypeHolder,
            createSkylandGenerator(
                server.registryAccess(), server.getWorldData().worldGenOptions().seed()
            )
        )
    );

    public static final DimensionTemplate CHAOS_TEMPLATE = new DimensionTemplate(
        SURFACE_TYPE,
        (server, dimensionTypeHolder) -> new LevelStem(
            dimensionTypeHolder,
            createErrorTerrainGenerator(
                server.getWorldData().worldGenOptions().seed(),
                server.registryAccess()
            )
        )
    );

    public static final DimensionTemplate BRIGHT_VOID_TEMPLATE = new DimensionTemplate(
        SURFACE_TYPE_BRIGHT,
        (server, dimensionTypeHolder) -> new LevelStem(
            dimensionTypeHolder,
            createVoidGenerator(server.registryAccess())
        )
    );


    public static void init() {
        DimensionStackAPI.DIMENSION_STACK_CANDIDATE_COLLECTION_EVENT.register(
            (registryAccess, options) -> {
                return List.of(BRIGHT_SKYLAND, SKYLAND, CHAOS, VOID);
            }
        );

        DimensionStackAPI.DIMENSION_STACK_PRE_UPDATE_EVENT.register(
            AlternateDimensions::addAltDimsIfUsedInDimStack
        );

        ServerTickEvents.END_SERVER_TICK.register(AlternateDimensions::tick);

        DimensionTemplate.registerDimensionTemplate(
            "skyland", SKYLAND_TEMPLATE
        );
        DimensionTemplate.registerDimensionTemplate(
            "bright_skyland", BRIGHT_SKYLAND_TEMPLATE
        );
        DimensionTemplate.registerDimensionTemplate(
            "chaos", CHAOS_TEMPLATE
        );
        DimensionTemplate.registerDimensionTemplate(
            "bright_void", BRIGHT_VOID_TEMPLATE
        );
    }

    private static void addAltDimsIfUsedInDimStack(
        MinecraftServer server, @Nullable DimStackInfo dimStackInfo
    ) {
        if (dimStackInfo == null) {
            return;
        }

        if (dimStackInfo.hasDimension(BRIGHT_SKYLAND)) {
            DimensionAPI.addDimensionIfNotExists(
                server,
                BRIGHT_SKYLAND.location(),
                () -> BRIGHT_SKYLAND_TEMPLATE.createLevelStem(server)
            );
        }

        if (dimStackInfo.hasDimension(SKYLAND)) {
            DimensionAPI.addDimensionIfNotExists(
                server,
                SKYLAND.location(),
                () -> SKYLAND_TEMPLATE.createLevelStem(server)
            );
        }

        if (dimStackInfo.hasDimension(CHAOS)) {
            DimensionAPI.addDimensionIfNotExists(
                server,
                CHAOS.location(),
                () -> CHAOS_TEMPLATE.createLevelStem(server)
            );
        }

        if (dimStackInfo.hasDimension(VOID)) {
            DimensionAPI.addDimensionIfNotExists(
                server,
                VOID.location(),
                () -> DimensionTemplate.VOID_TEMPLATE.createLevelStem(server)
            );
        }

        if (dimStackInfo.hasDimension(BRIGHT_VOID)) {
            DimensionAPI.addDimensionIfNotExists(
                server,
                BRIGHT_VOID.location(),
                () -> BRIGHT_VOID_TEMPLATE.createLevelStem(server)
            );
        }

    }

    public static boolean isAlternateDimension(World world) {
        BtaResourceKey<DimensionType> dimensionTypeId = world.dimensionTypeRegistration().unwrapKey().orElseThrow();
        return dimensionTypeId == SURFACE_TYPE
            || dimensionTypeId == SURFACE_TYPE_BRIGHT;
    }

    public static ChunkGenerator createSkylandGenerator(RegistryAccess rm, long seed) {
        return NormalSkylandGenerator.create(
            rm.registryOrThrow(BtaRegistries.BIOME).asLookup(),
            rm.registryOrThrow(BtaRegistries.DENSITY_FUNCTION).asLookup(),
            rm.registryOrThrow(BtaRegistries.NOISE).asLookup(),
            rm.registryOrThrow(BtaRegistries.NOISE_SETTINGS).asLookup(),
            rm.registryOrThrow(BtaRegistries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).asLookup(),
            seed
        );
    }

    public static ChunkGenerator createErrorTerrainGenerator(long seed, RegistryAccess rm) {
        return ErrorTerrainGenerator.create(
            rm.registryOrThrow(BtaRegistries.BIOME).asLookup(),
            rm.registryOrThrow(BtaRegistries.NOISE_SETTINGS).asLookup()
        );
    }

    public static ChunkGenerator createVoidGenerator(RegistryAccess rm) {
        Registry<Biome> biomeRegistry = rm.registryOrThrow(BtaRegistries.BIOME);

        Holder.Reference<Biome> plainsHolder = biomeRegistry.getHolderOrThrow(Biomes.PLAINS);

        FlatLevelGeneratorSettings flatChunkGeneratorConfig =
            new FlatLevelGeneratorSettings(
                Optional.of(HolderSet.direct()),
                plainsHolder,
                List.of()
            );
        flatChunkGeneratorConfig.getLayersInfo().add(new FlatLayerInfo(1, Blocks.AIR));
        flatChunkGeneratorConfig.updateLayers();

        return new FlatLevelSource(flatChunkGeneratorConfig);
    }

    private static void tick(MinecraftServer server) {
        for (World world : server.getAllLevels()) {
            if (isAlternateDimension(world)) {
                syncWeatherFromOverworld(
                    world, McHelper.getOverWorldOnServer()
                );
            }
        }
    }

    private static void syncWeatherFromOverworld(
        World world, World overworld
    ) {
        ((IEWorld) world).portal_setWeather(
            overworld.getRainLevel(1), overworld.getRainLevel(1),
            overworld.getThunderLevel(1), overworld.getThunderLevel(1)
        );
    }
}
