package qouteall.q_misc_util.dimension;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.IntTag;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.Nullable;
import qouteall.q_misc_util.Helper;

import java.util.Collections;
import java.util.Comparator;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class DimIntIdMap {

    public static final int MISSING_ID = Integer.MIN_VALUE;

    final Object2IntOpenHashMap<BtaResourceKey<World>> toIntegerId;
    final Int2ObjectOpenHashMap<BtaResourceKey<World>> fromIntegerId;
    private int maxId;

    public DimIntIdMap(
        Object2IntOpenHashMap<BtaResourceKey<World>> toIntegerId,
        Int2ObjectOpenHashMap<BtaResourceKey<World>> fromIntegerId
    ) {
        this.toIntegerId = toIntegerId;
        this.fromIntegerId = fromIntegerId;
        toIntegerId.defaultReturnValue(MISSING_ID);
        maxId = toIntegerId.values().intStream().max().orElse(0);
    }

    public DimIntIdMap() {
        this(
            new Object2IntOpenHashMap<>(),
            new Int2ObjectOpenHashMap<>()
        );
    }

    public BtaResourceKey<World> fromIntegerId(int integerId) {
        BtaResourceKey<World> result = fromIntegerId.get(integerId);
        if (result == null) {
            throw new RuntimeException(
                "Missing Dimension " + integerId
            );
        }
        return result;
    }

    @Nullable
    public BtaResourceKey<World> fromIntegerIdNullable(int integerId) {
        return fromIntegerId.get(integerId);
    }

    public int toIntegerId(BtaResourceKey<World> dim) {
        int result = toIntegerId.getInt(dim);
        if (result == MISSING_ID) {
            throw new RuntimeException(
                "Missing Dimension " + dim.location()
            );
        }
        return result;
    }

    public void add(BtaResourceKey<World> dimId, int intId) {
        if (toIntegerId.containsKey(dimId)) {
            throw new RuntimeException(
                "Dimension Id Record already contains " + dimId.location() + " " + this
            );
        }
        if (fromIntegerId.containsKey(intId)) {
            throw new RuntimeException(
                "Dimension Id Record already contains " + intId + " " + this
            );
        }
        toIntegerId.put(dimId, intId);
        fromIntegerId.put(intId, dimId);
        maxId = Math.max(maxId, intId);
    }

    public boolean remove(BtaResourceKey<World> dimId) {
        int intId = toIntegerId.removeInt(dimId);
        if (intId == MISSING_ID) {
            return false;
        }
        fromIntegerId.remove(intId);
        return true;
    }

    public boolean removeUnused(Set<BtaResourceKey<World>> currentDimIds) {
        boolean changed = false;
        for (BtaResourceKey<World> dimId : toIntegerId.keySet()) {
            if (!currentDimIds.contains(dimId)) {
                remove(dimId);
                changed = true;
            }
        }
        return changed;
    }

    public boolean containsDimId(BtaResourceKey<World> dimId) {
        return toIntegerId.containsKey(dimId);
    }

    public boolean containsIntId(int intId) {
        return fromIntegerId.containsKey(intId);
    }

    public static DimIntIdMap fromTag(CompoundTag tag) {
        CompoundTag intids = tag.getCompound("intids");

        Object2IntOpenHashMap<BtaResourceKey<World>> toIntegerId = new Object2IntOpenHashMap<>();
        Int2ObjectOpenHashMap<BtaResourceKey<World>> fromIntegerId = new Int2ObjectOpenHashMap<>();

        intids.getAllKeys().forEach(dim -> {
            if (intids.contains(dim)) {
                int intid = intids.getInt(dim);
                BtaResourceKey<World> dimId = Helper.dimIdToKey(dim);
                toIntegerId.put(dimId, intid);
                fromIntegerId.put(intid, dimId);
            }
        });

        return new DimIntIdMap(
            toIntegerId, fromIntegerId
        );
    }

    public CompoundTag toTag(Predicate<BtaResourceKey<World>> filter) {
        CompoundTag intids = new CompoundTag();
        toIntegerId.forEach((key, intid) -> {
            if (filter.test(key)) {
                intids.put(key.location().toString(), IntTag.valueOf(intid));
            }
        });

        CompoundTag result = new CompoundTag();
        result.put("intids", intids);
        return result;
    }

    public Set<BtaResourceKey<World>> getDimIdSet() {
        return Collections.unmodifiableSet(toIntegerId.keySet());
    }

    public int getNextIntegerId() {
        return maxId + 1;
    }

    @Override
    public String toString() {
        return toIntegerId.object2IntEntrySet().stream()
            .sorted(Comparator.comparingInt(e -> e.getIntValue()))
            .map(e -> e.getKey().location().toString() + " -> " + e.getIntValue())
            .collect(Collectors.joining("\n"));
    }
}
