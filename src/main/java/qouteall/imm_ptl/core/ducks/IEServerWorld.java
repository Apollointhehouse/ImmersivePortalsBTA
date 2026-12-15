package qouteall.imm_ptl.core.ducks;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.entity.PersistentEntitySectionManager;

public interface IEServerWorld {
    PersistentEntitySectionManager<Entity> ip_getEntityManager();
}
