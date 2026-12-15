package qouteall.imm_ptl.core.ducks;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;

public interface IEPlayerPositionLookS2CPacket {
    BtaResourceKey<World> ip_getPlayerDimension();

    void ip_setPlayerDimension(BtaResourceKey<World> dimension);
}
