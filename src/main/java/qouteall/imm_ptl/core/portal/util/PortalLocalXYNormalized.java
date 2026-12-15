package qouteall.imm_ptl.core.portal.util;

import org.joml.Vector3d;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;

// nx and ny are from 0 to 1
public record PortalLocalXYNormalized(double nx, double ny) {
    public Vector3d getOffset(UnilateralPortalState state) {
        return state.orientation().rotate(new Vector3d(
            (nx - 0.5) * state.width(), (ny - 0.5) * state.height(), 0
        ));
    }

    public Vector3d getPos(UnilateralPortalState state) {
        return state.position().add(getOffset(state));
    }

    public Vector3d getOffset(Portal portal) {
        return portal.getAxisW().scale((nx - 0.5) * portal.getWidth())
            .add(portal.getAxisH().scale((ny - 0.5) * portal.getHeight()));
    }

    public Vector3d getPos(Portal portal) {
        return portal.getOriginPos().add(getOffset(portal));
    }

    public static PortalLocalXYNormalized fromOffset(UnilateralPortalState state, Vector3d offset) {
        Vector3d localPos = state.orientation().getConjugated().rotate(offset);
        return new PortalLocalXYNormalized(
            localPos.x / state.width() + 0.5,
            localPos.y / state.height() + 0.5
        );
    }

    public static PortalLocalXYNormalized fromPos(UnilateralPortalState state, Vector3d pos) {
        return fromOffset(state, pos.subtract(state.position()));
    }

    public static PortalLocalXYNormalized fromOffset(Portal portal, Vector3d offset) {
        return new PortalLocalXYNormalized(
            portal.getAxisW().dot(offset) / portal.getWidth() + 0.5,
            portal.getAxisH().dot(offset) / portal.getHeight() + 0.5
        );
    }

    public static PortalLocalXYNormalized fromPos(Portal portal, Vector3d pos) {
        return fromOffset(portal, pos.subtract(portal.getOriginPos()));
    }

    public PortalLocalXYNormalized clamp() {
        return new PortalLocalXYNormalized(
            Math.min(Math.max(nx, 0), 1),
            Math.min(Math.max(ny, 0), 1)
        );
    }

    public PortalLocalXYNormalized snapToGrid(int gridCount) {
        return new PortalLocalXYNormalized(
            ((double) Math.round(nx * gridCount)) / gridCount,
            ((double) Math.round(ny * gridCount)) / gridCount
        );
    }

    public boolean isValid() {
        return nx >= 0 && nx <= 1 && ny >= 0 && ny <= 1;
    }

    public boolean isCloseTo(PortalLocalXYNormalized another, double maxDistance) {
        double distSq = (nx - another.nx) * (nx - another.nx) + (ny - another.ny) * (ny - another.ny);
        return distSq < maxDistance * maxDistance;
    }

    public PortalLocalXYNormalized add(PortalLocalXYNormalized another) {
        return new PortalLocalXYNormalized(nx + another.nx, ny + another.ny);
    }

    public PortalLocalXYNormalized subtract(PortalLocalXYNormalized another) {
        return new PortalLocalXYNormalized(nx - another.nx, ny - another.ny);
    }
}
