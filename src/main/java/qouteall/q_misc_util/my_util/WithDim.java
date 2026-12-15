package qouteall.q_misc_util.my_util;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.World;

public record WithDim<T>(
    ResourceKey<World> dimension,
    T value
) {
}
