package qouteall.q_misc_util.my_util;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;

public record WithDim<T>(
    BtaResourceKey<World> dimension,
    T value
) {
}
