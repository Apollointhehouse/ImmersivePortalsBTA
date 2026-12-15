package qouteall.q_misc_util.my_util;

import org.joml.Vector3d;

public record LineSegment(Vector3d start, Vector3d end) {
    public LineSegment interpolate(LineSegment a, LineSegment b, double progress) {
        return new LineSegment(
            a.start().lerp(b.start(), progress),
            a.end().lerp(b.end(), progress)
        );
    }

    public boolean isClose(LineSegment value, double v) {
        return start().distanceToSqr(value.start()) < v * v &&
            end().distanceToSqr(value.end()) < v * v;
    }
}
