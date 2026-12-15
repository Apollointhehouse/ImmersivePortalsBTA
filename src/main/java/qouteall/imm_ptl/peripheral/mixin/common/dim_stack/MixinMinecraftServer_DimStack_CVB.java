package qouteall.imm_ptl.peripheral.mixin.common.dim_stack;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.World;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackManagement;

import java.util.Map;

@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer_DimStack_CVB {
    @Shadow
    public abstract World getLevel(BtaResourceKey<World> dimensionType);

    @Shadow
    @Final
    private Map<BtaResourceKey<World>, World> levels;

    @Inject(
        method = "Lnet/minecraft/server/MinecraftServer;createLevels(Lnet/minecraft/server/level/progress/ChunkProgressListener;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;setInitialSpawn(Lnet/minecraft/server/level/World;Lnet/minecraft/world/level/storage/ServerLevelData;ZZ)V"
        )
    )
    private void onBeforeSetupSpawn(ChunkProgressListener worldGenerationProgressListener, CallbackInfo ci) {
        DimStackManagement.onServerEarlyInit((MinecraftServer) (Object) this);
    }

    @Inject(
        method = "Lnet/minecraft/server/MinecraftServer;createLevels(Lnet/minecraft/server/level/progress/ChunkProgressListener;)V",
        at = @At("RETURN")
    )
    private void onCreateWorldsFinishes(
        ChunkProgressListener worldGenerationProgressListener, CallbackInfo ci
    ) {
        DimStackManagement.onServerCreatedWorlds((MinecraftServer) (Object) this);
    }
}
