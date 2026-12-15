package qouteall.imm_ptl.core.ducks;

import net.minecraft.server.level.World;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public interface IEServerPlayerEntity {

    void ip_stopRidingWithoutTeleportRequest();

    void ip_startRidingWithoutTeleportRequest(Entity newVehicle);

    void portal_worldChanged(World fromWorld, Vec3 fromPos);
}
