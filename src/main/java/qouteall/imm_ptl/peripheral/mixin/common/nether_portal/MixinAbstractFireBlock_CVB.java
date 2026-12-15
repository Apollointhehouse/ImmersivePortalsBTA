package qouteall.imm_ptl.peripheral.mixin.common.nether_portal;

import net.minecraft.core.TilePos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.World;
import net.minecraft.core.world.LevelAccessor;
import net.minecraft.core.world.block.BaseFireBlock;
import net.minecraft.core.world.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.platform_specific.O_O;
import qouteall.imm_ptl.peripheral.portal_generation.IntrinsicPortalGeneration;

import java.util.Optional;

@Mixin(BaseFireBlock.class)
public class MixinAbstractFireBlock_CVB {
    @Redirect(
        method = "Lnet/minecraft/world/level/block/BaseFireBlock;onPlace(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/World;Lnet/minecraft/core/TilePos;Lnet/minecraft/world/level/block/state/BlockState;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalShape;findEmptyPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/TilePos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"
        )
    )
    Optional<PortalShape> redirectCreateAreaHelper(LevelAccessor worldAccess, TilePos TilePos, Direction.Axis axis) {
        if (IPGlobal.netherPortalMode == IPGlobal.NetherPortalMode.disabled) {
            return Optional.empty();
        }

        if (IPGlobal.netherPortalMode == IPGlobal.NetherPortalMode.vanilla) {
            return PortalShape.findEmptyPortalShape(worldAccess, TilePos, axis);
        }

        if (isNearObsidian(worldAccess, TilePos)) {
            IntrinsicPortalGeneration.onFireLitOnObsidian(
                ((World) worldAccess),
                TilePos,
                null
            );
        }

        return Optional.empty();
    }

    private static boolean isNearObsidian(LevelAccessor access, TilePos TilePos) {
        for (Direction value : Direction.values()) {
            if (O_O.isObsidian(access.getBlockState(TilePos.relative(value)))) {
                return true;
            }
        }
        return false;
    }

    // allow lighting fire on the side of obsidian
    // for lighting horizontal portals
    @Redirect(
        method = "Lnet/minecraft/world/level/block/BaseFireBlock;isPortal(Lnet/minecraft/world/level/World;Lnet/minecraft/core/TilePos;Lnet/minecraft/core/Direction;)Z",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/Optional;isPresent()Z"
        )
    )
    private static boolean redirectIsPresent(Optional optional) {
        if (IPGlobal.netherPortalMode != IPGlobal.NetherPortalMode.vanilla) {
            return true;
        }
        else {
            return optional.isPresent();
        }
    }
}
