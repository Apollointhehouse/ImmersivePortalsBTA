package qouteall.imm_ptl.core.mixin.client;

import net.minecraft.core.entity.Mob;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.ducks.IEEntity;
import qouteall.imm_ptl.core.portal.Portal;

@Mixin(Mob.class)
public class MixinMob_C {
    @Shadow
    protected double newPosX;

    @Shadow
    protected double newPosY;

    @Shadow
    protected double newPosZ;

    @Shadow
    protected int newPosRotationIncrements;

    // avoid entity position interpolate when crossing portal to the same dimension
    @Inject(
        method = "lerpTo",
        at = @At("RETURN")
    )
    private void onUpdateTrackedPositionAndAngles(
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        int interpolationSteps,
        CallbackInfo ci
    ) {
        Mob this_ = ((Mob) (Object) this);
        if (!IPGlobal.allowClientEntityPosInterpolation) {
            this_.setPos(x, y, z);
            return;
        }

        Portal collidingPortal = ((IEEntity) this).ip_getCollidingPortal();
        if (collidingPortal != null) {

            double dx = this_.x - newPosX;
            double dy = this_.y - newPosY;
            double dz = this_.z - newPosZ;
            if (dx * dx + dy * dy + dz * dz > 4) {
                Vector3d currPos = new Vector3d(newPosX, newPosY, newPosZ);
                McHelper.setPosAndLastTickPos(
                    this_,
                    currPos,
                    currPos.sub(McHelper.getWorldVelocity(this_))
                );
                McHelper.updateBoundingBox(this_);
            }
        }
    }
}
