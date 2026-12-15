package qouteall.imm_ptl.peripheral.wand;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.q_misc_util.my_util.Circle;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.Plane;
import qouteall.q_misc_util.my_util.WithDim;

/**
 * The proto-portal's one-side when using portal wand to create new portal.
 * Will be serialized to JSON (require type adapter for dimension id).
 */
public class ProtoPortalSide {
    @NotNull
    public BtaResourceKey<World> dimension;

    @NotNull
    public Vector3d leftBottom;

    @Nullable
    public Vector3d rightBottom;

    @Nullable
    public Vector3d leftTop;

    public ProtoPortalSide(@NotNull BtaResourceKey<World> dimension, @NotNull Vector3d leftBottom) {
        this.leftBottom = leftBottom;
        this.dimension = dimension;
    }

    public ProtoPortalSide copy() {
        ProtoPortalSide newPortal = new ProtoPortalSide(dimension, leftBottom);
        newPortal.rightBottom = rightBottom;
        newPortal.leftTop = leftTop;
        return newPortal;
    }

    public Vector3d getHorizontalAxis() {
        assert rightBottom != null;
        return rightBottom.subtract(leftBottom);
    }

    public Vector3d getVerticalAxis() {
        assert leftTop != null;
        return leftTop.subtract(leftBottom);
    }

    public Vector3d getNormal() {
        return getHorizontalAxis().cross(getVerticalAxis()).normalize();
    }

    public double getWidth() {
        return getHorizontalAxis().length();
    }

    public double getHeight() {
        return getVerticalAxis().length();
    }

    public double getHeightDivWidth() {
        double width = getWidth();
        double height = getHeight();

        if (width == 0) {
            return 0;
        }

        return height / width;
    }

    @Nullable
    public ProtoPortalSide undo() {
        if (leftTop != null) {
            leftTop = null;
            return this;
        }
        if (rightBottom != null) {
            rightBottom = null;
            return this;
        }
        return null;
    }

    public boolean isComplete() {
        return leftTop != null;
    }

    @Nullable
    public WithDim<Plane> getCursorConstraintPlane() {
        if (isComplete()) {
            return null;
        }
        if (rightBottom == null) {
            return null;
        }
        return new WithDim<>(dimension, new Plane(leftBottom, getHorizontalAxis()));
    }

    @Nullable
    public WithDim<Circle> getCursorConstraintCircle(double heightDivWidth) {
        if (isComplete()) {
            return null;
        }

        if (rightBottom == null) {
            return null;
        }

        WithDim<Plane> plane = getCursorConstraintPlane();
        Validate.notNull(plane);

        Vector3d horizontalAxis = getHorizontalAxis();
        double width = horizontalAxis.length();

        double constraintHeight = width * heightDivWidth;

        return new WithDim<>(dimension, new Circle(plane.value(), leftBottom, constraintHeight));
    }

    public boolean isValidPlacement(@Nullable Double heightDivWidth) {
        if (rightBottom != null) {
            double width = getHorizontalAxis().length();

            if (width < 0.001 || width > 64.001) {
                return false;
            }

            if (leftTop != null) {
                double height = getVerticalAxis().length();

                if (height < 0.001 || height > 64.001) {
                    return false;
                }
            }
            else if (heightDivWidth != null) {
                double height = width * heightDivWidth;

                if (height < 0.001 || height > 64.001) {
                    return false;
                }
            }
        }

        return true;
    }

    public void placeCursor(Vector3d pos) {
        if (rightBottom == null) {
            rightBottom = pos;
        }
        else if (leftTop == null) {
            leftTop = pos;
        }
        else {
            throw new IllegalStateException();
        }
    }

    public UnilateralPortalState toUnilateralPortalState() {
        Validate.isTrue(isComplete());

        Vector3d horizontalAxis = getHorizontalAxis();
        Vector3d verticalAxis = getVerticalAxis();

        return new UnilateralPortalState(
            dimension,
            leftBottom.add(horizontalAxis.scale(0.5)).add(verticalAxis.scale(0.5)),
            DQuaternion.fromFacingVecs(
                horizontalAxis.normalize(),
                verticalAxis.normalize()
            ),
            horizontalAxis.length(),
            verticalAxis.length()
        );
    }
}
