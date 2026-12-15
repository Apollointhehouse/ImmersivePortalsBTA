package qouteall.q_misc_util.my_util;

import org.joml.Vector3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record Plane(Vector3d pos, Vector3d normal) {
    public Plane(Vector3d pos, Vector3d normal) {
        this.pos = pos;
        this.normal = normal.normalize();
    }

    public double getDistanceTo(Vector3d point) {
        return normal.dot(point.subtract(pos));
    }

    public double getDistanceTo(double x, double y, double z) {
        return normal.x() * (x - pos.x()) + normal.y() * (y - pos.y()) + normal.z() * (z - pos.z());
    }

    @NotNull
    public Vector3d getProjection(Vector3d point) {
        return point.subtract(normal.scale(getDistanceTo(point)));
    }

    public Vector3d getReflection(Vector3d point) {
        return point.subtract(normal.scale(2 * getDistanceTo(point)));
    }

    public boolean isPointOnPositiveSide(Vector3d point) {
        return getDistanceTo(point) > 0;
    }

    public Plane move(double distance) {
        return new Plane(pos.add(normal.scale(distance)), normal);
    }

    public Plane getOpposite() {
        return new Plane(pos, normal.scale(-1));
    }

    public @Nullable Vector3d rayTrace(Vector3d origin, Vector3d vec) {
        double t = rayTraceGetT(origin, vec);

        if (Double.isNaN(t)) {
            return null;
        }

        if (t < 0) {
            return null;
        }

        return origin.add(vec.scale(t));
    }

    /**
     * @param lineOrigin the origin of the line
     * @param lineVec    the direction of the line (not necessarily normalized)
     * @return the t value of the line equation (lineOrigin + lineVec * t) that intersects with the plane
     * or NaN if the line is parallel to the plane
     */
    public double rayTraceGetT(Vector3d lineOrigin, Vector3d lineVec) {
        double lineVecProjectToNormal = normal.dot(lineVec);
        if (Math.abs(lineVecProjectToNormal) < 0.00001) {
            return Double.NaN;
        }
        return -getDistanceTo(lineOrigin) / lineVecProjectToNormal;
    }

    /**
     * Same as the above but avoids allocation (Waiting for Project Valhalla)
     */
    public double rayTraceGetT(
        double lineOriginX, double lineOriginY, double lineOriginZ,
        double lineVecX, double lineVecY, double lineVecZ
    ) {
        double lineVecProjectToNormal =
            normal.x() * lineVecX + normal.y() * lineVecY + normal.z() * lineVecZ;
        if (Math.abs(lineVecProjectToNormal) < 0.00001) {
            return Double.NaN;
        }
        return -getDistanceTo(lineOriginX, lineOriginY, lineOriginZ) / lineVecProjectToNormal;
    }

    public @Nullable Vector3d intersectionWithLineSegment(Vector3d lineP1, Vector3d lineP2) {
        Vector3d lineVec = lineP2.subtract(lineP1);
        double t = rayTraceGetT(lineP1, lineVec);

        if (Double.isNaN(t)) {
            return null;
        }

        if (t < 0 || t > 1) {
            return null;
        }

        return lineP1.add(lineVec.scale(t));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Plane plane = (Plane) o;
        return pos.equals(plane.pos) &&
            normal.equals(plane.normal);
    }

    @Override
    public String toString() {
        return "Plane{" +
            "pos=" + pos +
            ", normal=" + normal +
            '}';
    }

    public static Plane interpolate(Plane a, Plane b, double progress) {
        Vector3d pos = a.pos.lerp(b.pos, progress);
        Vector3d normal = a.normal.lerp(b.normal, progress).normalize();
        return new Plane(pos, normal);
    }

    public Plane getParallelPlane(Vector3d pos) {
        return new Plane(pos, normal);
    }

    // (p - origin) * normal > 0
    // p * normal - origin * normal > 0
    // planeX * x + planeY * y + planeZ * z + planeW > 0
    // planeX = normal.x  planeY = normal.y  planeZ = normal.z  planeW = -origin * normal
    public double getEquationX() {
        return normal.x();
    }

    public double getEquationY() {
        return normal.y();
    }

    public double getEquationZ() {
        return normal.z();
    }

    public double getEquationW() {
        return -normal.dot(pos);
    }
}
