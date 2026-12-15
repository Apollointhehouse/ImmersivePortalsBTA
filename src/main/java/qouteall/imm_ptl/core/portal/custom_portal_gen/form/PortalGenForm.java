package qouteall.imm_ptl.core.portal.custom_portal_gen.form;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import com.mojang.serialization.MapCodec;
import net.minecraft.Util;
import net.minecraft.core.TilePos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.level.World;
import net.minecraft.core.entity.Entity;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.custom_portal_gen.CustomPortalGeneration;

import java.util.function.Function;

public abstract class PortalGenForm {
    public static final Registry<MapCodec<? extends PortalGenForm>> CODEC_REGISTRY = Util.make(() -> {
        MappedRegistry<MapCodec<? extends PortalGenForm>> registry = new MappedRegistry<>(
            BtaResourceKey.createRegistryKey(McHelper.newResourceLocation("imm_ptl:custom_portal_gen_form")),
            Lifecycle.stable()
        );

        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:classical"), ClassicalForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:heterogeneous"), HeterogeneousForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:flipping_floor_square"), FlippingFloorSquareForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:scaling_square"), ScalingSquareForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:flipping_floor_square_new"), FlippingFloorSquareNewForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:try_hard_to_match"), DiligentForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:convert_conventional_portal"), ConvertConventionalPortalForm.CODEC
        );
        Registry.register(
            registry, McHelper.newResourceLocation("imm_ptl:one_way"), OneWayForm.CODEC
        );

        return registry;
    });

    public static final Codec<PortalGenForm> GENERAL_CODEC =
        CODEC_REGISTRY.byNameCodec().dispatchStable(
            PortalGenForm::getCodec, Function.identity()
        );

    public abstract MapCodec<? extends PortalGenForm> getCodec();

    public abstract PortalGenForm getReverse();

    // Return true for succeeded
    public abstract boolean perform(
        CustomPortalGeneration cpg,
        World fromWorld, TilePos startingPos,
        World toWorld,
        @Nullable Entity triggeringEntity
    );
}
