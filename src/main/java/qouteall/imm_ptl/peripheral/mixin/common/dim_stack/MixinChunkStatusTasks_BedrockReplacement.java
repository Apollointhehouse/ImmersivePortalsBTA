package qouteall.imm_ptl.peripheral.mixin.common.dim_stack;

import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.core.world.chunk.ChunkAccess;
import net.minecraft.core.world.chunk.status.ChunkStatusTasks;
import net.minecraft.core.world.chunk.status.ChunkStep;
import net.minecraft.core.world.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackManagement;

import java.util.concurrent.CompletableFuture;

@Mixin(ChunkStatusTasks.class)
public class MixinChunkStatusTasks_BedrockReplacement {
    @Inject(
        method = "generateSpawn", at = @At("HEAD")
    )
    private static void onGenerateSpawn(
        WorldGenContext worldGenContext, ChunkStep chunkStep, StaticCache2D<GenerationChunkHolder> staticCache2D, ChunkAccess chunkAccess, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        DimStackManagement.replaceBedrock(worldGenContext.level(), chunkAccess);
    }
}
