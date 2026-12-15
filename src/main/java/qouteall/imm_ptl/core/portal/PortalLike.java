package qouteall.imm_ptl.core.portal;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.Plane;

import java.util.UUID;

/**
 * This is no longer needed. May be deleted in the future.
 */
public interface PortalLike {
    boolean isConventionalPortal();

    AABB getThinBoundingBox();

    Vector3d transformPoint(Vector3d pos);

    Vector3d transformLocalVec(Vector3d localVec);

    Vector3d transformLocalVecNonScale(Vector3d localVec);

    Vector3d inverseTransformLocalVec(Vector3d localVec);

    Vector3d inverseTransformPoint(Vector3d point);

    double getDistanceToNearestPointInPortal(Vector3d point);

    double getDestAreaRadiusEstimation();

    Vector3d getOriginPos();

    Vector3d getDestPos();

    World getOriginWorld();

    World getDestWorld();

    BtaResourceKey<World> getDestDim();

    @Environment(EnvType.CLIENT)
    boolean isRoughlyVisibleTo(Vector3d cameraPos);

    @Nullable
    Plane getInnerClipping();

    @Nullable
    DQuaternion getRotation();

    double getScale();

    boolean getIsGlobal();

    boolean isVisible();

    // used for super advanced frustum culling
    @Nullable
    Vector3d[] getOuterFrustumCullingVertices();

    // Scaling does not interfere camera transformation
    @Nullable
    Matrix4f getAdditionalCameraTransformation();

    @Nullable
    UUID getDiscriminator();

    boolean cannotRenderInMe(Portal portal);

    boolean isFuseView();

    boolean getDoRenderPlayer();

    boolean getHasCrossPortalCollision();

    default boolean hasScaling() {
        return Math.abs(getScale() - 1.0) > 0.01;
    }

    default BtaResourceKey<World> getOriginDim() {
        return getOriginWorld().dimension();
    }

    default boolean isOnDestinationSide(Vector3d entityPos, double valve) {
        Plane innerClipping = getInnerClipping();

        if (innerClipping == null) {
            return true;
        }

        double v = entityPos.subtract(innerClipping.pos()).dot(innerClipping.normal());
        return v > valve;
    }

    default double getSizeEstimation() {
        final Vector3d boxSize = Helper.getBoxSize(getThinBoundingBox());
        final double maxDimension = Math.max(Math.max(boxSize.x, boxSize.y), boxSize.z);
        return maxDimension;
    }

}
