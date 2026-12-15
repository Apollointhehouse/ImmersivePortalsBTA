package qouteall.imm_ptl.core.mixin.common.position_sync;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import qouteall.imm_ptl.core.ducks.IEPlayerMoveC2SPacket;

@Mixin(ServerboundMovePlayerPacket.class)
public class MixinServerboundMovePlayerPacket_S implements IEPlayerMoveC2SPacket {
    private BtaResourceKey<World> playerDimension;

    @Override
    public BtaResourceKey<World> ip_getPlayerDimension() {
        return playerDimension;
    }

    @Override
    public void ip_setPlayerDimension(BtaResourceKey<World> dim) {
        playerDimension = dim;
    }


}
