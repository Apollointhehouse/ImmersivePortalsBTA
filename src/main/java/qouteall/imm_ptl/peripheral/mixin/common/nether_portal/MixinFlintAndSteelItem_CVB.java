package qouteall.imm_ptl.peripheral.mixin.common.nether_portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.World;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.InteractionResult;
import net.minecraft.core.entity.Pose;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.FlintAndSteelItem;
import net.minecraft.core.item.context.UseOnContext;
import net.minecraft.core.world.World;
import net.minecraft.core.world.LevelAccessor;
import net.minecraft.core.world.block.Block;
import net.minecraft.core.world.block.Blocks;
import net.minecraft.core.world.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.portal.BreakableMirror;
import qouteall.imm_ptl.peripheral.PeripheralModMain;
import qouteall.imm_ptl.peripheral.portal_generation.IntrinsicPortalGeneration;

@Mixin(FlintAndSteelItem.class)
public class MixinFlintAndSteelItem_CVB {
    @Inject(method = "Lnet/minecraft/world/item/FlintAndSteelItem;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
    private void onUseFlintAndSteel(
        UseOnContext context,
        CallbackInfoReturnable<InteractionResult> cir
    ) {
        LevelAccessor world = context.getLevel();
        if (!world.isClientSide()) {
            BlockPos targetPos = context.getClickedPos();
            Direction side = context.getClickedFace();
            BlockPos firePos = targetPos.relative(side);
            BlockState targetBlockState = world.getBlockState(targetPos);
            Block targetBlock = targetBlockState.getBlock();
            if (BreakableMirror.isGlass(((World) world), targetPos) && IPGlobal.enableMirrorCreation) {
                BreakableMirror mirror = BreakableMirror.createMirror(
                    ((World) world), targetPos, side
                );
                cir.setReturnValue(InteractionResult.SUCCESS);
                return;
            }
            else if (targetBlock == PeripheralModMain.portalHelperBlock) {
                boolean result = IntrinsicPortalGeneration.activatePortalHelper(
                    ((World) world),
                    firePos
                );
                cir.setReturnValue(InteractionResult.SUCCESS);
                return;
            }
            else if (targetBlock == Blocks.OBSIDIAN) {
                Player player = context.getPlayer();
                if (player != null) {
                    if (player.getPose() == Pose.CROUCHING) {
                        boolean succeeded = IntrinsicPortalGeneration.onCrouchingPlayerIgnite(
                            ((World) world),
                            ((ServerPlayer) player),
                            firePos
                        );
                        if (succeeded) {
                            cir.setReturnValue(InteractionResult.SUCCESS);
                            return;
                        }
                    }
                    boolean succ = IntrinsicPortalGeneration.onFireLitOnObsidian(
                        ((World) world),
                        firePos,
                        player
                    );
                    if (succ) {
                        // it won't create the fire block
                        cir.setReturnValue(InteractionResult.SUCCESS);
                        return;
                    }
                }
            }
        }
    }
}
