package qouteall.imm_ptl.peripheral.wand;

import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.network.chat.Component;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.World;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.GameType;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.IPPerServerInfo;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.platform_specific.IPConfig;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalExtension;
import qouteall.imm_ptl.core.portal.PortalManipulation;
import qouteall.imm_ptl.core.portal.PortalState;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.portal.util.PortalLocalXYNormalized;
import qouteall.imm_ptl.peripheral.CommandStickItem;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.Plane;
import qouteall.q_misc_util.my_util.Range;

import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;

public class PortalWandInteraction {

    private static final double SIZE_LIMIT = 64;

    private static final Logger LOGGER = LogUtils.getLogger();

    private final WeakHashMap<ServerPlayer, DraggingSession> draggingSessionMap = new WeakHashMap<>();

    public PortalWandInteraction() {

    }

    public static PortalWandInteraction of(MinecraftServer server) {
        return IPPerServerInfo.of(server).portalWandInteraction;
    }

    public static class RemoteCallables {
        public static void finishPortalCreation(
            ServerPlayer player,
            ProtoPortal protoPortal
        ) {
            if (!checkPermission(player)) return;

            handleFinishPortalCreation(player, protoPortal);
        }

        public static void requestApplyDrag(
            ServerPlayer player,
            UUID portalId,
            Vector3d cursorPos,
            DraggingInfo draggingInfo
        ) {
            if (!checkPermission(player)) return;

            Entity entity = ((World) player.level()).getEntity(portalId);

            if (!(entity instanceof Portal portal)) {
                LOGGER.error("Cannot find portal {}", portalId);
                return;
            }

            if (!draggingInfo.isValid()) {
                player.sendSystemMessage(Component.literal("Invalid dragging info"));
                LOGGER.error("Invalid dragging info {}", draggingInfo);
                return;
            }

            handleDraggingRequest(player, portalId, cursorPos, draggingInfo, portal);
        }

        public static void undoDrag(ServerPlayer player) {
            if (!checkPermission(player)) return;

            handleUndoDrag(player);
        }

        public static void finishDragging(ServerPlayer player) {
            if (!checkPermission(player)) return;

            handleFinishDrag(player);
        }

        public static void copyCutPortal(ServerPlayer player, UUID portalId, boolean isCut) {
            if (!checkPermission(player)) return;

            handleCopyCutPortal(player, portalId, isCut);
        }

        public static void confirmCopyCut(ServerPlayer player, Vector3d origin, DQuaternion orientation) {
            if (!checkPermission(player)) return;

            handleConfirmCopyCut(player, origin, orientation);
        }

        public static void clearPortalClipboard(ServerPlayer player) {
            if (!checkPermission(player)) return;

            handleClearPortalClipboard(player);
        }
    }

    private static void handleFinishPortalCreation(ServerPlayer player, ProtoPortal protoPortal) {
        Validate.isTrue(protoPortal.firstSide != null);
        Validate.isTrue(protoPortal.secondSide != null);

        Vector3d firstSideLeftBottom = protoPortal.firstSide.leftBottom;
        Vector3d firstSideRightBottom = protoPortal.firstSide.rightBottom;
        Vector3d firstSideLeftUp = protoPortal.firstSide.leftTop;
        Vector3d secondSideLeftBottom = protoPortal.secondSide.leftBottom;
        Vector3d secondSideRightBottom = protoPortal.secondSide.rightBottom;
        Vector3d secondSideLeftUp = protoPortal.secondSide.leftTop;

        Validate.notNull(firstSideLeftBottom);
        Validate.notNull(firstSideRightBottom);
        Validate.notNull(firstSideLeftUp);
        Validate.notNull(secondSideLeftBottom);
        Validate.notNull(secondSideRightBottom);
        Validate.notNull(secondSideLeftUp);

        BtaResourceKey<World> firstSideDimension = protoPortal.firstSide.dimension;
        BtaResourceKey<World> secondSideDimension = protoPortal.secondSide.dimension;

        Vector3d firstSideHorizontalAxis = firstSideRightBottom.subtract(firstSideLeftBottom);
        Vector3d firstSideVerticalAxis = firstSideLeftUp.subtract(firstSideLeftBottom);
        double firstSideWidth = firstSideHorizontalAxis.length();
        double firstSideHeight = firstSideVerticalAxis.length();
        Vector3d firstSideHorizontalUnitAxis = firstSideHorizontalAxis.normalize();
        Vector3d firstSideVerticalUnitAxis = firstSideVerticalAxis.normalize();

        if (Math.abs(firstSideWidth) < 0.001 || Math.abs(firstSideHeight) < 0.001) {
            player.sendSystemMessage(Component.literal("The first side is too small"));
            LOGGER.error("The first side is too small");
            return;
        }

        if (firstSideHorizontalUnitAxis.dot(firstSideVerticalUnitAxis) > 0.001) {
            player.sendSystemMessage(Component.literal("The horizontal and vertical axis are not perpendicular in first side"));
            LOGGER.error("The horizontal and vertical axis are not perpendicular in first side");
            return;
        }

        if (firstSideWidth > SIZE_LIMIT || firstSideHeight > SIZE_LIMIT) {
            player.sendSystemMessage(Component.literal("The first side is too large"));
            LOGGER.error("The first side is too large");
            return;
        }

        Vector3d secondSideHorizontalAxis = secondSideRightBottom.subtract(secondSideLeftBottom);
        Vector3d secondSideVerticalAxis = secondSideLeftUp.subtract(secondSideLeftBottom);
        double secondSideWidth = secondSideHorizontalAxis.length();
        double secondSideHeight = secondSideVerticalAxis.length();
        Vector3d secondSideHorizontalUnitAxis = secondSideHorizontalAxis.normalize();
        Vector3d secondSideVerticalUnitAxis = secondSideVerticalAxis.normalize();

        if (Math.abs(secondSideWidth) < 0.001 || Math.abs(secondSideHeight) < 0.001) {
            player.sendSystemMessage(Component.literal("The second side is too small"));
            LOGGER.error("The second side is too small");
            return;
        }

        if (secondSideHorizontalUnitAxis.dot(secondSideVerticalUnitAxis) > 0.001) {
            player.sendSystemMessage(Component.literal("The horizontal and vertical axis are not perpendicular in second side"));
            LOGGER.error("The horizontal and vertical axis are not perpendicular in second side");
            return;
        }

        if (secondSideWidth > SIZE_LIMIT || secondSideHeight > SIZE_LIMIT) {
            player.sendSystemMessage(Component.literal("The second side is too large"));
            LOGGER.error("The second side is too large");
            return;
        }

        if (Math.abs((firstSideHeight / firstSideWidth) - (secondSideHeight / secondSideWidth)) > 0.001) {
            player.sendSystemMessage(Component.literal("The two sides have different aspect ratio"));
            LOGGER.error("The two sides have different aspect ratio");
            return;
        }

        boolean overlaps = false;
        if (firstSideDimension == secondSideDimension) {
            Vector3d firstSideNormal = firstSideHorizontalUnitAxis.cross(firstSideVerticalUnitAxis);
            Vector3d secondSideNormal = secondSideHorizontalUnitAxis.cross(secondSideVerticalUnitAxis);

            // check orientation overlap
            if (Math.abs(firstSideNormal.dot(secondSideNormal)) > 0.99) {
                // check plane overlap
                if (Math.abs(firstSideLeftBottom.subtract(secondSideLeftBottom).dot(firstSideNormal)) < 0.001) {
                    // check portal area overlap

                    Vector3d coordCenter = firstSideLeftBottom;
                    Vector3d coordX = firstSideHorizontalAxis;
                    Vector3d coordY = firstSideVerticalAxis;

                    Range firstSideXRange = Range.createUnordered(
                        firstSideLeftBottom.subtract(coordCenter).dot(coordX),
                        firstSideRightBottom.subtract(coordCenter).dot(coordX)
                    );
                    Range firstSideYRange = Range.createUnordered(
                        firstSideLeftBottom.subtract(coordCenter).dot(coordY),
                        firstSideLeftUp.subtract(coordCenter).dot(coordY)
                    );

                    Range secondSideXRange = Range.createUnordered(
                        secondSideLeftBottom.subtract(coordCenter).dot(coordX),
                        secondSideRightBottom.subtract(coordCenter).dot(coordX)
                    );
                    Range secondSideYRange = Range.createUnordered(
                        secondSideLeftBottom.subtract(coordCenter).dot(coordY),
                        secondSideLeftUp.subtract(coordCenter).dot(coordY)
                    );

                    if (firstSideXRange.intersect(secondSideXRange) != null &&
                        firstSideYRange.intersect(secondSideYRange) != null
                    ) {
                        overlaps = true;
                    }
                }
            }
        }

        Portal portal = Portal.ENTITY_TYPE.create(McHelper.getServerWorld(firstSideDimension));
        Validate.notNull(portal);
        portal.setOriginPos(
            firstSideLeftBottom
                .add(firstSideHorizontalAxis.scale(0.5))
                .add(firstSideVerticalAxis.scale(0.5))
        );
        portal.setWidth(firstSideWidth);
        portal.setHeight(firstSideHeight);
        portal.setAxisW(firstSideHorizontalUnitAxis);
        portal.setAxisH(firstSideVerticalUnitAxis);

        portal.setDestDim(secondSideDimension);
        portal.setDestination(
            secondSideLeftBottom
                .add(secondSideHorizontalAxis.scale(0.5))
                .add(secondSideVerticalAxis.scale(0.5))
        );

        portal.setScaling(secondSideWidth / firstSideWidth);

        DQuaternion secondSideOrientation = DQuaternion.matrixToQuaternion(
            secondSideHorizontalUnitAxis,
            secondSideVerticalUnitAxis,
            secondSideHorizontalUnitAxis.cross(secondSideVerticalUnitAxis)
        );
        portal.setOtherSideOrientation(secondSideOrientation);

        Portal flippedPortal = PortalManipulation.createFlippedPortal(portal, Portal.ENTITY_TYPE);
        Portal reversePortal = PortalManipulation.createReversePortal(portal, Portal.ENTITY_TYPE);
        Portal parallelPortal = PortalManipulation.createFlippedPortal(reversePortal, Portal.ENTITY_TYPE);

        McHelper.spawnServerEntity(portal);

        if (overlaps) {
            player.sendSystemMessage(Component.translatable("imm_ptl.wand.overlap"));
        }
        else {
            McHelper.spawnServerEntity(flippedPortal);
            McHelper.spawnServerEntity(reversePortal);
            McHelper.spawnServerEntity(parallelPortal);
        }

        player.sendSystemMessage(Component.translatable("imm_ptl.wand.finished"));

        giveCommandStick(player, "/portal eradicate_portal_cluster");
    }

    private static class DraggingSession {
        private final BtaResourceKey<World> dimension;
        private final UUID portalId;
        private final PortalState originalState;
        private final DraggingInfo lastDraggingInfo;

        public DraggingSession(
            BtaResourceKey<World> dimension, UUID portalId,
            PortalState originalState, DraggingInfo lastDraggingInfo
        ) {
            this.dimension = dimension;
            this.portalId = portalId;
            this.originalState = originalState;
            this.lastDraggingInfo = lastDraggingInfo;
        }

        @Nullable
        public Portal getPortal() {
            Entity entity = McHelper.getServerWorld(dimension).getEntity(portalId);

            if (entity instanceof Portal) {
                return (Portal) entity;
            }
            else {
                return null;
            }
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register((server) -> {
            of(server).draggingSessionMap.entrySet().removeIf(
                e -> {
                    ServerPlayer player = e.getKey();
                    if (player.isRemoved()) {
                        return true;
                    }

                    if (player.getMainHandItem().getItem() != PortalWandItem.instance) {
                        return true;
                    }

                    return false;
                }
            );

            copyingSessionMap.entrySet().removeIf(
                e -> {
                    ServerPlayer player = e.getKey();
                    return player.isRemoved();
                }
            );
        });

        IPGlobal.SERVER_CLEANUP_EVENT.register(s -> of(s).draggingSessionMap.clear());
        IPGlobal.SERVER_CLEANUP_EVENT.register(s -> copyingSessionMap.clear());
    }

    public static final class DraggingInfo {
        public final @Nullable PortalLocalXYNormalized lockedAnchor;
        public final PortalLocalXYNormalized draggingAnchor;
        public @Nullable Vector3d previousRotationAxis;
        public final boolean lockWidth;
        public final boolean lockHeight;

        public DraggingInfo(
            @Nullable PortalLocalXYNormalized lockedAnchor,
            PortalLocalXYNormalized draggingAnchor,
            @Nullable Vector3d previousRotationAxis,
            boolean lockWidth,
            boolean lockHeight
        ) {
            this.lockedAnchor = lockedAnchor;
            this.draggingAnchor = draggingAnchor;
            this.previousRotationAxis = previousRotationAxis;
            this.lockWidth = lockWidth;
            this.lockHeight = lockHeight;
        }

        public boolean shouldLockScale() {
            return lockWidth || lockHeight;
        }

        public boolean isValid() {
            if (lockedAnchor != null) {
                if (!lockedAnchor.isValid()) {
                    return false;
                }
            }
            if (!draggingAnchor.isValid()) {
                return false;
            }
            return true;
        }
    }

    @Nullable
    public static UnilateralPortalState applyDrag(
        UnilateralPortalState originalState, Vector3d cursorPos, DraggingInfo info,
        boolean updateInternalState
    ) {
        if (info.lockedAnchor == null) {
            Vector3d offset = info.draggingAnchor.getOffset(originalState);
            Vector3d newPos = cursorPos.subtract(offset);

            return new UnilateralPortalState.Builder()
                .from(originalState)
                .position(newPos)
                .build();
        }

        OneLockDraggingResult r = performDragWithOneLockedAnchor(
            originalState, info.lockedAnchor, info.draggingAnchor, cursorPos, info.previousRotationAxis,
            info.lockWidth, info.lockHeight
        );

        if (r == null) {
            return null;
        }

        if (updateInternalState) {
            info.previousRotationAxis = r.rotationAxis();
        }
        return r.newState();
    }

    private static void handleFinishDrag(ServerPlayer player) {
        DraggingSession session = of(player.server).draggingSessionMap.remove(player);

        if (session == null) {
            return;
        }

        Portal portal = session.getPortal();

        if (portal != null) {
            portal.reloadAndSyncToClientNextTick();
        }
    }

    private static void handleUndoDrag(ServerPlayer player) {
        PortalWandInteraction portalWandInteraction = of(player.server);
        DraggingSession session = portalWandInteraction.draggingSessionMap.get(player);

        if (session == null) {
//            player.sendSystemMessage(Component.literal("Cannot undo"));
            return;
        }

        Portal portal = session.getPortal();

        if (portal == null) {
            LOGGER.error("Cannot find portal {}", session.portalId);
            return;
        }

        portal.setPortalState(session.originalState);
        portal.reloadAndSyncToClientNextTick();
        portal.rectifyClusterPortals(true);

        portalWandInteraction.draggingSessionMap.remove(player);
    }

    private static void handleDraggingRequest(
        ServerPlayer player, UUID portalId, Vector3d cursorPos, DraggingInfo draggingInfo, Portal portal
    ) {
        PortalWandInteraction portalWandInteraction = of(player.server);

        DraggingSession session = portalWandInteraction.draggingSessionMap.get(player);

        if (session != null && session.portalId.equals(portalId)) {
            // reuse session
        }
        else {
            session = new DraggingSession(
                player.level().dimension(),
                portalId,
                portal.getPortalState(),
                draggingInfo
            );
            portalWandInteraction.draggingSessionMap.put(player, session);
        }

        UnilateralPortalState newThisSideState = applyDrag(
            session.originalState.getThisSideState(), cursorPos, draggingInfo,
            true
        );
        if (validateDraggedPortalState(session.originalState, newThisSideState, player)) {
            portal.setThisSideState(newThisSideState, draggingInfo.shouldLockScale());
            portal.reloadAndSyncToClientNextTick();
            portal.rectifyClusterPortals(true);
        }
        else {
            player.sendSystemMessage(Component.literal("Invalid dragging"));
        }
    }

    private static boolean checkPermission(ServerPlayer player) {
        if (!canPlayerUsePortalWand(player)) {
            player.sendSystemMessage(Component.literal("You cannot use portal wand"));
            LOGGER.error("Player cannot use portal wand {}", player);
            return false;
        }
        return true;
    }

    public static boolean validateDraggedPortalState(
        PortalState originalState, UnilateralPortalState newThisSideState,
        Player player
    ) {
        if (newThisSideState == null) {
            return false;
        }
        if (newThisSideState.width() > 64.1) {
            return false;
        }
        if (newThisSideState.height() > 64.1) {
            return false;
        }
        if (newThisSideState.width() < 0.05) {
            return false;
        }
        if (newThisSideState.height() < 0.05) {
            return false;
        }

        if (originalState.fromWorld != newThisSideState.dimension()) {
            return false;
        }

        if (newThisSideState.position().distanceTo(player.position()) > 64) {
            return false;
        }

        return true;
    }

    private static boolean canPlayerUsePortalWand(ServerPlayer player) {
        return player.hasPermissions(2)
            || (IPGlobal.easeCreativePermission && player.isCreative())
            || (IPConfig.getConfig().portalWandUsableOnSurvivalMode
            && player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL);
    }

    private static void giveCommandStick(ServerPlayer player, String command) {
        CommandStickItem.Data data = CommandStickItem.BUILT_IN_COMMAND_STICK_TYPES.get(command);

        if (data == null) {
            data = new CommandStickItem.Data(command, command, List.of());
        }

        ItemStack stack = new ItemStack(CommandStickItem.instance);
        stack.set(CommandStickItem.COMPONENT_TYPE, data);

        if (!player.getInventory().contains(stack)) {
            player.getInventory().add(stack);
        }
    }

    public static boolean isDragging(ServerPlayer player) {
        return of(player.server).draggingSessionMap.containsKey(player);
    }

    @Nullable
    public static PortalWandInteraction.OneLockDraggingResult performDragWithOneLockedAnchor(
        UnilateralPortalState originalState,
        PortalLocalXYNormalized lockedLocalPos,
        PortalLocalXYNormalized draggingLocalPos, Vector3d draggedPos,
        @Nullable Vector3d previousRotationAxis,
        boolean lockWidth, boolean lockHeight
    ) {
        Vector3d draggedPosOriginalPos = draggingLocalPos.getPos(originalState);
        Vector3d lockedPos = lockedLocalPos.getPos(originalState);
        Vector3d originalOffset = draggedPosOriginalPos.subtract(lockedPos);
        Vector3d newOffset = draggedPos.subtract(lockedPos);

        double newOffsetLen = newOffset.length();
        double originalOffsetLen = originalOffset.length();

        if (newOffsetLen < 0.00001 || originalOffsetLen < 0.00001) {
            return null;
        }

        Vector3d originalOffsetN = originalOffset.normalize();
        Vector3d newOffsetN = newOffset.normalize();

        double dot = originalOffsetN.dot(newOffsetN);

        DQuaternion rotation;
        if (Math.abs(dot) < 0.99999) {
            rotation = DQuaternion.getRotationBetween(originalOffset, newOffset)
                .fixFloatingPointErrorAccumulation();
        }
        else {
            // the originalOffset and newOffset are colinear

            if (dot > 0) {
                // the two offsets are roughly equal. no dragging
                rotation = DQuaternion.identity;
            }
            else {
                // the two offsets are opposite.
                // we cannot determine the rotation axis. the possible axises are on a plane

                Plane planeOfPossibleAxis = new Plane(Vector3d.ZERO, originalOffsetN);

                // to improve user-friendliness, use the axis from the previous rotation
                if (previousRotationAxis != null) {
                    // project the previous axis onto the plane of possible axis
                    Vector3d projected = planeOfPossibleAxis.getProjection(previousRotationAxis);
                    if (projected.lengthSqr() < 0.00001) {
                        // the previous axis is perpendicular to the plane
                        // cannot determine axis
                        return null;
                    }
                    Vector3d axis = projected.normalize();
                    rotation = DQuaternion.rotationByDegrees(axis, 180)
                        .fixFloatingPointErrorAccumulation();
                }
                else {
                    rotation = DQuaternion.identity;
                }
            }
        }

        DQuaternion newOrientation = rotation.hamiltonProduct(originalState.orientation())
            .fixFloatingPointErrorAccumulation();

        PortalLocalXYNormalized deltaLocalXY = draggingLocalPos.subtract(lockedLocalPos);

        double newWidth;
        double newHeight;
        if (lockWidth && lockHeight) {
            newWidth = originalState.width();
            newHeight = originalState.height();
        }
        else {
            Vector3d newNormal = rotation.rotate(originalState.getNormal());
            if (lockWidth) {
                assert !lockHeight;
                newWidth = originalState.width();
                if (Math.abs(deltaLocalXY.ny()) < 0.001) {
                    newHeight = originalState.height();
                }
                else {
                    double subWidth = Math.abs(deltaLocalXY.nx()) * newWidth;
                    double diff = newOffsetLen * newOffsetLen - subWidth * subWidth;
                    if (diff < 0.000001) {
                        return null;
                    }
                    double subHeight = Math.sqrt(diff);
                    newHeight = subHeight / Math.abs(deltaLocalXY.ny());
                    if (Math.abs(subWidth) > 0.001) {
                        // if dragging on non-axis-aligned direction and aspect ratio changes,
                        // the simple rotation will not match the dragging cursor.
                        // recalculate the orientation
                        newOrientation = getOrientationByNormalDiagonalWidthHeight(
                            newNormal, newOffset, subWidth, subHeight,
                            Math.signum(deltaLocalXY.nx()), Math.signum(deltaLocalXY.ny())
                        );
                    }
                }
            }
            else if (lockHeight) {
                assert !lockWidth;
                newHeight = originalState.height();
                if (Math.abs(deltaLocalXY.nx()) < 0.001) {
                    newWidth = originalState.width();
                }
                else {
                    double subHeight = Math.abs(deltaLocalXY.ny()) * newHeight;
                    double diff = newOffsetLen * newOffsetLen - subHeight * subHeight;
                    if (diff < 0.000001) {
                        return null;
                    }
                    double subWidth = Math.sqrt(diff);
                    newWidth = subWidth / Math.abs(deltaLocalXY.nx());
                    if (Math.abs(subHeight) > 0.001) {
                        // if dragging on non-axis-aligned direction and aspect ratio changes,
                        // the simple rotation will not match the dragging cursor.
                        // recalculate the orientation
                        newOrientation = getOrientationByNormalDiagonalWidthHeight(
                            newNormal, newOffset, subWidth, subHeight,
                            Math.signum(deltaLocalXY.nx()), Math.signum(deltaLocalXY.ny())
                        );
                    }
                }
            }
            else {
                double scaling = newOffsetLen / originalOffsetLen;
                newWidth = originalState.width() * scaling;
                newHeight = originalState.height() * scaling;
            }
        }

        // get the new unilateral portal state by scaling and rotation
        Vector3d newLockedPosOffset = newOrientation.rotate(new Vector3d(
            (lockedLocalPos.nx() - 0.5) * newWidth,
            (lockedLocalPos.ny() - 0.5) * newHeight,
            0
        ));
        Vector3d newOrigin = lockedPos.subtract(newLockedPosOffset);

        UnilateralPortalState newPortalState = new UnilateralPortalState(
            originalState.dimension(), newOrigin, newOrientation, newWidth, newHeight
        );
        return new OneLockDraggingResult(
            newPortalState, rotation.getRotatingAxis()
        );
    }

    /**
     * The sub-portal defined by the locked pos and the cursor pos
     * has the same orientation as the outer portal.
     * Get the sub-portal's orientation by normal, diagonal, width and height.
     */
    private static DQuaternion getOrientationByNormalDiagonalWidthHeight(
        Vector3d normal, Vector3d diagonal,
        double width, double height,
        double sigX, double sigY
    ) {
        Vector3d newOffsetN = diagonal.normalize();
        double newOffsetLen = diagonal.length();

        // the side vec is on the left side of the diagonal (right-hand rule)
        Vector3d sideVecN = normal.cross(newOffsetN).normalize();

        // the triangle area can be represented by two ways:
        // diagonalLen * sideVecLen / 2, or width * height / 2
        double sideVecLen = (width * height) / newOffsetLen;

        // the tangent can be represented by two ways:
        // width / height, or sideVecLen / wFront
        double wFront = sideVecLen * width / height;
        double hFront = sideVecLen * height / width;

        // if sigX and sigY are both 1,
        // then the axisW is on the right side of the diagonal (right-hand rule),
        // and axisH is on the left side of the diagonal.
        // if either sigX or sigY flips, this flips, so multiply the signum.
        Vector3d sideVecW = sideVecN.scale(-sideVecLen * sigX * sigY);
        Vector3d sideVecH = sideVecW.scale(-1);

        Vector3d newAxisW = newOffsetN.scale(wFront)
            .add(sideVecW).normalize()
            .scale(sigX); // make it the same direction of the outer portal

        Vector3d newAxisH = newOffsetN.scale(hFront)
            .add(sideVecH).normalize()
            .scale(sigY);

        DQuaternion newOrientation = DQuaternion.fromFacingVecs(newAxisW, newAxisH)
            .fixFloatingPointErrorAccumulation();
        return newOrientation;
    }

    public static record OneLockDraggingResult(
        UnilateralPortalState newState,
        Vector3d rotationAxis
    ) {
    }

    private record CopyingSession(
        PortalState portalState, CompoundTag portalData, boolean isCut,
        boolean hasFlipped, boolean hasReverse, boolean hasParallel
        // TODO store animation view
    ) {
    }

    private static final WeakHashMap<ServerPlayer, CopyingSession> copyingSessionMap = new WeakHashMap<>();

    public static void handleCopyCutPortal(ServerPlayer player, UUID portalId, boolean isCut) {
        Portal portal = WandUtil.getPortalByUUID(player.level(), portalId);

        if (portal == null) {
            player.sendSystemMessage(Component.literal("Cannot find portal " + portalId));
            return;
        }

        PortalState portalState = portal.getPortalState();
        CompoundTag portalData = portal.writePortalDataToNbt();

        Portal flipped = null;
        Portal reverse = null;
        Portal parallel = null;

        PortalExtension ext = PortalExtension.get(portal);
        if (ext.flippedPortal != null) {
            flipped = ext.flippedPortal;
        }
        if (ext.reversePortal != null) {
            reverse = ext.reversePortal;
        }
        if (ext.parallelPortal != null) {
            parallel = ext.parallelPortal;
        }

        CopyingSession copyingSession = new CopyingSession(
            portalState, portalData, isCut,
            flipped != null, reverse != null, parallel != null
        );
        copyingSessionMap.put(player, copyingSession);

        if (isCut) {
            portal.remove(Entity.RemovalReason.KILLED);
            if (flipped != null) {
                flipped.remove(Entity.RemovalReason.KILLED);
            }
            if (reverse != null) {
                reverse.remove(Entity.RemovalReason.KILLED);
            }
            if (parallel != null) {
                parallel.remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    private static void handleConfirmCopyCut(ServerPlayer player, Vector3d origin, DQuaternion rawOrientation) {
        CopyingSession copyingSession = copyingSessionMap.remove(player);

        if (copyingSession == null) {
            player.sendSystemMessage(Component.literal("Missing copying session"));
            return;
        }

        DQuaternion orientation = rawOrientation.fixFloatingPointErrorAccumulation();

        if (player.position().distanceToSqr(origin) > 64 * 64) {
            player.sendSystemMessage(Component.literal("Too far away from the portal"));
            return;
        }

        Portal portal = Portal.ENTITY_TYPE.create(player.level());
        assert portal != null;

        portal.readPortalDataFromNbt(copyingSession.portalData);

        PortalState originalPortalState = copyingSession.portalState;

        UnilateralPortalState originalThisSide = originalPortalState.getThisSideState();
        UnilateralPortalState originalOtherSide = originalPortalState.getOtherSideState();

        UnilateralPortalState newThisSide = new UnilateralPortalState(
            player.level().dimension(),
            origin,
            orientation,
            originalThisSide.width(), originalThisSide.height()
        );

        portal.setPortalState(UnilateralPortalState.combine(
            newThisSide, originalOtherSide
        ));
        portal.resetAnimationReferenceState(true, false);

        if (copyingSession.isCut()) {
            McHelper.spawnServerEntity(portal);

            if (copyingSession.hasFlipped) {
                Portal flippedPortal = PortalManipulation.createFlippedPortal(portal, Portal.ENTITY_TYPE);
                flippedPortal.resetAnimationReferenceState(true, false);
                McHelper.spawnServerEntity(flippedPortal);
            }

            if (copyingSession.hasReverse) {
                Portal reversePortal = PortalManipulation.createReversePortal(portal, Portal.ENTITY_TYPE);
                reversePortal.resetAnimationReferenceState(false, true);
                McHelper.spawnServerEntity(reversePortal);

                if (copyingSession.hasParallel) {
                    Portal parallelPortal = PortalManipulation.createFlippedPortal(reversePortal, Portal.ENTITY_TYPE);
                    parallelPortal.resetAnimationReferenceState(false, true);
                    McHelper.spawnServerEntity(parallelPortal);
                }
            }
        }
        else {
            PortalExtension.get(portal).bindCluster = false;
            McHelper.spawnServerEntity(portal);

            if (copyingSession.hasFlipped || copyingSession.hasReverse || copyingSession.hasParallel) {
                player.sendSystemMessage(Component.translatable("imm_ptl.wand.copy.not_copying_cluster"));
                giveCommandStick(player, "/portal complete_bi_way_bi_faced_portal");
            }
        }
    }

    private static void handleClearPortalClipboard(ServerPlayer player) {
        copyingSessionMap.remove(player);
    }


}
