package qouteall.imm_ptl.peripheral.mixin.client.alternate_dimension;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.World;
import net.minecraft.client.renderer.FogRenderer;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.peripheral.alternate_dimension.AlternateDimensions;

@Mixin(FogRenderer.class)
public class MixinFogRenderer_A_CVB {
    //avoid alternate dimension dark when seeing from overworld
    @Redirect(
        method = "Lnet/minecraft/client/renderer/FogRenderer;setupColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/World;IF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getPosition()Lnet/minecraft/world/phys/Vector3d;"
        )
    )
    private static Vector3d redirectCameraGetPos(Camera camera) {
        World world = Minecraft.getMinecraft().level;
        if (world != null && AlternateDimensions.isAlternateDimension(world)) {
            return new Vector3d(
                camera.getPosition().x,
                Math.max(32.0, camera.getPosition().y),
                camera.getPosition().z
            );
        }
        else {
            return camera.getPosition();
        }
    }
}
