package qouteall.imm_ptl.core.teleportation;

import com.mojang.logging.LogUtils;
import net.minecraft.core.entity.Entity;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalState;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.portal.shape.PortalShape;
import qouteall.q_misc_util.my_util.RayTraceResult;

import java.util.Comparator;
import java.util.List;

/**
 * Calculating teleportation between a moving portal and a moving player is tricky.
 */
public class TeleportationUtil {
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * We have to carefully calculate the relative velocity between a moving player and a moving portal.
     * The velocity in each point is different if the portal is rotating.
     * <p>
     * The velocity is calculated from the two states of the portal assuming the portal moves linearly.
     * However, this will be wrong when the portal is rotating.
     */
    public static PortalPointVelocity getPortalPointVelocity(
        PortalState lastTickState,
        PortalState thisTickState,
        Vector3d localPos
    ) {
        Vector3d lastThisSidePos = lastTickState.getThisSideState()
            .transformLocalToGlobal(localPos);
        Vector3d currentThisSidePos = thisTickState.getThisSideState()
            .transformLocalToGlobal(localPos);

        Vector3d thisSideVelocity = currentThisSidePos.subtract(lastThisSidePos);

        Vector3d lastOtherSidePos = lastTickState.transformPoint(lastThisSidePos);
        Vector3d currentOtherSidePos = thisTickState.transformPoint(currentThisSidePos);
        Vector3d otherSideVelocity = currentOtherSidePos.subtract(lastOtherSidePos);

        return new PortalPointVelocity(thisSideVelocity, otherSideVelocity);
    }

    public static void transformEntityVelocity(
        Portal portal, Entity entity,
        PortalPointVelocity portalPointVelocity,
        Vector3d oldEntityPos
    ) {
        Vector3d oldVelocityRelativeToPortal = McHelper.getWorldVelocity(entity).subtract(portalPointVelocity.thisSidePointVelocity());
        Vector3d transformedVelocityRelativeToPortal = portal.transformVelocityRelativeToPortal(oldVelocityRelativeToPortal, entity, oldEntityPos);
        Vector3d newVelocity = transformedVelocityRelativeToPortal.add(portalPointVelocity.otherSidePointVelocity());
        McHelper.setWorldVelocity(entity, newVelocity);
    }

    public static record Teleportation(
        boolean isDynamic,
        Portal portal,
        Vector3d lastWorldEyePos, Vector3d currentWorldEyePos,
        Vector3d lastLocalEyePos, Vector3d currentLocalEyePos,
        Vector3d localCollisionPoint,
        double tOfCollision,
        Vector3d worldCollisionPoint,
        Vector3d worldSurfaceNormal,
        PortalState collidingPortalState, // for a moving portal, it's the portal state at the time of collision
        PortalState lastFrameState, PortalState thisFrameState,
        PortalState lastTickState, PortalState thisTickState,
        PortalPointVelocity portalPointVelocity,
        Vector3d teleportationCheckpoint,
        Vector3d newLastTickEyePos, Vector3d newThisTickEyePos
    ) {}

    public static record PortalPointVelocity(
        Vector3d thisSidePointVelocity,
        Vector3d otherSidePointVelocity
    ) {
        public static final PortalPointVelocity ZERO = new PortalPointVelocity(Vector3d.ZERO, Vector3d.ZERO);
    }

    public static record PortalPointOffset(
        Vector3d thisSideOffset,
        Vector3d otherSideOffse
    ) {}

    private static record CollisionInfo(
        double portalLocalX, double portalLocalY,
        double tOfCollision, Vector3d collisionPos
    ) {}

    // check teleportation to an un-animated portal
    @Nullable
    public static Teleportation checkStaticTeleportation(
        Portal portal, Vector3d lastPos, Vector3d currentPos,
        Vector3d lastTickEyePos, Vector3d thisTickEyePos
    ) {
        Vector3d lastLocalPos = portal.transformFromWorldToPortalLocal(lastPos);
        Vector3d currentLocalPos = portal.transformFromWorldToPortalLocal(currentPos);

        PortalShape portalShape = portal.getPortalShape();
        UnilateralPortalState portalThisSideState = portal.getThisSideState();

        // use portal-local coordinate to simplify teleportation check
        RayTraceResult localRayTraceResult = portalShape.raytracePortalShapeByLocalPos(
            portalThisSideState,
            lastLocalPos, currentLocalPos,
            0
        );

        if (localRayTraceResult == null) {
            return null;
        }

        Vector3d worldHitPos = portalThisSideState.transformLocalToGlobal(
            localRayTraceResult.hitPos()
        );

        Vector3d newLastTickEyePos = portal.transformPoint(lastTickEyePos);
        Vector3d newThisTickEyePos = portal.transformPoint(thisTickEyePos);

        PortalState portalState = portal.getPortalState();
        return new Teleportation(
            false,
            portal,
            lastPos, currentPos,
            lastLocalPos, currentLocalPos,
            localRayTraceResult.hitPos(),
            localRayTraceResult.t(),
            worldHitPos,
            portalThisSideState.transformVecLocalToGlobal(localRayTraceResult.surfaceNormal()),
            portalState,
            portalState, portalState,
            portalState, portalState,
            PortalPointVelocity.ZERO,
            portal.transformPoint(worldHitPos),
            newLastTickEyePos, newThisTickEyePos
        );
    }

    // check teleportation to an animated portal
    @Nullable
    public static Teleportation checkDynamicTeleportation(
        Portal portal,
        PortalState lastFrameState, PortalState currentFrameState,
        Vector3d lastFrameEyePos, Vector3d currentFrameEyePos,
        PortalState lastTickState, PortalState thisTickState,
        Vector3d lastTickEyePos, Vector3d thisTickEyePos, float partialTicks
    ) {
        Vector3d lastLocalPos = lastFrameState.worldPosToPortalLocalPos(lastFrameEyePos);
        Vector3d currentLocalPos = currentFrameState.worldPosToPortalLocalPos(currentFrameEyePos);

        UnilateralPortalState portalThisSideState = portal.getThisSideState();
        PortalShape portalShape = portal.getPortalShape();

        RayTraceResult rayTraceResult = portalShape.raytracePortalShapeByLocalPos(
            portalThisSideState, lastLocalPos, currentLocalPos,
            0
        );

        if (rayTraceResult == null) {
            return null;
        }

        Vector3d localHitPos = rayTraceResult.hitPos();
        Vector3d worldHitPos = portalThisSideState.transformLocalToGlobal(localHitPos);

        PortalPointVelocity portalPointVelocity = getPortalPointVelocity(
            lastTickState, thisTickState,
            localHitPos
        );

        PortalState collisionPortalState =
            PortalState.interpolate(
                lastFrameState, currentFrameState,
                rayTraceResult.t(), false
            );
        Vector3d collisionPointMappedToThisFrame =
            thisTickState.getThisSideState()
                .transformLocalToGlobal(localHitPos);
        Vector3d collisionPointMappedToLastFrame =
            lastFrameState.getThisSideState()
                .transformLocalToGlobal(localHitPos);

        Vector3d newOtherSideLastTickPos = lastTickState.transformPoint(lastTickEyePos);
        Vector3d newOtherSideThisTickPos = thisTickState.transformPoint(thisTickEyePos);

        Vector3d newImmediateCameraPos = newOtherSideLastTickPos.lerp(newOtherSideThisTickPos, partialTicks);

        Vector3d correctImmediateCameraPos =
            collisionPortalState.transformPoint(currentFrameEyePos);

        Vector3d deltaVelocity = portalPointVelocity.otherSidePointVelocity().subtract(
            collisionPortalState.transformVec(portalPointVelocity.thisSidePointVelocity())
        );

        Vector3d offset = correctImmediateCameraPos.subtract(newImmediateCameraPos);

        newOtherSideLastTickPos = newOtherSideLastTickPos.add(offset);
        newOtherSideThisTickPos = newOtherSideThisTickPos.add(offset);

        if (portalShape.isPlanar()) {
            {
                // make sure that the end-tick pos is in portal destination side
                double dot = newOtherSideThisTickPos
                    .subtract(thisTickState.toPos)
                    .dot(thisTickState.getContentDirection());
                if (dot < 0.00001) {
                    LOGGER.info("Teleported to behind the end-tick portal destination. Corrected.");
                    Vector3d offset1 = thisTickState.getContentDirection().scale(Math.max(-dot, 0) + 0.00001);
                    newOtherSideThisTickPos = newOtherSideThisTickPos.add(offset1);
                    newOtherSideLastTickPos = newOtherSideLastTickPos.add(offset1);
                }
            }

            {
                // make sure that the end-frame camera pos in portal destination side
                newImmediateCameraPos = newOtherSideLastTickPos.lerp(newOtherSideThisTickPos, partialTicks);

                double dot = newImmediateCameraPos
                    .subtract(currentFrameState.toPos)
                    .dot(currentFrameState.getContentDirection());
                if (dot < 0.00001) {
                    LOGGER.info("Teleported to behind the end-frame portal destination. Corrected.");
                    Vector3d offset1 = currentFrameState.getContentDirection().scale(Math.max(-dot, 0) + 0.00001);
                    newOtherSideThisTickPos = newOtherSideThisTickPos.add(offset1);
                    newOtherSideLastTickPos = newOtherSideLastTickPos.add(offset1);
                }
            }

            {
                // make sure that the last-frame camera pos in portal destination side
                // the portal destination may move backwards
                newImmediateCameraPos = newOtherSideLastTickPos.lerp(newOtherSideThisTickPos, partialTicks);

                double dot = newImmediateCameraPos
                    .subtract(lastFrameState.toPos)
                    .dot(lastFrameState.getContentDirection());
                if (dot < 0.00001) {
                    LOGGER.info("Teleported to behind the last-frame portal destination. Corrected.");
                    Vector3d offset1 = lastFrameState.getContentDirection().scale(Math.max(-dot, 0) + 0.001);
                    newOtherSideThisTickPos = newOtherSideThisTickPos.add(offset1);
                    newOtherSideLastTickPos = newOtherSideLastTickPos.add(offset1);
                }
            }
        }

        Vector3d teleportationCheckpoint =
            newOtherSideLastTickPos.lerp(newOtherSideThisTickPos, partialTicks);

        return new Teleportation(
            true,
            portal,
            lastFrameEyePos, currentFrameEyePos,
            lastLocalPos, currentLocalPos,
            localHitPos,
            rayTraceResult.t(),
            worldHitPos,
            portalThisSideState.transformVecLocalToGlobal(rayTraceResult.surfaceNormal()),
            collisionPortalState,
            lastFrameState, currentFrameState,
            lastTickState, thisTickState,
            portalPointVelocity,
            teleportationCheckpoint,
            newOtherSideLastTickPos, newOtherSideThisTickPos
        );
    }

    /**
     * When the portal is rotating, the outer point velocity is bigger than inner point velocity.
     * When the player teleports through portal in a tilted manner,
     * the this-side point velocity projected to normal may be smaller than the player velocity projected to normal.
     */
    @Deprecated
    private static PortalPointVelocity getConservativePortalPointVelocity(
        PortalState lastTickState, PortalState thisTickState,
        Vector3d lastTickPos, Vector3d thisTickPos
    ) {
        List<Vector3d> localPoses = List.of(
            lastTickState.worldPosToPortalLocalPos(lastTickPos),
            lastTickState.worldPosToPortalLocalPos(thisTickPos),
            thisTickState.worldPosToPortalLocalPos(lastTickPos),
            thisTickState.worldPosToPortalLocalPos(thisTickPos)
        );

        List<PortalPointVelocity> portalPointVelocities = localPoses.stream().map(localPos ->
            getPortalPointVelocity(
                lastTickState, thisTickState,
                localPos
            )
        ).toList();

        return new PortalPointVelocity(
            portalPointVelocities.stream()
                .map(v -> v.thisSidePointVelocity)
                .max(Comparator.comparingDouble(
                    p -> p.dot(lastTickState.getNormal())
                ))
                .orElseThrow(),
            portalPointVelocities.stream()
                .map(v -> v.otherSidePointVelocity)
                .max(Comparator.comparingDouble(
                    p -> p.dot(thisTickState.getContentDirection())
                ))
                .orElseThrow()
        );
    }
}
