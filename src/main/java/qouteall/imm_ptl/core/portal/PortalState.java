package qouteall.imm_ptl.core.portal;

import com.mojang.nbt.tags.CompoundTag;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.DQuaternion;

/**
 * The animatable states of a portal.
 * Note: does not contain mirroring information.
 */
public class PortalState {
    public final BtaResourceKey<World> fromWorld;
    public final Vector3d fromPos;
    public final BtaResourceKey<World> toWorld;
    public final Vector3d toPos;
    public final double scaling;
    public final DQuaternion rotation;
    public final DQuaternion orientation;
    public final double width;
    public final double height;
    public final double thickness;
    public final boolean isMirror;

    public PortalState(
        BtaResourceKey<World> fromWorld, Vector3d fromPos,
        BtaResourceKey<World> toWorld, Vector3d toPos,
        double scaling, DQuaternion rotation, DQuaternion orientation,
        double width, double height
    ) {
        this.fromWorld = fromWorld;
        this.fromPos = fromPos;
        this.toWorld = toWorld;
        this.toPos = toPos;
        this.scaling = scaling;
        this.rotation = rotation;
        this.orientation = orientation;
        this.width = width;
        this.height = height;
        this.thickness = 0;
        this.isMirror = false;
    }

    public PortalState(
        BtaResourceKey<World> fromWorld, Vector3d fromPos, BtaResourceKey<World> toWorld, Vector3d toPos,
        double scaling, DQuaternion rotation, DQuaternion orientation,
        double width, double height, double thickness,
        boolean isMirror
    ) {
        this.fromWorld = fromWorld;
        this.fromPos = fromPos;
        this.toWorld = toWorld;
        this.toPos = toPos;
        this.scaling = scaling;
        this.rotation = rotation;
        this.orientation = orientation;
        this.width = width;
        this.height = height;
        this.thickness = thickness;
        this.isMirror = isMirror;
    }

    public PortalState withThisSideUpdated(
        UnilateralPortalState thisSide, boolean lockScale
    ) {
        UnilateralPortalState otherSide = UnilateralPortalState.extractOtherSide(this);

        if (lockScale) {
            otherSide = new UnilateralPortalState.Builder()
                .from(otherSide)
                .width(thisSide.width() * scaling)
                .height(thisSide.height() * scaling)
                .thickness(thisSide.thickness() * scaling)
                .build();
        }

        PortalState newPortalState = UnilateralPortalState.combine(thisSide, otherSide);
        return newPortalState;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("fromWorld", fromWorld.location().toString());
        tag.putString("toWorld", toWorld.location().toString());
        Helper.putVec3d(tag, "fromPos", fromPos);
        Helper.putVec3d(tag, "toPos", toPos);
        tag.putDouble("scaling", scaling);
        tag.putDouble("width", width);
        tag.putDouble("height", height);
        tag.putDouble("thickness", thickness);
        tag.put("rotation", rotation.toTag());
        tag.put("orientation", orientation.toTag());
        tag.putBoolean("isMirror", isMirror);
        return tag;
    }

    public static PortalState fromTag(CompoundTag tag) {
        BtaResourceKey<World> fromWorld = Helper.dimIdToKey(tag.getString("fromWorld"));
        BtaResourceKey<World> toWorld = Helper.dimIdToKey(tag.getString("toWorld"));
        Vector3d fromPos = Helper.getVec3d(tag, "fromPos");
        Vector3d toPos = Helper.getVec3d(tag, "toPos");
        double scaling = tag.getDouble("scaling");
        double width = tag.getDouble("width");
        double height = tag.getDouble("height");
        double thickness = tag.getDouble("thickness");
        DQuaternion rotation = DQuaternion.fromTag(tag.getCompound("rotation"));
        DQuaternion orientation = DQuaternion.fromTag(tag.getCompound("orientation"));
        boolean isMirror = tag.getBoolean("isMirror");
        return new PortalState(
            fromWorld, fromPos, toWorld, toPos, scaling, rotation, orientation,
            width, height, thickness, isMirror
        );
    }

    public static PortalState interpolate(
        PortalState a, PortalState b, double progress, boolean inverseScale
    ) {
        Validate.isTrue(a.fromWorld.equals(b.fromWorld));
        Validate.isTrue(a.toWorld.equals(b.toWorld));

        return new PortalState(
            a.fromWorld,
            Helper.interpolatePos(a.fromPos, b.fromPos, progress),
            a.toWorld,
            Helper.interpolatePos(a.toPos, b.toPos, progress),
            interpolateScale(a, b, progress, inverseScale),
            DQuaternion.interpolate(a.rotation, b.rotation, progress),
            DQuaternion.interpolate(a.orientation, b.orientation, progress),
            MathHelper.lerp(progress, a.width, b.width),
            MathHelper.lerp(progress, a.height, b.height),
            MathHelper.lerp(progress, a.thickness, b.thickness),
            a.isMirror
        );
    }

    private static double interpolateScale(
        PortalState a, PortalState b, double progress, boolean inverseScale
    ) {
        if (inverseScale) {
            return 1.0 / (MathHelper.lerp(progress, 1.0 / a.scaling, 1.0 / b.scaling));
        }
        else {
            return MathHelper.lerp(progress, a.scaling, b.scaling);
        }
    }

    public Vector3d getPointOnSurface(double localX, double localY) {
        Vector3d axisW = McHelper.getAxisWFromOrientation(orientation);
        Vector3d axisH = McHelper.getAxisHFromOrientation(orientation);

        return axisW.scale(localX).add(axisH.scale(localY)).add(fromPos);
    }

    /**
     * NOTE this does not consider mirror.
     * This should only be used for teleportation calculation. (Mirrors cannot teleport)
     */
    public Vector3d transformPoint(Vector3d pos) {
        Vector3d offset = pos.subtract(fromPos);

        Vector3d offsetTransformed = transformVec(offset);

        return offsetTransformed.add(toPos);
    }

    /**
     * NOTE this does not consider mirror.
     * This should only be used for teleportation calculation. (Mirrors cannot teleport)
     */
    public Vector3d transformVec(Vector3d vec) {
        Vector3d rotated = rotation.rotate(vec);
        Vector3d scaled = rotated.scale(scaling);

        if (isMirror) {
            return Mirror.mirroredVec(scaled, getNormal());
        }
        else {
            return scaled;
        }
    }

    // the returned pos is in a portal-local coordinate where X is axisW, Y is axisH and Z is normal
    public Vector3d worldPosToPortalLocalPos(Vector3d worldPos) {
        Vector3d axisW = McHelper.getAxisWFromOrientation(this.orientation);
        Vector3d axisH = McHelper.getAxisHFromOrientation(this.orientation);
        Vector3d origin = this.fromPos;
        Vector3d offset = worldPos.subtract(origin);
        return new Vector3d(
            offset.dot(axisW),
            offset.dot(axisH),
            offset.dot(axisW.cross(axisH))
        );
    }

    public Vector3d portalLocalPosToWorldPos(Vector3d portalLocalPos) {
        Vector3d axisW = McHelper.getAxisWFromOrientation(this.orientation);
        Vector3d axisH = McHelper.getAxisHFromOrientation(this.orientation);
        Vector3d origin = this.fromPos;
        return origin
            .add(axisW.scale(portalLocalPos.x))
            .add(axisH.scale(portalLocalPos.y))
            .add(axisW.cross(axisH).scale(portalLocalPos.z));
    }

    public Vector3d getLocalPosTransformed(double collisionLocalX, double collisionLocalY) {
        return transformPoint(
            portalLocalPosToWorldPos(
                new Vector3d(collisionLocalX, collisionLocalY, 0)
            )
        );
    }

    public Vector3d getNormal() {
        return McHelper.getNormalFromOrientation(this.orientation);
    }

    public Vector3d getContentDirection() {
        return rotation.rotate(getNormal().scale(-1));
    }

    public UnilateralPortalState getThisSideState() {
        return UnilateralPortalState.extractThisSide(this);
    }

    public UnilateralPortalState getOtherSideState() {
        return UnilateralPortalState.extractOtherSide(this);
    }
}
