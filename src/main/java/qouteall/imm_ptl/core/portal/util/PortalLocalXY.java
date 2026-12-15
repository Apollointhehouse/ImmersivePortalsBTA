package qouteall.imm_ptl.core.portal.util;

import org.joml.Vector3d;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;

public record PortalLocalXY(double localX, double localY) {

    public static PortalLocalXY fromPos(Portal portal, Vector3d pos) {
        Vector3d delta = pos.subtract(portal.getOriginPos());
        return fromOffset(portal, delta);
    }

    public static PortalLocalXY fromPos(UnilateralPortalState state, Vector3d pos) {
        Vector3d delta = pos.subtract(state.position());
        return fromOffset(state, delta);
    }

    public static PortalLocalXY fromOffset(Portal portal, Vector3d offset) {
        return new PortalLocalXY(
            portal.getAxisW().dot(offset), portal.getAxisH().dot(offset)
        );
    }

    public static PortalLocalXY fromOffset(UnilateralPortalState state, Vector3d offset) {
        Vector3d result = state.orientation().getConjugated().rotate(offset);
        return new PortalLocalXY(result.x, result.y);
    }

    public Vector3d getOffset(Portal portal) {
        return portal.getAxisW().scale(localX).add(portal.getAxisH().scale(localY));
    }

    public Vector3d getOffset(UnilateralPortalState state) {
        return state.orientation().rotate(new Vector3d(localX, localY, 0));
    }

    public Vector3d getPos(Portal portal) {
        return portal.getOriginPos().add(getOffset(portal));
    }

    public Vector3d getPos(UnilateralPortalState state) {
        return state.position().add(getOffset(state));
    }
}
