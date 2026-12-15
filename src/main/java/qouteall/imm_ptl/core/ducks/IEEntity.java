package qouteall.imm_ptl.core.ducks;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.collision.PortalCollisionHandler;
import qouteall.imm_ptl.core.portal.Portal;

public interface IEEntity {
    void ip_notifyCollidingWithPortal(Entity portal);

    @Nullable
    PortalCollisionHandler ip_getPortalCollisionHandler();

    PortalCollisionHandler ip_getOrCreatePortalCollisionHandler();

    void ip_setPortalCollisionHandler(@Nullable PortalCollisionHandler handler);

    @Nullable
    @Deprecated
    Portal ip_getCollidingPortal();

    void ip_tickCollidingPortal();

    boolean ip_isCollidingWithPortal();

    boolean ip_isRecentlyCollidingWithPortal();

    void ip_clearCollidingPortal();

    void ip_unsetRemoved();

    @Nullable AABB ip_getActiveCollisionBox(AABB originalBox);

    // don't trigger entity section update or other update
    // as we are temporarily switching the position
    void ip_setPositionWithoutTriggeringCallback(Vector3d newPos);

    void ip_setWorld(World world);
}
