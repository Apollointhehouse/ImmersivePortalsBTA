package qouteall.imm_ptl.core.ducks;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.World;

public interface IEPlayerPositionLookS2CPacket {
    ResourceKey<World> ip_getPlayerDimension();

    void ip_setPlayerDimension(ResourceKey<World> dimension);
}
