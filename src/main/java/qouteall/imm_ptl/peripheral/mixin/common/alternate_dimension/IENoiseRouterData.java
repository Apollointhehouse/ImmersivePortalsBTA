package qouteall.imm_ptl.peripheral.mixin.common.alternate_dimension;

import net.minecraft.core.HolderGetter;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.levelgen.DensityFunction;
import net.minecraft.core.world.levelgen.NoiseRouter;
import net.minecraft.core.world.levelgen.NoiseRouterData;
import net.minecraft.core.world.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(NoiseRouterData.class)
public interface IENoiseRouterData {
    @Invoker("end")
    public static NoiseRouter ip_end(HolderGetter<DensityFunction> holderGetter){
        throw new RuntimeException();
    }

    @Invoker("noNewCaves")
    public static NoiseRouter ip_noNewCaves(HolderGetter<DensityFunction> holderGetter, HolderGetter<NormalNoise.NoiseParameters> holderGetter2, DensityFunction densityFunction){
        throw new RuntimeException();
    }

    @Invoker("slideEndLike")
    public static DensityFunction ip_slideEndLike(DensityFunction densityFunction, int i, int j) {
        throw new RuntimeException();
    }

    @Invoker("getFunction")
    public static DensityFunction ip_getFunction(HolderGetter<DensityFunction> holderGetter, BtaResourceKey<DensityFunction> resourceKey) {
        throw new RuntimeException();
    }

    @Accessor("BASE_3D_NOISE_END")
    public static BtaResourceKey<DensityFunction> get_BASE_3D_NOISE_END(){throw new RuntimeException();}



}
