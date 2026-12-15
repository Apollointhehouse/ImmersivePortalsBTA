package qouteall.imm_ptl.core.portal.nether_portal;

import net.minecraft.core.entity.EntityType;
import net.minecraft.core.world.World;
import qouteall.imm_ptl.core.portal.PortalPlaceholderBlock;

public class GeneralBreakablePortal extends BreakablePortalEntity {

    public static final EntityType<GeneralBreakablePortal> ENTITY_TYPE =
        createPortalEntityType(GeneralBreakablePortal::new);

    public GeneralBreakablePortal(EntityType<?> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected boolean isPortalIntactOnThisSide() {
        boolean areaIntact = blockPortalShape.area.stream()
            .allMatch(blockPos ->
                level().getBlockState(blockPos).getBlock() == PortalPlaceholderBlock.instance
            );
        boolean frameIntact = blockPortalShape.frameAreaWithoutCorner.stream()
            .allMatch(blockPos -> !level().isEmptyBlock(blockPos));
        return areaIntact && frameIntact;
    }

    @Override
    protected void addSoundAndParticle() {

    }
}
