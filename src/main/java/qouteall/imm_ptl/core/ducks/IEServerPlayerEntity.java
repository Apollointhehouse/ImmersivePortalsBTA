package qouteall.imm_ptl.core.ducks;

import net.minecraft.server.level.World;
import net.minecraft.core.entity.Entity;
import org.joml.Vector3d;

public interface IEServerPlayerEntity {

    void ip_stopRidingWithoutTeleportRequest();

    void ip_startRidingWithoutTeleportRequest(Entity newVehicle);

    void portal_worldChanged(World fromWorld, Vector3d fromPos);
}
