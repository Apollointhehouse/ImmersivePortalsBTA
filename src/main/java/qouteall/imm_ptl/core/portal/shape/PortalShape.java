package qouteall.imm_ptl.core.portal.shape;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.SectionPos;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import net.minecraft.core.util.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.BoxPredicateF;
import qouteall.q_misc_util.my_util.Plane;
import qouteall.q_misc_util.my_util.RayTraceResult;
import qouteall.q_misc_util.my_util.TriangleConsumer;

import java.util.List;

public interface PortalShape {
    public boolean isPlanar();

    /**
     * @param limitSize true when it's not a global portal.
     *                  having too big bounding box cause lag
     * @param boxExpand
     */
    public AABB getBoundingBox(
        UnilateralPortalState portalState, boolean limitSize,
        double boxExpand
    );

    public double roughDistanceToPortalShape(
        UnilateralPortalState portalState, Vector3d pos
    );

    public @Nullable RayTraceResult raytracePortalShapeByLocalPos(
        UnilateralPortalState portalState,
        Vector3d localFrom, Vector3d localTo, double leniency
    );

    public default @Nullable RayTraceResult raytracePortalShape(
        UnilateralPortalState portalState,
        Vector3d from, Vector3d to,
        double leniency
    ) {
        Vector3d localFrom = portalState.transformGlobalToLocal(from);
        Vector3d localTo = portalState.transformGlobalToLocal(to);

        RayTraceResult hit = raytracePortalShapeByLocalPos(
            portalState, localFrom, localTo, leniency
        );

        if (hit != null) {
            return new RayTraceResult(
                hit.t(),
                portalState.transformLocalToGlobal(hit.hitPos()),
                portalState.transformVecLocalToGlobal(hit.surfaceNormal())
            );
        }

        return null;
    }

    public @Nullable Plane getOuterClipping(
        UnilateralPortalState portalState
    );

    public @Nullable Plane getInnerClipping(
        UnilateralPortalState thisSideState,
        UnilateralPortalState otherSideState,
        Portal portal
    );

    public default @Nullable List<Plane> getNearbyPortalPlanes(
        UnilateralPortalState portalState,
        AABB box
    ) {
        Plane outerClipping = getOuterClipping(portalState);
        if (outerClipping != null) {
            return List.of(outerClipping);
        }
        else {
            return null;
        }
    }

    public PortalShape getFlipped();

    public PortalShape getReverse();

    public boolean roughTestVisibility(
        UnilateralPortalState portalState,
        Vector3d cameraPos,
        boolean isIrisShaderOn
    );

    @Environment(EnvType.CLIENT)
    public void renderViewAreaMesh(
        Vector3d portalOriginRelativeToCamera,
        UnilateralPortalState portalState,
        TriangleConsumer vertexOutput,
        boolean isGlobalPortal
    );

    public boolean canCollideWith(
        Portal portal,
        UnilateralPortalState portalState,
        Vector3d entityEyePos, AABB entityBoundingBox
    );

    public default boolean isBoxInPortalProjection(
        UnilateralPortalState portalState, AABB box
    ) {
        Vector3d[] vertexes = Helper.eightVerticesOf(box);

        Vector3d originPos = portalState.position();

        Vector3d[] transformed = new Vector3d[vertexes.length];

        for (int i = 0; i < transformed.length; i++) {
            transformed[i] = portalState.transformGlobalToLocal(vertexes[i]);
        }

        double minX = transformed[0].x();
        double maxX = minX;
        double minY = transformed[0].y();
        double maxY = minY;
        double minZ = transformed[0].z();
        double maxZ = minZ;

        for (int i = 1; i < 8; i++) {
            Vector3d v = transformed[i];
            minX = Math.min(minX, v.x());
            maxX = Math.max(maxX, v.x());
            minY = Math.min(minY, v.y());
            maxY = Math.max(maxY, v.y());
            minZ = Math.min(minZ, v.z());
            maxZ = Math.max(maxZ, v.z());
        }

        return isLocalBoxInPortalProjection(
            portalState, minX, minY, minZ, maxX, maxY, maxZ
        );
    }

    public boolean isLocalBoxInPortalProjection(
        UnilateralPortalState portalState,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ
    );

    public default @Nullable VoxelShape getThisSideCollisionExclusion(
        UnilateralPortalState portalState
    ) {
        return null;
    }

    /**
     * Entities are pushed out when the other side of the portal is not yet loaded.
     */
    public Vector3d getMovementForPushingEntityOutOfPortal(
        Portal portal, UnilateralPortalState portalState,
        Entity entity, Vector3d attemptedMove
    );

    public PortalShape cloneIfNecessary();

    @Environment(EnvType.CLIENT)
    public default boolean canDoOuterFrustumCulling() {
        return false;
    }

    // the func returns true for culled, inputs camera-coord box
    @Environment(EnvType.CLIENT)
    public default @Nullable BoxPredicateF getInnerFrustumCullingFunc(
        Portal portal, Vector3d cameraPos
    ) {
        return null;
    }

    /**
     * Currently, this is only used in calculating active collision box that's used in position validation.
     */
    public default @Nullable AABB transformEntityActiveCollisionBox(Portal portal, AABB box, Entity entity) {
        return box;
    }

    @Environment(EnvType.CLIENT)
    public default @Nullable BoxPredicateF getOuterFrustumCullingFunc(
        Portal portal, Vector3d cameraPos
    ) {
        return null;
    }

    // TODO
    @Environment(EnvType.CLIENT)
    public default @Nullable SectionPos getModifiedVisibleSectionIterationOrigin(
        Portal portal, Vector3d cameraPos
    ) {
        return null;
    }

    public boolean shouldRenderInside(Portal portal, AABB box);
}
