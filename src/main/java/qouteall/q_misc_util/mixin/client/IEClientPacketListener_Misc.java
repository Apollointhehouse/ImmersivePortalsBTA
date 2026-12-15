package qouteall.q_misc_util.mixin.client;

import net.minecraft.client.multiplayer.ClientPacketListener;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(ClientPacketListener.class)
public interface IEClientPacketListener_Misc {
    @Accessor("levels")
    void ip_setLevels(Set<BtaResourceKey<World>> arg);
}
