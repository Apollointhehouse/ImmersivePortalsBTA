package qouteall.imm_ptl.core.portal.shape;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import net.minecraft.core.util.phys.shapes.Shapes;
import net.minecraft.core.util.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.collision.CollisionHelper;
import qouteall.imm_ptl.core.collision.PortalCollisionHandler;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.render.FrustumCuller;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.BoxPredicateF;
import qouteall.q_misc_util.my_util.Plane;
import qouteall.q_misc_util.my_util.Range;
import qouteall.q_misc_util.my_util.RayTraceResult;
import qouteall.q_misc_util.my_util.TriangleConsumer;

public final class RectangularPortalShape implements PortalShape {
    public static final RectangularPortalShape INSTANCE = new RectangularPortalShape();

    public static void init() {
        PortalShapeSerialization.addSerializer(new PortalShapeSerialization.Serializer<>(
            "rectangular",
            RectangularPortalShape.class,
            s -> new CompoundTag(),
            t -> INSTANCE
        ));
    }

    @Override
    public boolean isPlanar() {
        return true;
    }

    @Override
    public AABB getBoundingBox(
        UnilateralPortalState portalState, boolean limitSize,
        double boxExpand
    ) {
        double halfW = portalState.width() / 2;
        double halfH = portalState.height() / 2;

        if (limitSize) {
            halfW = Math.min(halfW, 64);
            halfH = Math.min(halfH, 64);
        }

        return Helper.boundingBoxOfPoints(
            new Vector3d[]{
                portalState.transformLocalToGlobal(halfW, halfH, boxExpand),
                portalState.transformLocalToGlobal(halfW, -halfH, boxExpand),
                portalState.transformLocalToGlobal(-halfW, halfH, boxExpand),
                portalState.transformLocalToGlobal(-halfW, -halfH, boxExpand),
                portalState.transformLocalToGlobal(halfW, halfH, -boxExpand),
                portalState.transformLocalToGlobal(halfW, -halfH, -boxExpand),
                portalState.transformLocalToGlobal(-halfW, halfH, -boxExpand),
                portalState.transformLocalToGlobal(-halfW, -halfH, -boxExpand)
            }
        );
    }

    @Override
    public double roughDistanceToPortalShape(UnilateralPortalState portalState, Vector3d pos) {
        Vector3d localPos = portalState.transformGlobalToLocal(pos);

        double distToRec = Helper.getDistanceToRectangle(
            localPos.x(), localPos.y(),
            -portalState.width() / 2, -portalState.height() / 2,
            portalState.width() / 2, portalState.height() / 2
        );

        return Math.sqrt(distToRec * distToRec + localPos.z() * localPos.z());
    }

    public @Nullable RayTraceResult raytracePortalShapeByLocalPos(
        UnilateralPortalState portalState,
        Vector3d localFrom, Vector3d localTo, double leniency
    ) {
        double width = portalState.width();
        double height = portalState.height();

        if (localFrom.z() > 0 && localTo.z() < 0) {
            double deltaZ = localTo.z() - localFrom.z();

            // localFrom + (localTo - localFrom) * t = 0
            // localFrom.z() + deltaZ * t = 0
            // t = -localFrom.z() / deltaZ
            // Note: do not trust GitHub copilot. It may use z as up axis.

            double t = -localFrom.z() / deltaZ;
            Vector3d hit = localFrom.add(localTo.subtract(localFrom).scale(t));
            if (Math.abs(hit.x()) < width / 2 + leniency &&
                Math.abs(hit.y()) < height / 2 + leniency
            ) {
                return new RayTraceResult(
                    t, hit, new Vector3d(0, 0, 1)
                );
            }
        }

        return null;
    }

    // the plane's normal points to the "remaining" side
    @Override
    public Plane getOuterClipping(UnilateralPortalState portalState) {
        return new Plane(
            portalState.position(),
            portalState.getNormal()
        );
    }

    @Override
    public Plane getInnerClipping(
        UnilateralPortalState thisSideState, UnilateralPortalState otherSideState,
        Portal portal
    ) {
        return new Plane(
            otherSideState.position(),
            otherSideState.getNormal()
        );
    }

    @Override
    public PortalShape getFlipped() {
        return this;
    }

    @Override
    public PortalShape getReverse() {
        return this;
    }

    @Environment(EnvType.CLIENT)
    @Override
    public void renderViewAreaMesh(
        Vector3d portalOriginRelativeToCamera,
        UnilateralPortalState portalState,
        TriangleConsumer vertexOutput,
        boolean isGlobalPortal
    ) {
        final double w = Math.min(portalState.width(), 23333);
        final double h = Math.min(portalState.height(), 23333);

        Vector3d localXAxis = portalState.getAxisW().scale(w / 2);
        Vector3d localYAxis = portalState.getAxisH().scale(h / 2);

        ViewAreaRenderer.outputFullQuad(
            vertexOutput, portalOriginRelativeToCamera, localXAxis, localYAxis
        );
    }

    @Override
    public boolean roughTestVisibility(
        UnilateralPortalState portalState,
        Vector3d cameraPos,
        boolean isIrisShaderOn
    ) {
        Vector3d localPos = portalState.transformGlobalToLocal(cameraPos);

        return localPos.z() > 0;
    }

    @Override
    public boolean canCollideWith(
        Portal portal, UnilateralPortalState portalState, Vector3d entityEyePos,
        AABB entityBoundingBox
    ) {
        boolean inFrontOfPortal = portalState.transformGlobalToLocal(entityEyePos).z() > 0;

        if (!inFrontOfPortal) {
            return false;
        }

        return isBoxInPortalProjection(portalState, entityBoundingBox);
    }

    @Override
    public boolean isLocalBoxInPortalProjection(
        UnilateralPortalState portalState,
        double minX, double minY, double minZ, double maxX, double maxY, double maxZ
    ) {
        double halfWidth = portalState.width() / 2;
        double halfHeight = portalState.height() / 2;

        return Range.rangeIntersects(-halfWidth, halfWidth, minX, maxX)
            && Range.rangeIntersects(-halfHeight, halfHeight, minY, maxY);
    }

    @Override
    public Vector3d getMovementForPushingEntityOutOfPortal(
        Portal portal, UnilateralPortalState portalState, Entity entity,
        Vector3d attemptedMove
    ) {
        AABB originalBoundingBox = entity.getBoundingBox();

        return PortalCollisionHandler.getMovementForPushingEntityOutOfPortal(
            attemptedMove, portalState.position(), portalState.getNormal(), originalBoundingBox
        );
    }

    @Override
    public PortalShape cloneIfNecessary() {
        // the object does not contain any mutable field
        // no need to clone
        return this;
    }

    @Environment(EnvType.CLIENT)
    @Override
    public boolean canDoOuterFrustumCulling() {
        return true;
    }

    @Environment(EnvType.CLIENT)
    @Override
    public BoxPredicateF getInnerFrustumCullingFunc(
        Portal portal,
        Vector3d cameraPos
    ) {
        return FrustumCuller.getFlatPortalInnerFrustumCullingFunc(
            portal, cameraPos
        );
    }

    @Override
    public BoxPredicateF getOuterFrustumCullingFunc(
        Portal portal,
        Vector3d cameraPos
    ) {
        return FrustumCuller.getFlatPortalOuterFrustumCullingFunc(
            portal, cameraPos
        );
    }

    @Override
    public boolean shouldRenderInside(Portal portal, AABB box) {
        Plane innerClipping = getInnerClipping(
            portal.getThisSideState(), portal.getOtherSideState(), portal
        );

        // if the box is fully behind the plane, it should not render
        // so we should test the point that's furthest from plane normal

        double testX = innerClipping.normal().x < 0 ? box.minX : box.maxX;
        double testY = innerClipping.normal().y < 0 ? box.minY : box.maxY;
        double testZ = innerClipping.normal().z < 0 ? box.minZ : box.maxZ;

        return innerClipping.isPointOnPositiveSide(new Vector3d(testX, testY, testZ));
    }

    @Override
    public VoxelShape getThisSideCollisionExclusion(
        UnilateralPortalState portalState
    ) {
        AABB thinAreaBox = getBoundingBox(portalState, true, 0);
        Vector3d reaching = portalState.getNormal().scale(-10);
        AABB exclusion = thinAreaBox.minmax(thinAreaBox.move(reaching));
        return Shapes.create(exclusion);
    }

    @Override
    public @Nullable AABB transformEntityActiveCollisionBox(Portal portal, AABB box, Entity entity) {
        return CollisionHelper.clipBox(
            box, portal.getOriginPos(), portal.getNormal()
        );
    }
}
