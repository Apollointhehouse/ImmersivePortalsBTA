package qouteall.imm_ptl.core.mixin.common.miscellaneous;

import net.minecraft.core.BlockPos;
import net.minecraft.core.world.BlockGetter;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import qouteall.imm_ptl.core.IPMcHelper;
import qouteall.q_misc_util.Helper;

import java.util.function.BiFunction;
import java.util.function.Function;

@Mixin(BlockGetter.class)
public interface MixinBlockGetter {

	// avoid lagging due to long block traversal
	@ModifyVariable(
		method = "traverseBlocks",
		at = @At("HEAD"),
		argsOnly = true,
		index = 1
	)
	private static <T, C> Vector3d onTraverseBlocks(
		Vector3d originalArgument,
		Vector3d from, Vector3d _to, C context,
		BiFunction<C, BlockPos, T> tester, Function<C, T> onFail
	) {
		if (from.distanceToSqr(_to) > (512 * 512)) {
			IPMcHelper.limitedLogger.invoke(() -> {
				Helper.LOGGER.error("Raycast too far", new Throwable());
			});
			return _to.subtract(from).normalize().scale(30).add(from);
		}
		return _to;
	}

}
