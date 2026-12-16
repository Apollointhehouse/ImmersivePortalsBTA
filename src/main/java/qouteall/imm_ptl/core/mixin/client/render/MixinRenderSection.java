package qouteall.imm_ptl.core.mixin.client.render;

import net.minecraft.client.render.terrain.ChunkRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import qouteall.imm_ptl.core.ducks.IERenderSection;

@Mixin(ChunkRenderer.class)
public abstract class MixinRenderSection implements IERenderSection {

    private long portal_mark;

    @Shadow
    public abstract void reset();

    private int portal_index;

    @Override
    public void portal_fullyReset() {
        reset();
    }

    @Override
    public long portal_getMark() {
        return portal_mark;
    }

    @Override
    public void portal_setMark(long arg) {
        portal_mark = arg;
    }

    @Override
    public void portal_setIndex(int arg) {
        portal_index = arg;
    }

}
