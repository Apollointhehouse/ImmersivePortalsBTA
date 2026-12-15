package qouteall.q_misc_util.my_util;

import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;

public record Circle(Plane plane, Vector3d circleCenter, double radius) {

    @Nullable
    public Vector3d projectToCircle(Vector3d pos) {
        Vector3d projection = plane.getProjection(pos);
        Vector3d offset = projection.subtract(circleCenter);

        if (offset.lengthSqr() < 0.001) {
            return null;
        }

        return offset.normalize().scale(radius).add(circleCenter);
    }

}
