package qouteall.imm_ptl.core.mixin.common.container_gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.TilePos;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.inventory.AbstractContainerMenu;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import qouteall.imm_ptl.core.block_manipulation.BlockManipulationServer;

@Mixin(AbstractContainerMenu.class)
public class MixinAbstractContainerMenu {
    @WrapOperation(
        method = "method_17696",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;canInteractWithBlock(Lnet/minecraft/core/TilePos;D)Z"
        )
    )
    private static boolean wrapDistanceToSqr(
        Player player, TilePos TilePos, double distance,
        Operation<Boolean> operation,
        @Local(argsOnly = true) World world
    ) {
        boolean canInteract = operation.call(player, TilePos, distance);
        if (canInteract) {
            return true;
        }

        return BlockManipulationServer.validateReach(player, world, TilePos);
    }
}
