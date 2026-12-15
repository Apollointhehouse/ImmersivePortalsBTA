package qouteall.imm_ptl.core.ducks;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.entity.LevelEntityGetter;
import net.minecraft.core.world.storage.WritableLevelData;

public interface IEWorld {

    WritableLevelData ip_getLevelData();

    void portal_setWeather(float rainGradPrev, float rainGrad, float thunderGradPrev, float thunderGrad);

    LevelEntityGetter<Entity> portal_getEntityLookup();

    Thread portal_getThread();
}
