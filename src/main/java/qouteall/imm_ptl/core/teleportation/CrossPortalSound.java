package qouteall.imm_ptl.core.teleportation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.World;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.IPMcHelper;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

import java.util.Comparator;

@Environment(EnvType.CLIENT)
public class CrossPortalSound {
    public static final float VOLUME_RADIUS_MULT = 16f;
    public static final float MIN_SOUND_RADIUS = 16f;

    public static boolean isPlayerWorld(World world) {
        return world.dimension() == RenderStates.originalPlayerDimension;
    }

    @Nullable
    public static SimpleSoundInstance createCrossPortalSound(
        World soundWorld,
        SoundEvent soundEvent,
        SoundSource soundSource,
        Vector3d soundPos,
        float soundVol,
        float soundPitch,
        long seed
    ) {
        Minecraft client = Minecraft.getMinecraft();

        if (client.player == null) {
            return null;
        }

        soundWorld.getProfiler().push("cross_portal_sound");

        double soundRadius = Math.min(64, Math.max(VOLUME_RADIUS_MULT * soundVol, MIN_SOUND_RADIUS));
        Vector3d playerCameraPos = RenderStates.originalPlayerPos.add(
            McHelper.getEyeOffset(client.player)
        );

        // find portals in range of the sound
        SimpleSoundInstance result = IPMcHelper.getNearbyPortalList(
            soundWorld, soundPos, IPGlobal.maxNormalPortalRadius,
            portal -> portal.getDestDim() == RenderStates.originalPlayerDimension &&
                isPlayerInRange(portal, soundPos, soundRadius, playerCameraPos)
        ).stream().min(
            // use portal that is closest to the sound
            Comparator.comparingDouble(portal -> getPortalDistance(portal, soundPos))
        ).map(
            portal -> {
                // set sound position to the point the sound would exit the portal
                Vector3d soundEnterPortalPoint = portal.getNearestPointInPortal(soundPos);
                Vector3d soundExitPortalPoint = portal.transformPoint(soundEnterPortalPoint);

                // reduce volume based on distance from the sound source to the portal entry point
                float volumeToEnterPortal =
                    (float) soundEnterPortalPoint.distanceTo(soundPos) / VOLUME_RADIUS_MULT;

                float volumeMultiplier =
                    Math.max(0, 1 - (float) (playerCameraPos.distanceTo(soundExitPortalPoint) / VOLUME_RADIUS_MULT));

                float volumeAtPortal = Math.max(0, soundVol - volumeToEnterPortal) * volumeMultiplier;

                return new SimpleSoundInstance(
                    soundEvent,
                    soundSource,
                    volumeAtPortal,
                    soundPitch,
                    RandomSource.create(seed),
                    soundExitPortalPoint.x(),
                    soundExitPortalPoint.y(),
                    soundExitPortalPoint.z()
                );
            }
        ).orElse(null);

        soundWorld.getProfiler().pop();

        return result;
    }

    private static boolean isPlayerInRange(
        Portal portal, Vector3d soundPos, double soundRadius, Vector3d playerCameraPos
    ) {
        Vector3d soundExitPoint = portal.transformPoint(portal.getNearestPointInPortal(soundPos));
        return soundExitPoint.closerThan(playerCameraPos, soundRadius);
    }

    private static double getPortalDistance(Portal portal, Vector3d soundPos) {
        Vector3d soundEnterPortalPoint = portal.getNearestPointInPortal(soundPos);
        return soundEnterPortalPoint.distanceToSqr(soundPos);
    }
}
