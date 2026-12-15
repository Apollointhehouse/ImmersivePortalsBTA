package qouteall.imm_ptl.core.compat.bta;

import net.minecraft.core.world.Dimension;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

final class BtaDimensionKeyMap {
    private static final Map<BtaResourceLocation, Dimension> DIMENSIONS_BY_KEY = new HashMap<>();
    private static final Map<Dimension, BtaResourceLocation> KEYS_BY_DIMENSION = new IdentityHashMap<>();

    static {
        registerBuiltin("minecraft:overworld", Dimension.OVERWORLD);
        registerBuiltin("minecraft:the_nether", Dimension.NETHER);
        registerBuiltin("bta:drift", Dimension.DRIFT);
    }

    private BtaDimensionKeyMap() {}

    static synchronized void register(BtaResourceLocation key, Dimension dimension) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(dimension, "dimension");

        Dimension existingDimension = DIMENSIONS_BY_KEY.get(key);
        if (existingDimension != null && existingDimension != dimension) {
            throw new IllegalArgumentException(
                "Dimension key " + key + " is already bound to BTA dimension " + existingDimension.id
            );
        }

        BtaResourceLocation existingKey = KEYS_BY_DIMENSION.get(dimension);
        if (existingKey != null && !existingKey.equals(key)) {
            throw new IllegalArgumentException(
                "BTA dimension " + dimension.id + " is already bound to " + existingKey
            );
        }

        DIMENSIONS_BY_KEY.put(key, dimension);
        KEYS_BY_DIMENSION.put(dimension, key);
    }

    static synchronized Dimension resolve(BtaResourceLocation key) {
        Dimension dimension = DIMENSIONS_BY_KEY.get(Objects.requireNonNull(key, "key"));
        if (dimension == null) {
            throw new IllegalArgumentException("No BTA dimension mapping registered for " + key);
        }

        Dimension registered = Dimension.getDimensionList().get(dimension.id);
        if (registered != dimension) {
            throw new IllegalStateException(
                "BTA dimension " + dimension.id + " mapped from " + key + " is not registered"
            );
        }
        return dimension;
    }

    static synchronized BtaResourceLocation keyFor(Dimension dimension) {
        BtaResourceLocation key = KEYS_BY_DIMENSION.get(Objects.requireNonNull(dimension, "dimension"));
        if (key == null) {
            throw new IllegalArgumentException(
                "No resource key registered for BTA dimension " + dimension.id
            );
        }
        return key;
    }

    private static void registerBuiltin(String key, Dimension dimension) {
        register(new BtaResourceLocation(key), dimension);
    }
}
