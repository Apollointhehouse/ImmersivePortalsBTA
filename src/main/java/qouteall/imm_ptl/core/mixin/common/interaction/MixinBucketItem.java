package qouteall.imm_ptl.core.mixin.common.interaction;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.BucketItem;
import net.minecraft.core.world.ClipContext;
import net.minecraft.core.world.World;
import net.minecraft.core.util.phys.BlockHitResult;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.portal.PortalUtils;

import java.util.ArrayList;

@Mixin(BucketItem.class)
public class MixinBucketItem {
    @Redirect(
        method = "use",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/BucketItem;getPlayerPOVHitResult(Lnet/minecraft/world/level/World;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;"
        )
    )
    private BlockHitResult redirectRayTrace(
        World level, Player player, ClipContext.Fluid fluid,
        @Local(argsOnly = true) LocalRef<World> worldRef
    ) {
        double distance = 5.0;
        Vector3d eyePos = player.getEyePosition();
        Vector3d viewVector = player.getViewVector(1);
        PortalUtils.PortalAwareRaytraceResult r = PortalUtils.portalAwareRayTraceFull(
            player.level(),
            eyePos,
            viewVector,
            distance, // TODO un-hardcode in future versions
            player,
            ClipContext.Block.OUTLINE, fluid,
            new ArrayList<>(),
            1
        );

        if (r != null) {
            worldRef.set(r.world());
            return r.hitResult();
        }
        else {
            Vector3d dest = eyePos.add(viewVector.scale(distance));
            return BlockHitResult.miss(
                dest,
                Direction.getNearest(viewVector.x, viewVector.y, viewVector.z),
                BlockPos.containing(dest)
            );
        }
    }
}
