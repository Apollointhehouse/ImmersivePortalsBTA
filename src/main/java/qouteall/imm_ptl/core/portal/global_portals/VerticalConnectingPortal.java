package qouteall.imm_ptl.core.portal.global_portals;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.level.World;
import net.minecraft.core.entity.EntityType;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalExtension;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.MiscHelper;
import qouteall.q_misc_util.my_util.DQuaternion;

import java.util.function.Predicate;

public class VerticalConnectingPortal extends GlobalTrackedPortal {
    public static final EntityType<VerticalConnectingPortal> ENTITY_TYPE =
        createPortalEntityType(VerticalConnectingPortal::new);

    public static enum ConnectorType {
        ceil, floor
    }

    private static Predicate<Portal> getPredicate(ConnectorType connectorType) {
        switch (connectorType) {
            case floor:
                return portal -> portal instanceof VerticalConnectingPortal && portal.getNormal().y > 0;
            default:
            case ceil:
                return portal -> portal instanceof VerticalConnectingPortal && portal.getNormal().y < 0;
        }
    }

    public VerticalConnectingPortal(EntityType<?> entityType, World world) {
        super(entityType, world);
    }

    public static void connect(
        BtaResourceKey<World> from,
        ConnectorType connectorType,
        BtaResourceKey<World> to
    ) {
        connect(from, connectorType, to, false);
    }

    public static void connect(
        BtaResourceKey<World> from,
        ConnectorType connectorType,
        BtaResourceKey<World> to,
        boolean respectSpaceRatio
    ) {
        removeConnectingPortal(connectorType, from);

        World fromWorld = MiscHelper.getServer().getLevel(from);
        World toWorld = MiscHelper.getServer().getLevel(to);

        VerticalConnectingPortal connectingPortal = createConnectingPortal(
            fromWorld,
            connectorType,
            toWorld,
            respectSpaceRatio ?
                fromWorld.dimensionType().coordinateScale() /
                    toWorld.dimensionType().coordinateScale()
                : 1.0,
            false,
            0,
            McHelper.getMinY(fromWorld), McHelper.getMaxContentYExclusive(fromWorld),
            McHelper.getMinY(toWorld),
            McHelper.getMaxContentYExclusive(toWorld)
        );

        GlobalPortalStorage storage = GlobalPortalStorage.get(fromWorld);

        storage.addPortal(connectingPortal);
    }

    public static void connectMutually(
        BtaResourceKey<World> up,
        BtaResourceKey<World> down,
        boolean respectSpaceRatio
    ) {

        connect(up, ConnectorType.floor, down, respectSpaceRatio);
        connect(down, ConnectorType.ceil, up, respectSpaceRatio);
    }

    public static VerticalConnectingPortal createConnectingPortal(
        World fromWorld,
        ConnectorType connectorType,
        World toWorld,
        double scaling,
        boolean inverted,
        double rotationAlongYDegrees,
        int fromWorldMinY, int fromWorldMaxY, int toWorldMinY, int toWorldMaxY
    ) {
        VerticalConnectingPortal verticalConnectingPortal = new VerticalConnectingPortal(
            VerticalConnectingPortal.ENTITY_TYPE, fromWorld
        );

        verticalConnectingPortal.setDestDim(toWorld.dimension());
        verticalConnectingPortal.setWidth(23333333333.0d);
        verticalConnectingPortal.setHeight(23333333333.0d);

        switch (connectorType) {
            case floor:
                verticalConnectingPortal.setPos(0, fromWorldMinY, 0);
                verticalConnectingPortal.setAxisW(new Vector3d(0, 0, 1));
                verticalConnectingPortal.setAxisH(new Vector3d(1, 0, 0));
                break;
            case ceil:
                verticalConnectingPortal.setPos(0, fromWorldMaxY, 0);
                verticalConnectingPortal.setAxisW(new Vector3d(1, 0, 0));
                verticalConnectingPortal.setAxisH(new Vector3d(0, 0, 1));
                break;
        }


        if (!inverted) {
            switch (connectorType) {
                case floor:
                    verticalConnectingPortal.setDestination(new Vector3d(0, toWorldMaxY, 0));
                    break;
                case ceil:
                    verticalConnectingPortal.setDestination(new Vector3d(0, toWorldMinY, 0));
                    break;
            }
        }
        else {
            switch (connectorType) {
                case floor:
                    verticalConnectingPortal.setDestination(new Vector3d(0, toWorldMinY, 0));
                    break;
                case ceil:
                    verticalConnectingPortal.setDestination(new Vector3d(0, toWorldMaxY, 0));
                    break;
            }
        }

        DQuaternion inversionRotation = inverted ?
            DQuaternion.rotationByDegrees(new Vector3d(1, 0, 0), 180) : null;
        DQuaternion additionalRotation = rotationAlongYDegrees != 0 ?
            DQuaternion.rotationByDegrees(new Vector3d(0, 1, 0), rotationAlongYDegrees) : null;
        DQuaternion rotation = Helper.combineNullable(
            inversionRotation, additionalRotation, DQuaternion::hamiltonProduct
        );
        verticalConnectingPortal.setRotation(rotation);

        if (scaling != 1.0) {
            verticalConnectingPortal.setScaling(scaling);
            verticalConnectingPortal.setTeleportChangesScale(false);
            PortalExtension.get(verticalConnectingPortal).adjustPositionAfterTeleport = false;
        }

        return verticalConnectingPortal;
    }

    public static void removeConnectingPortal(
        ConnectorType connectorType,
        BtaResourceKey<World> dimension
    ) {
        removeConnectingPortal(getPredicate(connectorType), dimension);
    }

    private static void removeConnectingPortal(
        Predicate<Portal> predicate, BtaResourceKey<World> dimension
    ) {
        World endWorld = MiscHelper.getServer().getLevel(dimension);
        GlobalPortalStorage storage = GlobalPortalStorage.get(endWorld);

        storage.removePortals(
            portal -> portal instanceof VerticalConnectingPortal && predicate.test(portal)
        );
    }

    public static VerticalConnectingPortal getConnectingPortal(
        World world, ConnectorType type
    ) {
        return (VerticalConnectingPortal) GlobalPortalStorage.getGlobalPortals(world).stream()
            .filter(getPredicate(type))
            .findFirst().orElse(null);
    }

}
