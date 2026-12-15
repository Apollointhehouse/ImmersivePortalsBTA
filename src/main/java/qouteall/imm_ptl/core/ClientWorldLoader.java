package qouteall.imm_ptl.core;

import net.minecraft.client.render.WorldRenderer;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;

import qouteall.imm_ptl.core.compat.bta.BtaRegistries;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
//import turniplabs.halplibe.event.Event;
//import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
//import net.minecraft.client.multiplayer.World;
//import net.minecraft.client.multiplayer.ClientPacketListener;
//import net.minecraft.client.entity.player.PlayerLocal;
//import net.minecraft.client.renderer.WorldRenderer;
//import net.minecraft.core.Holder;
//import net.minecraft.core.Registry;
//import net.minecraft.core.RegistryAccess;
//import net.minecraft.core.registries.BtaRegistries;
//import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
//import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;
//import net.minecraft.core.world.World;
//import net.minecraft.core.world.biome.Biome;
//import net.minecraft.core.world.dimension.DimensionType;
//import net.minecraft.core.world.saveddata.maps.MapItemSavedData;
//import org.joml.Vector3d;
//import org.apache.commons.lang3.Validate;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//import qouteall.dimlib.api.DimensionAPI;
import qouteall.imm_ptl.core.ducks.IECamera;
import qouteall.imm_ptl.core.ducks.IEClientPlayNetworkHandler;
import qouteall.imm_ptl.core.ducks.IEClientWorld;
import qouteall.imm_ptl.core.ducks.IEMinecraftClient;
import qouteall.imm_ptl.core.ducks.IEParticleManager;
import qouteall.imm_ptl.core.ducks.IEWorld;
import qouteall.imm_ptl.core.ducks.IEWorldRenderer;
import qouteall.imm_ptl.core.mixin.client.accessor.IEClientLevelData;
import qouteall.imm_ptl.core.mixin.client.accessor.IEClientLevel_Accessor;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.context_management.DimensionRenderHelper;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.CountDownInt;
import turniplabs.halplibe.event.Event;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@SuppressWarnings("resource")
@Environment(EnvType.CLIENT)
public class ClientWorldLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientWorldLoader.class);

    private static final CountDownInt LOG_LIMIT = new CountDownInt(20);

    public static final Event<Consumer<BtaResourceKey<World>>> CLIENT_DIMENSION_DYNAMIC_REMOVE_EVENT =
        Helper.createConsumerEvent();
    public static final Event<Consumer<World>> CLIENT_WORLD_LOAD_EVENT =
        Helper.createConsumerEvent();

    private static final Map<BtaResourceKey<World>, World> CLIENT_WORLD_MAP =
        new Object2ObjectOpenHashMap<>();
    public static final Map<BtaResourceKey<World>, WorldRenderer> WORLD_RENDERER_MAP =
        new Object2ObjectOpenHashMap<>();
    public static final Map<BtaResourceKey<World>, DimensionRenderHelper> RENDER_HELPER_MAP =
        new Object2ObjectOpenHashMap<>();

    public static @Nullable Map<BtaResourceKey<World>, BtaResourceKey<DimensionType>> dimIdToDimTypeId;

    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    private static boolean isInitialized = false;

    private static boolean isCreatingClientWorld = false;

    public static boolean isClientRemoteTicking = false;

    private static boolean isWorldSwitched = false;

    public static void init() {
        DimensionAPI.CLIENT_DIMENSION_UPDATE_EVENT.register((serverDimensions) -> {
            if (getIsInitialized()) {
                List<BtaResourceKey<World>> dimensionsToRemove =
                    CLIENT_WORLD_MAP.keySet().stream()
                        .filter(dim -> !serverDimensions.contains(dim)).toList();

                for (BtaResourceKey<World> dim : dimensionsToRemove) {
                    disposeDimensionDynamically(dim);
                }

            }
        });

        IPCGlobal.CLIENT_EXIT_EVENT.register(() -> {
            dimIdToDimTypeId = null;
        });
    }

    public static boolean getIsInitialized() {
        return isInitialized;
    }

    public static boolean getIsCreatingClientWorld() {
        return isCreatingClientWorld;
    }

    public static void tick() {
        if (IPCGlobal.isClientRemoteTickingEnabled) {
            isClientRemoteTicking = true;
            CLIENT_WORLD_MAP.values().forEach(world -> {
                if (CLIENT.currentWorld != world) {
                    tickRemoteWorld(world);
                }
            });
            WORLD_RENDERER_MAP.values().forEach(worldRenderer -> {
                if (worldRenderer != CLIENT.currentWorldRenderer) {
                    worldRenderer.tick();
                }
            });
            isClientRemoteTicking = false;
        }

        boolean lightmapTextureConflict = false;
        for (DimensionRenderHelper helper : RENDER_HELPER_MAP.values()) {
            helper.tick();
            if (helper.world != CLIENT.currentWorld) {
                if (helper.lightmapTexture == CLIENT.gameRenderer.lightTexture()) {
                    assert CLIENT.currentWorld != null;
                    LOGGER.info(
                        "Lightmap Texture Conflict {} {}",
                        helper.world.dimension().location(),
                        CLIENT.currentWorld.dimension().location()
                    );
                    lightmapTextureConflict = true;
                }
            }
        }
        if (lightmapTextureConflict) {
            disposeRenderHelpers();
            LOGGER.info("Refreshed Lightmaps");
        }

    }

    public static void disposeRenderHelpers() {
        RENDER_HELPER_MAP.values().forEach(DimensionRenderHelper::cleanUp);
        RENDER_HELPER_MAP.clear();
    }

    private static void tickRemoteWorld(World newWorld) {
        List<Portal> nearbyPortals = CHelper.getClientNearbyPortals(10).collect(Collectors.toList());

        withSwitchedWorld(newWorld, () -> {
            try {
                newWorld.tickEntities();
                newWorld.tick(() -> true);

                if (!CLIENT.isPaused()) {
                    tickRemoteWorldRandomTicksClient(newWorld, nearbyPortals);
                }

                newWorld.pollLightUpdates();
            }
            catch (Throwable e) {
                if (LOG_LIMIT.tryDecrement()) {
                    LOGGER.error("", e);
                }
            }
        });
    }

    // show nether particles through portal
    // TODO optimize it in future version?
    private static void tickRemoteWorldRandomTicksClient(
        World newWorld, List<Portal> nearbyPortals
    ) {
        nearbyPortals.stream().filter(
            portal -> portal.getDestDim() == newWorld.dimension()
        ).findFirst().ifPresent(portal -> {
            assert CLIENT.player != null;
            Vector3d playerPos = CLIENT.player.position();
            Vector3d center = portal.transformPoint(playerPos);

            Camera camera = CLIENT.gameRenderer.getMainCamera();
            Vector3d oldCameraPos = camera.getPosition();

            ((IECamera) camera).portal_setPos(center);

            if (newWorld.getGameTime() % 2 == 0) {
                // it costs some CPU time
                newWorld.animateTick(
                    (int) center.x, (int) center.y, (int) center.z
                );
            }

            CLIENT.particleEngine.tick();

            ((IECamera) camera).portal_setPos(oldCameraPos);
        });


    }

    public static void cleanUp() {
        WORLD_RENDERER_MAP.values().forEach(
            ClientWorldLoader::disposeWorldRenderer
        );

        for (World clientWorld : CLIENT_WORLD_MAP.values()) {
            ((IEClientWorld) clientWorld).ip_resetWorldRendererRef();
        }

        CLIENT_WORLD_MAP.clear();
        WORLD_RENDERER_MAP.clear();

        disposeRenderHelpers();

        isInitialized = false;
    }

    private static void disposeWorldRenderer(WorldRenderer worldRenderer) {
        worldRenderer.setLevel(null);
        if (worldRenderer != CLIENT.currentWorldRenderer) {
            worldRenderer.close();
            ((IEWorldRenderer) worldRenderer).portal_fullyDispose();
        }
    }

    private static void disposeDimensionDynamically(BtaResourceKey<World> dimension) {
        Validate.notNull(CLIENT.player, "player is null");
        Validate.notNull(CLIENT.currentWorld, "level is null");
        Validate.isTrue(
            CLIENT.currentWorld.dimension() != dimension,
            "Cannot dispose current dimension"
        );
        Validate.isTrue(
            CLIENT.player.level().dimension() != dimension,
            "Cannot dispose current dimension"
        );
        Validate.isTrue(CLIENT.isSameThread(), "not on client thread");

        WorldRenderer worldRenderer = WORLD_RENDERER_MAP.get(dimension);
        disposeWorldRenderer(worldRenderer);
        WORLD_RENDERER_MAP.remove(dimension);

        Validate.isTrue(CLIENT.currentWorldRenderer != worldRenderer);

        World clientWorld = CLIENT_WORLD_MAP.get(dimension);
        ((IEClientWorld) clientWorld).ip_resetWorldRendererRef();
        CLIENT_WORLD_MAP.remove(dimension);

        DimensionRenderHelper renderHelper = RENDER_HELPER_MAP.remove(dimension);
        if (renderHelper != null) {
            renderHelper.cleanUp();
        }

        LOGGER.info("Client Dynamically Removed Dimension {}", dimension.location());

        if (clientWorld.getChunkSource().getLoadedChunksCount() > 0) {
            LOGGER.error("The chunks of that dimension was not cleared before removal");
        }

        if (clientWorld.getEntityCount() > 0) {
            LOGGER.error("The entities of that dimension was not cleared before removal");
        }

        CLIENT.gameRenderer.resetData();

        CLIENT_DIMENSION_DYNAMIC_REMOVE_EVENT.invoker().accept(dimension);
    }

    @NotNull
    public static WorldRenderer getWorldRenderer(BtaResourceKey<World> dimension) {
        initializeIfNeeded();

        WorldRenderer result = WORLD_RENDERER_MAP.get(dimension);

        if (result == null) {
            LOGGER.warn(
                "Acquiring WorldRenderer before acquiring World. Something is probably wrong. {}",
                dimension.location(), new Throwable()
            );

            // the world renderer is created along with the world
            // so create the world now
            getWorld(dimension);

            result = WORLD_RENDERER_MAP.get(dimension);

            if (result == null) {
                throw new RuntimeException("Unable to get WorldRenderer of " + dimension.location());
            }
        }

        return result;
    }


    /**
     * Get the client world and create if missing.
     * If the dimension id is invalid, it will throw an error
     */
    @NotNull
    public static World getWorld(BtaResourceKey<World> dimension) {
        Validate.notNull(dimension, "dimension is null");
        Validate.isTrue(CLIENT.isSameThread());

        initializeIfNeeded();

        if (!CLIENT_WORLD_MAP.containsKey(dimension)) {
            return createSecondaryClientWorld(dimension);
        }

        World result = CLIENT_WORLD_MAP.get(dimension);
        Validate.notNull(result, "null value in world map");
        return result;
    }

    /**
     * Get the client world and create if missing.
     * If the dimension id is invalid, it will return null
     */
    @Nullable
    public static World getOptionalWorld(BtaResourceKey<World> dimension) {
        Validate.notNull(dimension, "dimension is null");
        Validate.isTrue(CLIENT.isSameThread(), "not on client thread");

        if (getServerDimensions().contains(dimension)) {
            return getWorld(dimension);
        }

        return null;
    }

    public static DimensionRenderHelper getDimensionRenderHelper(BtaResourceKey<World> dimension) {
        initializeIfNeeded();

        DimensionRenderHelper result = RENDER_HELPER_MAP.computeIfAbsent(
            dimension,
            dimensionType -> {
                return new DimensionRenderHelper(
                    getWorld(dimension)
                );
            }
        );

        Validate.isTrue(result.world.dimension() == dimension);

        return result;
    }

    @SuppressWarnings("ConstantValue")
    public static void initializeIfNeeded() {
        if (!isInitialized) {
            Validate.isTrue(
                CLIENT.currentWorld != null, "level is null"
            );
            // note: CLIENT.currentWorldRenderer is not necessarily not null due to mixin
            Validate.isTrue(
                CLIENT.currentWorldRenderer != null, "WorldRenderer is null"
            );

            Validate.notNull(
                CLIENT.player,
                "player is null. This may be caused by prior initialization failure. The log may provide useful information."
            );
            Validate.isTrue(
                CLIENT.player.level() == CLIENT.currentWorld,
                "The player level is not the same as client level"
            );

            BtaResourceKey<World> playerDimension = CLIENT.currentWorld.dimension();
            CLIENT_WORLD_MAP.put(playerDimension, CLIENT.currentWorld);
            WORLD_RENDERER_MAP.put(playerDimension, CLIENT.worldRenderer);
            RENDER_HELPER_MAP.put(
                CLIENT.currentWorld.dimension(),
                new DimensionRenderHelper(CLIENT.currentWorld)
            );

            isInitialized = true;
        }
    }

    @SuppressWarnings("DataFlowIssue")
    private static World createSecondaryClientWorld(BtaResourceKey<World> dimension) {
        Validate.notNull(CLIENT.player, "player is null");
        Validate.isTrue(CLIENT.isSameThread(), "not on client thread");

        Set<BtaResourceKey<World>> dimIds = getServerDimensions();
        if (!dimIds.contains(dimension)) {
            throw new RuntimeException("Cannot create invalid client dimension " + dimension.location());
        }

        isCreatingClientWorld = true;

        CLIENT.getProfiler().push("create_world");

        int chunkLoadDistance = 3; // my own chunk manager doesn't need it

        WorldRenderer worldRenderer = new WorldRenderer(
            CLIENT,
            CLIENT.getEntityRenderDispatcher(),
            CLIENT.getBlockEntityRenderDispatcher(),
            CLIENT.renderBuffers()
        );

        World newWorld;
        try {
            ClientPacketListener mainNetHandler = CLIENT.player.connection;
            assert CLIENT.currentWorld != null;
            Map<String, MapItemSavedData> mapData = ((IEClientLevel_Accessor) CLIENT.currentWorld).ip_getMapData();

            Validate.notNull(
                dimIdToDimTypeId, "dimension type mapping is missing"
            );
            BtaResourceKey<DimensionType> dimensionTypeKey = dimIdToDimTypeId.get(dimension);

            if (dimensionTypeKey == null) {
                throw new IllegalStateException(
                    "Cannot find dimension type for %s in %s"
                        .formatted(dimension.location(), dimIdToDimTypeId)
                );
            }

            World.ClientLevelData currentProperty =
                (World.ClientLevelData) ((IEWorld) CLIENT.currentWorld).ip_getLevelData();
            RegistryAccess registryManager = mainNetHandler.registryAccess();
            int simulationDistance = CLIENT.currentWorld.getServerSimulationDistance();

            Holder<DimensionType> dimensionType = registryManager
                .registryOrThrow(BtaRegistries.DIMENSION_TYPE)
                .getHolderOrThrow(dimensionTypeKey);

            // currently use a separated level data object
            // day time is not shared between worlds
            World.ClientLevelData properties = new World.ClientLevelData(
                currentProperty.getDifficulty(),
                currentProperty.isHardcore(),
                ((IEClientLevelData) currentProperty).ip_getIsFlat()
            );
            newWorld = new World(
                mainNetHandler,
                properties,
                dimension,
                dimensionType,
                chunkLoadDistance,
                simulationDistance,// seems that client world does not use this
                CLIENT::getProfiler,
                worldRenderer,
                CLIENT.currentWorld.isDebug(),
                CLIENT.currentWorld.getBiomeManager().biomeZoomSeed
            );

            // all worlds share the same map data map
            ((IEClientLevel_Accessor) newWorld).ip_setMapData(mapData);

            // all worlds share the same tick rate manager
            ((IEClientWorld) newWorld).ip_setTickRateManager(CLIENT.currentWorld.tickRateManager());

            worldRenderer.setLevel(newWorld);

            worldRenderer.onResourceManagerReload(CLIENT.getResourceManager());

            CLIENT_WORLD_MAP.put(dimension, newWorld);
            WORLD_RENDERER_MAP.put(dimension, worldRenderer);

            LOGGER.info("Client World Created {}", dimension.location());
        }
        catch (Exception e) {
            throw new IllegalStateException(
                "Creating Client World " + dimension.location() + " " + CLIENT_WORLD_MAP.keySet(),
                e
            );
        }
        finally {
            isCreatingClientWorld = false;
            CLIENT.getProfiler().pop();
        }

        CLIENT_WORLD_LOAD_EVENT.invoker().accept(newWorld);

        return newWorld;
    }

    public static Set<BtaResourceKey<World>> getServerDimensions() {
        assert CLIENT.player != null;
        return CLIENT.player.connection.levels();
    }

    public static Collection<World> getClientWorlds() {
        Validate.isTrue(isInitialized);

        return CLIENT_WORLD_MAP.values();
    }

    private static boolean isReloadingOtherWorldRenderers = false;

    @SuppressWarnings("Convert2MethodRef")
    public static void _onWorldRendererReloaded() {
        Validate.isTrue(CLIENT.isSameThread());
        if (CLIENT.currentWorld != null) {
            LOGGER.info("WorldRenderer reloaded {}", CLIENT.currentWorld.dimension().location());
        }

        if (isReloadingOtherWorldRenderers) {
            return;
        }
        if (PortalRendering.isRendering()) {
            return;
        }
        if (ClientWorldLoader.getIsCreatingClientWorld()) {
            return;
        }

        isReloadingOtherWorldRenderers = true;

        List<BtaResourceKey<World>> toReload = WORLD_RENDERER_MAP.keySet().stream()
            .filter(d -> d != CLIENT.currentWorld.dimension()).toList();

        for (BtaResourceKey<World> dim : toReload) {
            World world = CLIENT_WORLD_MAP.get(dim);
            Validate.notNull(world, "missing client world %s", dim.location());
            withSwitchedWorld(
                world,
                () -> {
                    // cannot be replaced into method reference
                    // because WorldRenderer field is actually mutable
                    CLIENT.currentWorldRenderer.allChanged();
                }
            );
        }

        isReloadingOtherWorldRenderers = false;
    }

    /**
     * It will not switch the dimension of client player
     */
    @SuppressWarnings({"ReassignedVariable", "DataFlowIssue"})
    public static <T> T withSwitchedWorld(World newWorld, Supplier<T> supplier) {
        Validate.isTrue(CLIENT.isSameThread(), "not on client thread");
        Validate.isTrue(CLIENT.player != null, "player is null");

        ClientPacketListener networkHandler = CLIENT.getConnection();
        assert networkHandler != null;

        World originalWorld = CLIENT.currentWorld;
        WorldRenderer originalWorldRenderer = CLIENT.currentWorldRenderer;
        World originalNetHandlerWorld = networkHandler.getLevel();
        boolean originalIsWorldSwitched = isWorldSwitched;

        WorldRenderer newWorldRenderer = getWorldRenderer(newWorld.dimension());

        Validate.notNull(newWorldRenderer, "new world renderer is null");

        CLIENT.currentWorld = newWorld;
        ((IEParticleManager) CLIENT.particleEngine).ip_setWorld(newWorld);
        ((IEMinecraftClient) CLIENT).ip_setWorldRenderer(newWorldRenderer);
        ((IEClientPlayNetworkHandler) networkHandler).ip_setWorld(newWorld);
        isWorldSwitched = true;

        try {
            return supplier.get();
        }
        finally {
            if (CLIENT.currentWorld != newWorld) {
                LOGGER.error("Respawn packet should not be redirected");
                originalWorld = CLIENT.currentWorld;
                originalWorldRenderer = CLIENT.currentWorldRenderer;
                // CLIENT.currentWorldRenderer is not final by mixin.
            }

            CLIENT.currentWorld = originalWorld;
            ((IEMinecraftClient) CLIENT).ip_setWorldRenderer(originalWorldRenderer);
            ((IEParticleManager) CLIENT.particleEngine).ip_setWorld(originalWorld);
            ((IEClientPlayNetworkHandler) networkHandler).ip_setWorld(originalNetHandlerWorld);
            isWorldSwitched = originalIsWorldSwitched;
        }
    }

    public static void withSwitchedWorld(World newWorld, Runnable runnable) {
        withSwitchedWorld(newWorld, () -> {
            runnable.run();
            return null;
        });
    }

    public static void withSwitchedWorldFailSoft(BtaResourceKey<World> dim, Runnable runnable) {
        World world = getOptionalWorld(dim);

        if (world == null) {
            LOGGER.error(
                "Ignoring redirected task of invalid dimension {}", dim.location(), new Throwable()
            );
            return;
        }

        withSwitchedWorld(world, runnable);
    }

    public static boolean getIsWorldSwitched() {
        return isWorldSwitched;
    }

    public static class RemoteCallables {
        public static void checkBiomeRegistry(
            Map<String, Integer> idMap
        ) {
            PlayerLocal player = Minecraft.getMinecraft().player;
            assert player != null;
            RegistryAccess registryAccess = player.connection.registryAccess();
            Registry<Biome> biomes = registryAccess.registryOrThrow(BtaRegistries.BIOME);

            for (Map.Entry<String, Integer> entry : idMap.entrySet()) {
                BtaResourceLocation id = McHelper.newResourceLocation(entry.getKey());
                int expectedId = entry.getValue();

                if (biomes.getId(biomes.get(id)) != expectedId) {
                    LOGGER.error("Biome id mismatch: {} {}", id, expectedId);
                }
            }

            if (idMap.size() != biomes.keySet().size()) {
                LOGGER.error("Biome id mismatch: size not equal");
            }

            LOGGER.info("Biome id check finished");
        }
    }
}
