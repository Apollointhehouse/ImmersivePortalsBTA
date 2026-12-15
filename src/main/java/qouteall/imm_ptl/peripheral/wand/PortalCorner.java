package qouteall.imm_ptl.peripheral.wand;

import com.mojang.logging.LogUtils;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.q_misc_util.my_util.Circle;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.Plane;
import qouteall.q_misc_util.my_util.Sphere;

public enum PortalCorner {
    LEFT_BOTTOM, LEFT_TOP, RIGHT_BOTTOM, RIGHT_TOP;

    private static final Logger LOGGER = LogUtils.getLogger();

    public int getXSign() {
        return switch (this) {
            case LEFT_BOTTOM, LEFT_TOP -> -1;
            case RIGHT_BOTTOM, RIGHT_TOP -> 1;
        };
    }

    public int getYSign() {
        return switch (this) {
            case LEFT_BOTTOM, RIGHT_BOTTOM -> -1;
            case LEFT_TOP, RIGHT_TOP -> 1;
        };
    }

    public Vector3d getOffset(Portal portal) {
        return portal.getAxisW().scale((portal.getWidth() / 2) * getXSign())
            .add(portal.getAxisH().scale((portal.getHeight() / 2) * getYSign()));
    }

    public Vector3d getPos(Portal portal) {
        return portal.getOriginPos().add(getOffset(portal));
    }

    public Vector3d getOffset(UnilateralPortalState ups) {
        return ups.getAxisW().scale((ups.width() / 2) * getXSign())
            .add(ups.getAxisH().scale((ups.height() / 2) * getYSign()));
    }

    public Vector3d getPos(UnilateralPortalState ups) {
        return ups.position().add(getOffset(ups));
    }

    public static UnilateralPortalState performDragWithNoLockedCorner(
        UnilateralPortalState originalState,
        PortalCorner freeCorner, Vector3d freePos
    ) {
        // simply move the portal
        Vector3d offset = freeCorner.getOffset(originalState);
        Vector3d newPos = freePos.subtract(offset);

        return new UnilateralPortalState.Builder()
            .from(originalState)
            .position(newPos)
            .build();
    }

    @Nullable
    public static UnilateralPortalState performDragWith1LockedCorner(
        UnilateralPortalState originalState,
        PortalCorner lockedCorner, Vector3d lockedPos,
        PortalCorner freeCorner, Vector3d freePos
    ) {
        // rotate the portal along the locked corner and do scaling

        Vector3d originalFreeCornerPos = freeCorner.getPos(originalState);

        Vector3d originalOffset = originalFreeCornerPos.subtract(lockedPos);
        Vector3d newOffset = freePos.subtract(lockedPos);

        if (originalOffset.lengthSqr() < 0.001 || newOffset.lengthSqr() < 0.001) {
            return null;
        }

        double dot = originalOffset.normalize().dot(newOffset.normalize());

        DQuaternion rotation;
        if (Math.abs(dot) > 0.99999) {
            // the rotation cannot be determined if the two vecs are parallel
            rotation = null;
        }
        else {
            rotation = DQuaternion.getRotationBetween(originalOffset, newOffset);
        }

        double scaling = newOffset.length() / originalOffset.length();

        Vector3d offset = originalState.position().subtract(lockedPos).scale(scaling);

        if (rotation != null) {
            offset = rotation.rotate(offset);
        }

        Vector3d newOrigin = lockedPos.add(offset);

        DQuaternion newOrientation = rotation == null ? originalState.orientation() :
            rotation.hamiltonProduct(originalState.orientation());

        double newWidth = originalState.width() * scaling;
        double newHeight = originalState.height() * scaling;

        return new UnilateralPortalState.Builder()
            .from(originalState)
            .position(newOrigin)
            .orientation(newOrientation)
            .width(newWidth)
            .height(newHeight)
            .build();
    }

    public static record DraggingConstraint(
        @Nullable Plane plane,
        @Nullable Sphere sphere
    ) {
        @Nullable
        public Vector3d constrain(Vector3d pos) {
            if (sphere != null) {
                if (plane != null) {
                    Circle circle = sphere.getIntersectionWithPlane(plane);

                    if (circle == null) {
                        return null;
                    }

                    return circle.projectToCircle(pos);
                }
                else {
                    // limit on sphere
                    return sphere.projectToSphere(pos);
                }
            }
            else {
                if (plane != null) {
                    // limit on plane
                    return plane.getProjection(pos);
                }
                else {
                    // no limit
                    return pos;
                }
            }
        }
    }

    /**
     * two cases
     * 1. the two locked corners are on one edge
     * 2. the two locked corners are diagonal
     * <p>
     * in case 1
     * (locked1 - locked2) (locked2 - free) = 0
     * the free point is in a plane
     * <p>
     * in case 2
     * (locked1 - free) (locked2 - free) = 0
     * let center = (locked1 + locked2) / 2
     * locked1 = center + (locked1 - center)
     * => (center - free + (locked1 - center)) (center - free - (locked1 - center)) = 0
     * => (center - free)^2 = (locked1 - center)^2
     * the free point is in a sphere
     * <p>
     * if the aspect ratio is locked, |free - locked1| = k |free - locked2|
     * => (free - locked1)^2 = k^2 (free - locked2)^2
     * => (free - center - (locked1 - center))^2 = k^2 (free - center + (locked1 - center))
     * => 2 (locked1 - center)^2 - 2 (free - center) (locked1 - center) =
     * k^2 ( 2 (locked1 - center)^2 + 2 (free - center) (locked1 - center) )
     * => (1 - k^2) (locked1 - center)^2 = (1 + k^2) (free - center) (locked1 - center)
     * => (free - center) (locked1 - center) = ((1 - k^2) / (1 + k^2)) (locked1 - center)^2
     * the free point is also limited in a plane
     */
    public static DraggingConstraint getDraggingConstraintWith2LockedCorners(
        PortalCorner lockedCorner1, Vector3d lockedPos1,
        PortalCorner lockedCorner2, Vector3d lockedPos2,
        PortalCorner freeCorner
    ) {
        int corner1XSign = lockedCorner1.getXSign();
        int corner1YSign = lockedCorner1.getYSign();
        int corner2XSign = lockedCorner2.getXSign();
        int corner2YSign = lockedCorner2.getYSign();
        int freeCornerXSign = freeCorner.getXSign();
        int freeCornerYSign = freeCorner.getYSign();

        if (corner1XSign == corner2XSign || corner1YSign == corner2YSign) {
            // case 1
            // plane: (locked1 - locked2) (locked2 - free) = 0

            if (freeCornerXSign == corner1XSign || freeCornerYSign == corner1YSign) {
                // the free corner is close to the lockedCorner1
                Vector3d planeNormal = lockedPos2.subtract(lockedPos1);
                Plane plane = new Plane(lockedPos1, planeNormal);

                return new DraggingConstraint(
                    plane, null
                );
            }
            else {
                // the free corner is close the lockedCorner2
                Vector3d planeNormal = lockedPos1.subtract(lockedPos2);
                Plane plane = new Plane(lockedPos2, planeNormal);

                return new DraggingConstraint(
                    plane, null
                );
            }
        }
        else {
            // case 2
            // sphere: (free - center)^2 = (locked1 - center)^2
            Vector3d center = lockedPos1.add(lockedPos2).scale(0.5);
            double radius = lockedPos1.distanceTo(lockedPos2) * 0.5;

            return new DraggingConstraint(
                null,
                new Sphere(center, radius)
            );

            // aspect ratio lock not implemented yet
        }
    }

    @Nullable
    public static UnilateralPortalState performDragWith2LockedCorners(
        UnilateralPortalState originalState,
        PortalCorner lockedCorner1, Vector3d lockedPos1,
        PortalCorner lockedCorner2, Vector3d lockedPos2,
        PortalCorner freeCorner, Vector3d freePos
    ) {
        DraggingConstraint constraint = getDraggingConstraintWith2LockedCorners(
            lockedCorner1, lockedPos1,
            lockedCorner2, lockedPos2,
            freeCorner
        );

        Vector3d freePosLimited = constraint.constrain(freePos);

        if (freePosLimited == null) {
            return null;
        }

        // determine the 4 vertices of the portal
        Vector3d[][] vertices = new Vector3d[2][2];

        int corner1XSign = lockedCorner1.getXSign();
        int corner1YSign = lockedCorner1.getYSign();
        int corner2XSign = lockedCorner2.getXSign();
        int corner2YSign = lockedCorner2.getYSign();
        int freeCornerXSign = freeCorner.getXSign();
        int freeCornerYSign = freeCorner.getYSign();

        vertices[corner1XSign == -1 ? 0 : 1][corner1YSign == -1 ? 0 : 1] = lockedPos1;
        vertices[corner2XSign == -1 ? 0 : 1][corner2YSign == -1 ? 0 : 1] = lockedPos2;
        vertices[freeCornerXSign == -1 ? 0 : 1][freeCornerYSign == -1 ? 0 : 1] = freePosLimited;

        for (int cx = 0; cx <= 1; cx++) {
            for (int cy = 0; cy <= 1; cy++) {
                if (vertices[cx][cy] == null) {
                    Vector3d sideVertex1 = vertices[1 - cx][cy];
                    Vector3d sideVertex2 = vertices[cx][1 - cy];
                    Vector3d diagonalVertex = vertices[1 - cx][1 - cy];
                    Vector3d v1 = sideVertex1.subtract(diagonalVertex);
                    Vector3d v2 = sideVertex2.subtract(diagonalVertex);
                    vertices[cx][cy] = diagonalVertex.add(v1).add(v2);
                }
            }
        }

        Vector3d horizontalAxis = vertices[1][0].subtract(vertices[0][0]);
        Vector3d verticalAxis = vertices[0][1].subtract(vertices[0][0]);
        Vector3d axisW = horizontalAxis.normalize();
        Vector3d axisH = verticalAxis.normalize();
        Vector3d normal = axisW.cross(axisH);

        if (Math.abs(axisW.dot(axisH)) > 0.01) {
            LOGGER.error("The dragged portal vertices are ill-formed");
            return null;
        }

        DQuaternion orientation = DQuaternion.matrixToQuaternion(axisW, axisH, normal);

        return new UnilateralPortalState.Builder()
            .dimension(originalState.dimension())
            .position(vertices[0][0].add(vertices[1][1]).scale(0.5))
            .orientation(orientation)
            .width(horizontalAxis.length())
            .height(verticalAxis.length())
            .build();
    }
}
