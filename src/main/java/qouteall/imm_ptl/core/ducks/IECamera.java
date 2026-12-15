package qouteall.imm_ptl.core.ducks;

import net.minecraft.client.multiplayer.World;
import net.minecraft.core.entity.Entity;
import org.joml.Vector3d;

public interface IECamera {
    void ip_resetState(Vector3d pos, World currWorld);

    void portal_setPos(Vector3d pos);

    float ip_getCameraY();

    float ip_getLastCameraY();

    void ip_setCameraY(float cameraY, float lastCameraY);

    void portal_setFocusedEntity(Entity arg);
}
