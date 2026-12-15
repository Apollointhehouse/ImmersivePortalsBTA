package qouteall.imm_ptl.core.portal.global_portals;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.World;
import qouteall.imm_ptl.core.portal.Portal;

// NOTE don't use `instanceof GlobalTrackedPortal`. Use `portal.getIsGlobal()` instead
public class GlobalTrackedPortal extends Portal {
    public static final EntityType<GlobalTrackedPortal> ENTITY_TYPE =
        createPortalEntityType(GlobalTrackedPortal::new);

    public GlobalTrackedPortal(
        EntityType<?> entityType,
        World world
    ) {
        super(entityType, world);
    }

}
