package qouteall.imm_ptl.core.mixin.client.collisions;

import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.world.pos.TilePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.ducks.IEEntity;

@Mixin(PlayerLocal.class)
public class MixinPlayerLocal {
//    // avoid beingpushed out of blocks by the blocks on the other facing of the portal
//    @Inject(
//        method = "Lnet/minecraft/client/player/PlayerLocal;suffocatesAt(Lnet/minecraft/core/TilePos;)Z",
//        at = @At("HEAD"),
//        cancellable = true
//    )
//    private void onCannotFitAt(TilePos pos, CallbackInfoReturnable<Boolean> cir) {
//        if (((IEEntity) this).ip_isRecentlyCollidingWithPortal()) {
//            cir.setReturnValue(false);
//            cir.cancel();
//        }
//    }
}
