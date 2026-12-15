package qouteall.imm_ptl.core.mixin.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.World;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;
import qouteall.imm_ptl.core.teleportation.CrossPortalSound;

@Mixin(World.class)
public class MixinClientLevel_Sound {

    @Shadow
    @Final
    private Minecraft minecraft;

    @IPVanillaCopy
    @Inject(
        method = "playSound",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onPlaySound(
        double x,
        double y,
        double z,
        SoundEvent soundEvent,
        SoundSource soundSource,
        float volume,
        float pitch,
        boolean distanceDelay,
        long seed,
        CallbackInfo ci
    ) {
        if (!IPGlobal.enableCrossPortalSound) {
            return;
        }

        World this_ = (World) (Object) this;
        Vector3d soundPos = new Vector3d(x, y, z);

        if (!portal_isPosNearPlayer(soundPos)) {
            SimpleSoundInstance crossPortalSound = CrossPortalSound.createCrossPortalSound(
                this_, soundEvent, soundSource, soundPos, volume, pitch, seed
            );
            if (crossPortalSound != null) {
                portal_playSound(crossPortalSound, distanceDelay);
                ci.cancel();
            }
            else if (!CrossPortalSound.isPlayerWorld(this_)) {
                // do not play remote sound when no portal can transfer the sound
                ci.cancel();
            }
        }
    }

    private void portal_playSound(SimpleSoundInstance sound, boolean distanceDelay) {
        double d = minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(sound.getX(), sound.getY(), sound.getZ());
        if (distanceDelay && d > 100.0D) {
            double e = Math.sqrt(d) / 40.0D;
            minecraft.getSoundManager().playDelayed(sound, (int) (e * 20.0D));
        }
        else {
            minecraft.getSoundManager().play(sound);
        }
    }

    private boolean portal_isPosNearPlayer(Vector3d pos) {
        World this_ = (World) (Object) this;

        PlayerLocal player = minecraft.player;

        if (player == null) {
            return false;
        }

        if (this_ != player.level()) {
            return false;
        }

        return pos.distanceToSqr(player.position()) < 64 * 64;
    }

}
