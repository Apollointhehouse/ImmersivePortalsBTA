package qouteall.imm_ptl.peripheral.mixin.common.alternate_dimension;

import net.minecraft.core.world.chunk.ChunkAccess;
import net.minecraft.core.world.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkAccess.class)
public interface IEChunkAccess_AlternateDim {
    @Accessor("noiseChunk")
    void ip_setNoiseChunk(NoiseChunk noiseChunk);
}
