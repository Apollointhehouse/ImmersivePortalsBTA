package qouteall.imm_ptl.core.mixin.common.other_sync;

import net.minecraft.core.TilePos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.World;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking;
import qouteall.imm_ptl.core.network.PacketRedirection;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;
import qouteall.q_misc_util.Helper;

import java.util.List;
import java.util.Set;

@Mixin(value = PlayerList.class, priority = 800)
public class MixinPlayerList {
    @Shadow
    @Final
    private List<ServerPlayer> players;

    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "Lnet/minecraft/server/players/PlayerList;sendLevelInfo(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/World;)V", at = @At("RETURN"))
    private void onSendWorldInfo(ServerPlayer player, World world, CallbackInfo ci) {
        if (!ServerTeleportationManager.of(player.server).isFiringMyChangeDimensionEvent) {
            GlobalPortalStorage.onPlayerLoggedIn(player);
        }
    }

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void onOnPlayerConnect(
        Connection connection, ServerPlayer player,
        CommonListenerCookie commonListenerCookie, CallbackInfo ci
    ) {
        ImmPtlChunkTracking.immediatelyUpdateForPlayer(player);

        // debug
        Helper.LOGGER.info("Player login {} {}", player.level().getGameTime(), player);
    }

    //with redirection
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(
        method = "Lnet/minecraft/server/players/PlayerList;broadcastAll(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/resources/BtaResourceKey;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    public void sendToDimension(Packet<?> packet, BtaResourceKey<World> dimension, CallbackInfo ci) {
        for (ServerPlayer player : players) {
            if (player.level().dimension() == dimension) {
                PacketRedirection.sendRedirectedMessage(
                    player,
                    dimension,
                    (Packet<ClientGamePacketListener>) (Packet) packet
                );
            }
        }

        ci.cancel();
    }

    /**
     * correct the player reference, so that in
     * {@link qouteall.imm_ptl.core.mixin.common.position_sync.MixinServerGamePacketListenerImpl#teleport(double, double, double, float, float, Set)}
     * the player's dimension will be correct
     */
    @Redirect(
        method = "respawn",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;restoreFrom(Lnet/minecraft/server/level/ServerPlayer;Z)V"
        )
    )
    private void onRestoreFrom(ServerPlayer newPlayer, ServerPlayer that, boolean keepEverything) {
        newPlayer.restoreFrom(that, keepEverything);

        newPlayer.connection.player = newPlayer;
    }

    /**
     * @author qoutall
     * mostly for sound events
     * @reason make incompat fail fast
     */
    @Overwrite
    public void broadcast(
        @Nullable Player excludingPlayer,
        double x, double y, double z, double distance,
        BtaResourceKey<World> dimension, Packet<?> packet
    ) {
        ChunkPos chunkPos = new ChunkPos(TilePos.containing(new Vector3d(x, y, z)));

        var recs =
            ImmPtlChunkTracking.getWatchRecordForChunk(dimension, chunkPos.x, chunkPos.z);

        if (recs == null) {
            return;
        }

        for (ImmPtlChunkTracking.PlayerWatchRecord rec : recs.values()) {
            if (rec.isLoadedToPlayer && rec.player != excludingPlayer) {
                if (ImmPtlChunkTracking.isPlayerWatchingChunkWithinRadius(
                    rec.player, dimension, chunkPos.x, chunkPos.z, (int) distance + 16
                )) {
                    rec.player.connection.send(
                        PacketRedirection.createRedirectedMessage(
                            rec.player.getServer(),
                            dimension, (Packet<ClientGamePacketListener>) packet
                        )
                    );
                }
            }
        }
    }
}
