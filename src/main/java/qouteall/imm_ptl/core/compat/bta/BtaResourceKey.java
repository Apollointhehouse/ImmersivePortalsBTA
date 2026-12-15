package qouteall.imm_ptl.core.compat.bta;

import net.minecraft.core.world.Dimension;

import java.util.Objects;

public final class BtaResourceKey<T> {
    private final Object registry;
    private final BtaResourceLocation location;
    private final boolean registryKey;

    private BtaResourceKey(Object registry, BtaResourceLocation location, boolean registryKey) {
        this.registry = registry;
        this.location = Objects.requireNonNull(location, "location");
        this.registryKey = registryKey;
    }

    public static <T> BtaResourceKey<T> create(Object registry, BtaResourceLocation location) {
        return new BtaResourceKey<>(registry, location, false);
    }

    public static <T> BtaResourceKey<T> createRegistryKey(BtaResourceLocation location) {
        return new BtaResourceKey<>(null, location, true);
    }

    public static <T> BtaResourceKey<T> createDimension(BtaResourceLocation location) {
        return create(BtaRegistries.DIMENSION, location);
    }

    public static <T> BtaResourceKey<T> fromBtaDimension(Dimension dimension) {
        return new BtaResourceKey<>(
            BtaRegistries.DIMENSION,
            BtaDimensionKeyMap.keyFor(Objects.requireNonNull(dimension, "dimension")),
            false
        );
    }

    public static void registerBtaDimension(BtaResourceLocation key, Dimension dimension) {
        BtaDimensionKeyMap.register(key, dimension);
    }

    public BtaResourceLocation location() {
        return location;
    }

    public Dimension resolveBtaDimension() {
        if (!BtaRegistries.DIMENSION.equals(registry)) {
            throw new IllegalStateException("Resource key is not a BTA dimension key: " + location);
        }
        return BtaDimensionKeyMap.resolve(location);
    }

    public int btaDimensionId() {
        return resolveBtaDimension().id;
    }

    public boolean isRegistryKey() {
        return registryKey;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BtaResourceKey<?> that &&
            registryKey == that.registryKey &&
            Objects.equals(registry, that.registry) &&
            location.equals(that.location);
    }

    @Override
    public int hashCode() {
        return Objects.hash(registry, location, registryKey);
    }

    @Override
    public String toString() {
        return location.toString();
    }
}
