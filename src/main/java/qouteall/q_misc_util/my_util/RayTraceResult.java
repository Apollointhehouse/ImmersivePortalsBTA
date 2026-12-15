package qouteall.q_misc_util.my_util;

import org.joml.Vector3d;

public record RayTraceResult(
    double t, Vector3d hitPos, Vector3d surfaceNormal
) {}
