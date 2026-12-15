package qouteall.imm_ptl.core.compat.bta;

import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.util.HardIllegalArgumentException;

import java.util.Objects;
import java.util.Optional;

public final class BtaResourceLocation implements Comparable<BtaResourceLocation> {
    private final NamespaceID namespaceId;

    public BtaResourceLocation(String namespace, String path) {
        namespaceId = new NamespaceID(namespace, path);
    }

    public BtaResourceLocation(String id) {
        try {
            namespaceId = new NamespaceID(id);
        }
        catch (HardIllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid BTA resource ID: " + id, exception);
        }
    }

    public static BtaResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return new BtaResourceLocation(namespace, path);
    }

    public static BtaResourceLocation parse(String id) {
        return new BtaResourceLocation(id);
    }

    public static Optional<BtaResourceLocation> tryParse(String id) {
        try {
            return Optional.of(parse(id));
        }
        catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public String getNamespace() {
        return namespaceId.namespace();
    }

    public String getPath() {
        return namespaceId.value();
    }

    public NamespaceID toNamespaceID() {
        return namespaceId;
    }

    @Override
    public int compareTo(BtaResourceLocation other) {
        return namespaceId.compareTo(other.namespaceId);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BtaResourceLocation that &&
            namespaceId.equals(that.namespaceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespaceId);
    }

    @Override
    public String toString() {
        return namespaceId.toString();
    }
}
