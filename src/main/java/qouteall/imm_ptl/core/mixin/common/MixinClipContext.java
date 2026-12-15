package qouteall.imm_ptl.core.mixin.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.world.BlockGetter;
import net.minecraft.core.world.ClipContext;
import net.minecraft.core.world.World;
import net.minecraft.core.world.block.state.BlockState;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import net.minecraft.core.util.phys.shapes.CollisionContext;
import net.minecraft.core.util.phys.shapes.Shapes;
import net.minecraft.core.util.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.ducks.IERayTraceContext;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalPlaceholderBlock;

@Mixin(ClipContext.class)
public abstract class MixinClipContext implements IERayTraceContext {
    @Shadow
    @Final
    @Mutable
    private Vector3d from;

    @Shadow
    @Final
    @Mutable
    private Vector3d to;

    @Shadow
    @Final
    private ClipContext.Block block;

    @Shadow
    @Final
    private CollisionContext collisionContext;

    @Override
    public IERayTraceContext ip_setStart(Vector3d newStart) {
        from = newStart;
        return this;
    }

    @Override
    public IERayTraceContext ip_setEnd(Vector3d newEnd) {
        to = newEnd;
        return this;
    }

    // portal placeholder does not have outline if colliding with portal
    // placeholder blocks entity view
    @Inject(
        at = @At("HEAD"),
        method = "Lnet/minecraft/world/level/ClipContext;getBlockShape(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        cancellable = true
    )
    private void onGetBlockShape(
        BlockState blockState,
        BlockGetter blockView,
        BlockPos blockPos,
        CallbackInfoReturnable<VoxelShape> cir
    ) {
        if (blockState.getBlock() == PortalPlaceholderBlock.instance) {
            if (block == ClipContext.Block.OUTLINE) {
                if (blockView instanceof World world) {
                    boolean intersectingWithPortal = McHelper.traverseEntitiesByBox(
                        Portal.class,
                        world,
                        new AABB(blockPos),
                        IPGlobal.maxNormalPortalRadius,
                        p -> McHelper.placeholder
                    ) != null;

                    if (intersectingWithPortal) {
                        cir.setReturnValue(Shapes.empty());
                    }
                }
            }

            // TODO disable non-player entity view through placeholder block?
        }
    }
}
