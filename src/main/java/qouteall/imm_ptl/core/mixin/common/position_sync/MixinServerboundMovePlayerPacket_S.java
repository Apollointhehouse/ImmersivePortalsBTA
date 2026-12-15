package qouteall.imm_ptl.core.mixin.common.position_sync;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.World;
import org.spongepowered.asm.mixin.Mixin;
import qouteall.imm_ptl.core.ducks.IEPlayerMoveC2SPacket;

@Mixin(ServerboundMovePlayerPacket.class)
public class MixinServerboundMovePlayerPacket_S implements IEPlayerMoveC2SPacket {
    private ResourceKey<World> playerDimension;

    @Override
    public ResourceKey<World> ip_getPlayerDimension() {
        return playerDimension;
    }

    @Override
    public void ip_setPlayerDimension(ResourceKey<World> dim) {
        playerDimension = dim;
    }


}
