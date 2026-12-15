package qouteall.imm_ptl.core.portal.animation;

import com.mojang.datafixers.util.Pair;
import com.mojang.nbt.tags.CompoundTag;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.portal.PortalManipulation;
import qouteall.imm_ptl.core.portal.PortalState;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.animation.Animated;

import java.util.Arrays;
import java.util.Comparator;

/**
 * {@link PortalState} but one-sided.
 * PortalState contains the information both this-side and other-side.
 * UnilateralPortalState is either the this-side state or other-side state.
 */
public record UnilateralPortalState(
    BtaResourceKey<World> dimension,
    Vector3d position,

    // the orientation rotation rotates portal from "local orientation" to world orientation
    // in the local orientation, the flat portal is facing positive Z
    DQuaternion orientation,

    double width,
    double height,
    double thickness,

    Matrix3dc orientationMatrix,
    Matrix3dc orientationMatrixReverse
) {
    public UnilateralPortalState(
        BtaResourceKey<World> dimension,
        Vector3d position, DQuaternion orientation,
        double width, double height
    ) {
        this(
            dimension, position, orientation,
            width, height, 0
        );
    }

    public UnilateralPortalState(
        BtaResourceKey<World> dimension,
        Vector3d position, DQuaternion orientation,
        double width, double height, double thickness
    ) {
        this(
            dimension, position, orientation,
            width, height, thickness,
            new Matrix3d().set(orientation.toMcQuaternion()),
            new Matrix3d().set(orientation.toMcQuaternion().conjugate())
        );
    }

    public static UnilateralPortalState extractThisSide(PortalState portalState) {
        return new UnilateralPortalState(
            portalState.fromWorld,
            portalState.fromPos,
            portalState.orientation,
            portalState.width,
            portalState.height,
            portalState.thickness
        );
    }

    public static UnilateralPortalState extractOtherSide(PortalState portalState) {
        DQuaternion otherSideOrientation = portalState.rotation
            .hamiltonProduct(portalState.orientation)
            .hamiltonProduct(
                portalState.isMirror ? DQuaternion.identity : PortalManipulation.flipAxisW
            );
        return new UnilateralPortalState(
            portalState.toWorld,
            portalState.toPos,
            otherSideOrientation,
            portalState.width * portalState.scaling,
            portalState.height * portalState.scaling,
            portalState.thickness * portalState.scaling
        );
    }

    // NOTE does not work for mirror
    public static PortalState combine(
        UnilateralPortalState thisSide,
        UnilateralPortalState otherSide
    ) {
        DQuaternion otherSideOrientation = otherSide.orientation;
        DQuaternion thisSideOrientation = thisSide.orientation;
        DQuaternion rotation = PortalManipulation.computeDeltaTransformation(
            thisSideOrientation, otherSideOrientation
        );

        double scale = otherSide.width / thisSide.width;
        // ignore other side's aspect ratio changing

        PortalState result = new PortalState(
            thisSide.dimension,
            thisSide.position,
            otherSide.dimension,
            otherSide.position,
            scale,
            rotation,
            thisSide.orientation,
            thisSide.width,
            thisSide.height,
            thisSide.thickness,
            false
        );

        return result;
    }

    public static UnilateralPortalState interpolate(
        UnilateralPortalState from,
        UnilateralPortalState to,
        double progress
    ) {
        return new UnilateralPortalState(
            from.dimension,
            Helper.interpolatePos(from.position, to.position, progress),
            DQuaternion.interpolate(from.orientation, to.orientation, progress),
            MathHelper.lerp(progress, from.width, to.width),
            MathHelper.lerp(progress, from.height, to.height),
            MathHelper.lerp(progress, from.thickness, to.thickness)
        );
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension.location().toString());
        Helper.putVec3d(tag, "position", position);
        tag.put("orientation", orientation.toTag());
        tag.putDouble("width", width);
        tag.putDouble("height", height);
        tag.putDouble("thickness", thickness);
        return tag;
    }

    public static UnilateralPortalState fromTag(CompoundTag tag) {
        BtaResourceKey<World> dimension = Helper.dimIdToKey(tag.getString("dimension"));
        Vector3d point = Helper.getVec3d(tag, "position");
        DQuaternion orientation = DQuaternion.fromTag(tag.getCompound("orientation"));
        double width = tag.getDouble("width");
        double height = tag.getDouble("height");
        double thickness = tag.getDouble("thickness");
        return new UnilateralPortalState(
            dimension, point, orientation, width, height, thickness
        );
    }

    public DeltaUnilateralPortalState subtract(UnilateralPortalState other) {
        return DeltaUnilateralPortalState.fromDiff(
            other, this
        );
    }

    public UnilateralPortalState apply(DeltaUnilateralPortalState thisSideDelta) {
        return new Builder().from(this).apply(thisSideDelta).build();
    }

    public Vector3d getAxisW() {
        // same as multiplying (1, 0, 0) to matrix
        return new Vector3d(
            orientationMatrix.m00(),
            orientationMatrix.m01(),
            orientationMatrix.m02()
        );
    }

    public Vector3d getAxisH() {
        // same as multiplying (0, 1, 0) to matrix
        return new Vector3d(
            orientationMatrix.m10(),
            orientationMatrix.m11(),
            orientationMatrix.m12()
        );
    }

    public Vector3d getNormal() {
        // same as multiplying (0, 0, 1) to matrix
        return new Vector3d(
            orientationMatrix.m20(),
            orientationMatrix.m21(),
            orientationMatrix.m22()
        );
    }

    // Note only works with flat portal shape
    public Vector3d pointOnPlane(double x, double y) {
        return transformLocalToGlobal(x, y, 0);
    }

    public Vector3d transformLocalToGlobal(double x, double y, double z) {
        Vector3d v = new Vector3d(x, y, z);
        orientationMatrix.transform(v);
        v.add(position.x(), position.y(), position.z());
        return new Vector3d(v.x, v.y, v.z);
    }

    public Vector3d transformLocalToGlobal(Vector3d vec3) {
        return transformLocalToGlobal(vec3.x, vec3.y, vec3.z);
    }

    public Vector3d transformGlobalToLocal(double x, double y, double z) {
        Vector3d v = new Vector3d(x, y, z);
        v.sub(position.x(), position.y(), position.z());
        orientationMatrixReverse.transform(v);
        return new Vector3d(v.x, v.y, v.z);
    }

    public Vector3d transformGlobalToLocal(Vector3d vec3) {
        return transformGlobalToLocal(vec3.x, vec3.y, vec3.z);
    }

    public Vector3d transformVecLocalToGlobal(Vector3d vec3) {
        Vector3d v = new Vector3d(vec3.x, vec3.y, vec3.z);
        orientationMatrix.transform(v);
        return new Vector3d(v.x, v.y, v.z);
    }

    public Vector3d transformVecGlobalToLocal(Vector3d vec3) {
        Vector3d v = new Vector3d(vec3.x, vec3.y, vec3.z);
        orientationMatrixReverse.transform(v);
        return new Vector3d(v.x, v.y, v.z);
    }

    /**
     * A mutable version of {@link UnilateralPortalState}.
     * Generated by GitHub Copilot.
     */
    public static class Builder {
        public BtaResourceKey<World> dimension;
        public Vector3d position;
        public DQuaternion orientation;
        public double width;
        public double height;
        public double thickness;

        public UnilateralPortalState build() {
            Validate.notNull(dimension, "dimension is null");
            Validate.notNull(position, "position is null");
            Validate.notNull(orientation, "orientation is null");
            Validate.isTrue(width > 0, "invalid width %s", width);
            Validate.isTrue(height > 0, "invalid height %s", height);
            return new UnilateralPortalState(
                dimension, position, orientation, width, height, thickness
            );
        }

        public Builder dimension(BtaResourceKey<World> dimension) {
            this.dimension = dimension;
            return this;
        }

        public Builder position(Vector3d point) {
            this.position = point;
            return this;
        }

        public Builder orientation(DQuaternion orientation) {
            this.orientation = orientation;
            return this;
        }

        public Builder width(double width) {
            this.width = width;
            return this;
        }

        public Builder height(double height) {
            this.height = height;
            return this;
        }

        public Builder thickness(double thickness) {
            this.thickness = thickness;
            return this;
        }

        @NotNull
        public Builder from(UnilateralPortalState other) {
            this.dimension = other.dimension;
            this.position = other.position;
            this.orientation = other.orientation;
            this.width = other.width;
            this.height = other.height;
            this.thickness = other.thickness;
            return this;
        }

        public Builder offset(Vector3d offset) {
            this.position = this.position.add(offset);
            return this;
        }

        public Builder rotate(DQuaternion rotation) {
            this.orientation = rotation.hamiltonProduct(this.orientation);
            return this;
        }

        public Builder scaleWidth(double scale) {
            this.width *= scale;
            return this;
        }

        public Builder scaleHeight(double scale) {
            this.height *= scale;
            return this;
        }

        public Builder scaleThickness(double scale) {
            this.thickness *= scale;
            return this;
        }

        public Builder apply(DeltaUnilateralPortalState delta) {
            if (delta.offset() != null) {
                this.position = this.position.add(delta.offset());
            }
            if (delta.rotation() != null) {
                this.orientation = delta.rotation().hamiltonProduct(this.orientation);
            }
            if (delta.sizeScaling() != null) {
                this.width *= delta.sizeScaling().x();
                this.height *= delta.sizeScaling().y();
                this.thickness *= delta.sizeScaling().z();
            }
            return this;
        }
    }

    // treating UnilateralPortalState as a rectangle,
    // then it has these invariants
    // (only for flat portal)
    public static enum RectInvariant {
        IDENTITY, ROTATE_90, ROTATE_180, ROTATE_270,
        FLIP_X, FLIP_X_ROTATE_90, FLIP_X_ROTATE_180, FLIP_X_ROTATE_270;

        public UnilateralPortalState getVariantOf(UnilateralPortalState state) {
            return switch (this) {
                case IDENTITY -> state;
                case ROTATE_90 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 90
                    )), state.height, state.width
                );
                case ROTATE_180 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 180
                    )), state.width, state.height
                );
                case ROTATE_270 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 270
                    )), state.height, state.width
                );
                case FLIP_X -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(1, 0, 0), 180
                    )), state.width, state.height
                );
                case FLIP_X_ROTATE_90 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 90
                    )).hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(1, 0, 0), 180
                    )), state.height, state.width
                );
                case FLIP_X_ROTATE_180 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 180
                    )).hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(1, 0, 0), 180
                    )), state.width, state.height
                );
                case FLIP_X_ROTATE_270 -> new UnilateralPortalState(
                    state.dimension, state.position,
                    state.orientation.hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(0, 0, 1), 270
                    )).hamiltonProduct(DQuaternion.rotationByDegrees(
                        new Vector3d(1, 0, 0), 180
                    )), state.height, state.width
                );
            };
        }

        public boolean switchesWidthAndHeight() {
            return switch (this) {
                case IDENTITY, ROTATE_180, FLIP_X, FLIP_X_ROTATE_180 -> false;
                case ROTATE_90, ROTATE_270, FLIP_X_ROTATE_90, FLIP_X_ROTATE_270 -> true;
            };
        }
    }

    /**
     * Get the invariant whiches orientation is the closet to the target orientation.
     */
    public Pair<RectInvariant, UnilateralPortalState> turnToClosestTo(
        DQuaternion targetOrientation
    ) {
        return Arrays.stream(RectInvariant.values())
            .map(inv -> Pair.of(inv, inv.getVariantOf(this)))
            .min(Comparator.comparingDouble(
                p -> DQuaternion.distanceSq(p.getSecond().orientation(), targetOrientation)
            ))
            .orElseThrow();
    }

    public static final Animated.TypeInfo<UnilateralPortalState> ANIMATION_TYPE_INFO = new Animated.TypeInfo<UnilateralPortalState>() {
        @Override
        public UnilateralPortalState interpolate(UnilateralPortalState start, UnilateralPortalState end, double progress) {
            if (start.dimension() != end.dimension()) {
                return end;
            }

            Pair<RectInvariant, UnilateralPortalState> p = start.turnToClosestTo(end.orientation());
            start = p.getSecond();

            return new UnilateralPortalState(
                start.dimension(),
                start.position().lerp(end.position(), progress),
                DQuaternion.interpolate(start.orientation(), end.orientation(), progress),
                MathHelper.lerp(progress, start.width(), end.width()),
                MathHelper.lerp(progress, start.height(), end.height()),
                MathHelper.lerp(progress, start.thickness(), end.thickness())
            );
        }

        @Override
        public boolean isClose(UnilateralPortalState a, UnilateralPortalState b) {
            return a.dimension() == b.dimension() &&
                a.position().distanceToSqr(b.position()) < 0.0001 &&
                DQuaternion.isClose(a.orientation(), b.orientation()) &&
                Math.abs(a.width() - b.width()) < 0.001 &&
                Math.abs(a.height() - b.height()) < 0.001 &&
                Math.abs(a.thickness() - b.thickness()) < 0.001;
        }
    };
}
