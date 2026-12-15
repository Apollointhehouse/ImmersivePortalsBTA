package qouteall.q_misc_util.my_util.animation;

import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import qouteall.q_misc_util.my_util.WithDim;

public record RenderedPoint(@Nullable WithDim<Vector3d> pos, double scale) {
    public static final RenderedPoint EMPTY = new RenderedPoint(null, 0);
}
