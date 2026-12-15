package qouteall.imm_ptl.core.mixin.common.mc_util;

import net.minecraft.core.world.entity.EntityLookup;
import net.minecraft.core.world.entity.EntitySectionStorage;
import net.minecraft.core.world.entity.LevelEntityGetterAdapter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelEntityGetterAdapter.class)
public interface IELevelEntityGetterAdapter {
    @Accessor("sectionStorage")
    EntitySectionStorage<?> getCache();

    @Accessor("visibleEntities")
    EntityLookup<?> getIndex();
}
