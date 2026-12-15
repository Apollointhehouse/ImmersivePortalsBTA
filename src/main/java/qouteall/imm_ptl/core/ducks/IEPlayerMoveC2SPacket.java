package qouteall.imm_ptl.core.ducks;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;

public interface IEPlayerMoveC2SPacket {
    BtaResourceKey<World> ip_getPlayerDimension();

    void ip_setPlayerDimension(BtaResourceKey<World> dim);
}
