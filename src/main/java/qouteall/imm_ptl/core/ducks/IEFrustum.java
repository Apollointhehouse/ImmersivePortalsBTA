package qouteall.imm_ptl.core.ducks;

import org.joml.Vector3d;

public interface IEFrustum {
    boolean ip_canDetermineInvisibleWithCamCoord(
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ
    );

    Vector3d ip_getViewVec3();
}
