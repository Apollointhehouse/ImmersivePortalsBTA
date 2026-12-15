package qouteall.imm_ptl.peripheral.dim_stack;

import turniplabs.halplibe.event.Event;
import turniplabs.halplibe.event.EventFactory;
import net.minecraft.core.RegistryAccess;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.world.World;
import net.minecraft.core.world.dimension.LevelStem;
import net.minecraft.core.world.levelgen.WorldOptions;
import org.jetbrains.annotations.Nullable;
import qouteall.dimlib.api.DimensionAPI;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public class DimensionStackAPI {
    public static interface DimensionCollectionCallback {
        Collection<BtaResourceKey<World>> getExtraDimensionKeys(
            RegistryAccess.Frozen registryAccess,
            WorldOptions options
        );
    }

    /**
     * See {@link DimensionStackAPI#DIMENSION_STACK_PRE_UPDATE_EVENT}
     */
    public static interface DimensionStackPreUpdateCallback {
        void run(MinecraftServer server, @Nullable DimStackInfo dimStackInfo);
    }

    public static final Event<DimensionCollectionCallback> DIMENSION_STACK_CANDIDATE_COLLECTION_EVENT =
        EventFactory.createArrayBacked(
            DimensionCollectionCallback.class,
            (listeners) -> ((registryAccess, options) -> {
                Set<BtaResourceKey<World>> totalResult = new LinkedHashSet<>();
                for (DimensionCollectionCallback listener : listeners) {
                    totalResult.addAll(
                        listener.getExtraDimensionKeys(registryAccess, options)
                    );
                }
                return totalResult;
            })
        );

    /**
     * This event is fired before new dimension stack configuration gets applied.
     * This event will be fired in two cases:
     * 1.
     * When initializing a server and is initializing dimension stack, this event will fire.
     * In this case, the `dimStackInfo` parameter will not be null.
     * It will fire inside {@link DimensionAPI#SERVER_DIMENSIONS_LOAD_EVENT} so you can add dimensions via {@link DimensionAPI#addDimension(MinecraftServer, BtaResourceLocation, LevelStem)} at this time.
     *
     * 2.
     * After using `/portal dimension_stack` command, this event will also fire,
     * but this time the `dimStackInfo` parameter will be null.
     */
    public static final Event<DimensionStackPreUpdateCallback> DIMENSION_STACK_PRE_UPDATE_EVENT =
        EventFactory.createArrayBacked(
            DimensionStackPreUpdateCallback.class,
            (listeners) -> ((server, dimStackInfo) -> {
                for (DimensionStackPreUpdateCallback listener : listeners) {
                    listener.run(server, dimStackInfo);
                }
            })
        );
}
