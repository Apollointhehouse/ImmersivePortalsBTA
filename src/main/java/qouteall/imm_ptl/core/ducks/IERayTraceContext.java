package qouteall.imm_ptl.core.ducks;

import org.joml.Vector3d;

public interface IERayTraceContext {
    IERayTraceContext ip_setStart(Vector3d newStart);

    IERayTraceContext ip_setEnd(Vector3d newEnd);
}
