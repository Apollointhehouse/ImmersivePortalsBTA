package qouteall.imm_ptl.core.api;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.World;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityType;
import net.minecraft.core.world.World;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.chunk_loading.ChunkLoader;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking;
import qouteall.imm_ptl.core.network.PacketRedirection;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalManipulation;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.dimension.DimensionIntId;
import qouteall.q_misc_util.my_util.DQuaternion;
import qouteall.q_misc_util.my_util.IntBox;

public class PortalAPI {

    public static void setPortalPositionOrientationAndSize(
        Portal portal,
        Vector3d position,
        DQuaternion orientation,
        double width, double height
    ) {
        portal.setOriginPos(position);
        portal.setOrientationAndSize(
            McHelper.getAxisWFromOrientation(orientation),
            McHelper.getAxisHFromOrientation(orientation),
            width, height
        );
    }

    public static void setPortalOrthodoxShape(Portal portal, Direction facing, AABB portalArea) {
        Tuple<Direction, Direction> directions = Helper.getPerpendicularDirections(facing);

        Vector3d areaSize = Helper.getBoxSize(portalArea);

        AABB boxSurface = Helper.getBoxSurface(portalArea, facing);
        Vector3d center = boxSurface.getCenter();
        portal.setPos(center.x, center.y, center.z);

        portal.setAxisW(Vector3d.atLowerCornerOf(directions.getA().getNormal()));
        portal.setAxisH(Vector3d.atLowerCornerOf(directions.getB().getNormal()));
        portal.setWidth(Helper.getCoordinate(areaSize, directions.getA().getAxis()));
        portal.setHeight(Helper.getCoordinate(areaSize, directions.getB().getAxis()));
    }

    public static void setPortalTransformation(
        Portal portal,
        BtaResourceKey<World> destinationDimension,
        Vector3d destinationPosition,
        @Nullable DQuaternion rotation,
        double scale
    ) {
        portal.setDestinationDimension(destinationDimension);
        portal.setDestination(destinationPosition);
        portal.setRotation(rotation);
        portal.setScaleTransformation(scale);
    }

    public static DQuaternion getPortalOrientationQuaternion(Portal portal) {
        return PortalManipulation.getPortalOrientationQuaternion(portal.getAxisW(), portal.getAxisH());
    }

    public static void setPortalOrientationQuaternion(Portal portal, DQuaternion quaternion) {
        PortalManipulation.setPortalOrientationQuaternion(portal, quaternion);
    }

    /**
     * Using entity.level().addFreshEntity(entity) is enough
     */
    @Deprecated
    public static void spawnServerEntity(Entity entity) {
        McHelper.spawnServerEntity(entity);
    }

    public static <T extends Portal> T createReversePortal(T portal) {
        return (T) PortalManipulation.createReversePortal(
            portal, (EntityType<? extends Portal>) portal.getType()
        );
    }

    public static <T extends Portal> T createFlippedPortal(T portal) {
        return (T) PortalManipulation.createFlippedPortal(
            portal, (EntityType<? extends Portal>) portal.getType()
        );
    }

    public static <T extends Portal> T copyPortal(Portal portal, EntityType<T> entityType) {
        return (T) PortalManipulation.copyPortal(portal, (EntityType<Portal>) entityType);
    }

    public static void addGlobalPortal(
        World world, Portal portal
    ) {
        McHelper.validateOnServerThread();
        GlobalPortalStorage.get(world).addPortal(portal);
    }

    public static void removeGlobalPortal(
        World world, Portal portal
    ) {
        McHelper.validateOnServerThread();
        GlobalPortalStorage.get(world).removePortal(portal);
    }

    public static void addChunkLoaderForPlayer(ServerPlayer player, ChunkLoader chunkLoader) {
        McHelper.validateOnServerThread();
        ImmPtlChunkTracking.addPerPlayerAdditionalChunkLoader(player, chunkLoader);
    }

    /**
     * Note it removes chunk loader by reference, not value equality.
     */
    public static void removeChunkLoaderForPlayer(ServerPlayer player, ChunkLoader chunkLoader) {
        McHelper.validateOnServerThread();
        ImmPtlChunkTracking.removePerPlayerAdditionalChunkLoader(player, chunkLoader);
    }

    public static void addGlobalChunkLoader(MinecraftServer server, ChunkLoader chunkLoader) {
        ImmPtlChunkTracking.addGlobalAdditionalChunkLoader(server, chunkLoader);
    }

    /**
     * Note it removes chunk loader by reference, not value equality.
     */
    public static void removeGlobalChunkLoader(MinecraftServer server, ChunkLoader chunkLoader) {
        ImmPtlChunkTracking.removeGlobalAdditionalChunkLoader(server, chunkLoader);
    }

    /**
     * It can teleport the player without loading screen. Can also teleport regular entities.
     * @return the new entity (for player, it will be the same object)
     */
    public static Entity teleportEntity(Entity entity, World targetWorld, Vector3d targetPos) {
        return ServerTeleportationManager.teleportEntityGeneral(entity, targetPos, targetWorld);
    }

    public static void syncBlockUpdateToClientImmediately(
        World world, IntBox box
    ) {
        ImmPtlChunkTracking.syncBlockUpdateToClientImmediately(world, box);
    }

    // NOTE this should not be used in networking thread
    @Environment(EnvType.CLIENT)
    public static int clientDimKeyToInt(BtaResourceKey<World> dimension) {
        return DimensionIntId.getClientMap().toIntegerId(dimension);
    }

    // NOTE this should not be used in networking thread
    @Environment(EnvType.CLIENT)
    public static BtaResourceKey<World> clientIntToDimKey(int integerId) {
        return DimensionIntId.getClientMap().fromIntegerId(integerId);
    }

    public static int serverDimKeyToInt(MinecraftServer server, BtaResourceKey<World> dimension) {
        return DimensionIntId.getServerMap(server).toIntegerId(dimension);
    }

    public static BtaResourceKey<World> serverIntToDimKey(MinecraftServer server, int integerId) {
        return DimensionIntId.getServerMap(server).fromIntegerId(integerId);
    }

    public static void sendPacketToEntityTrackers(
        Entity entity, Packet<ClientGamePacketListener> packet
    ) {
        McHelper.sendToTrackers(
            entity,
            PacketRedirection.createRedirectedMessage(
                entity.getServer(),
                entity.level().dimension(),
                packet
            )
        );
    }
}
