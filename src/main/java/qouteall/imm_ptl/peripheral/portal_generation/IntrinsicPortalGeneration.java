package qouteall.imm_ptl.peripheral.portal_generation;

import com.google.common.collect.Lists;
import net.minecraft.core.TilePos;
import net.minecraft.core.Direction;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.server.level.World;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.portal.PortalShape;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.portal.custom_portal_gen.CustomPortalGeneration;

import java.util.ArrayList;
import java.util.Optional;

public class IntrinsicPortalGeneration {
    public static final IntrinsicNetherPortalForm intrinsicNetherPortalForm =
        new IntrinsicNetherPortalForm();
    public static final DiligentNetherPortalForm diligentNetherPortalForm =
        new DiligentNetherPortalForm();
    public static final PortalHelperForm portalHelperForm =
        new PortalHelperForm();

    public static final CustomPortalGeneration intrinsicToNether = new CustomPortalGeneration(
        Lists.newArrayList(World.OVERWORLD), World.NETHER,
        8, 1,
        true,
        intrinsicNetherPortalForm,
        null, new ArrayList<>(), new ArrayList<>()
    );

    public static final CustomPortalGeneration intrinsicFromNether = intrinsicToNether.getReverse();

    public static final CustomPortalGeneration diligentToNether = new CustomPortalGeneration(
        Lists.newArrayList(World.OVERWORLD), World.NETHER,
        8, 1,
        true,
        diligentNetherPortalForm,
        null, new ArrayList<>(), new ArrayList<>()
    );

    public static final CustomPortalGeneration diligentFromNether = diligentToNether.getReverse();

    public static final CustomPortalGeneration portalHelper = new CustomPortalGeneration(
        Lists.newArrayList(CustomPortalGeneration.ANY_DIMENSION),
        CustomPortalGeneration.THE_SAME_DIMENSION,
        1, 1,
        false, portalHelperForm,
        null, new ArrayList<>(), new ArrayList<>()
    );

    public static void init() {
        intrinsicToNether.identifier = McHelper.newResourceLocation("imm_ptl:intrinsic_nether_portal");
        intrinsicFromNether.identifier = McHelper.newResourceLocation("imm_ptl:intrinsic_nether_portal");

        diligentFromNether.identifier = McHelper.newResourceLocation("imm_ptl:intrinsic_diligent_nether_portal");
        diligentToNether.identifier = McHelper.newResourceLocation("imm_ptl:intrinsic_diligent_nether_portal");

        portalHelper.identifier = McHelper.newResourceLocation("imm_ptl:intrinsic_portal_helper");
    }

    /**
     * There are two ways of creating nether portal:
     * 1. the player ignites on obsidian (using flint and steel or other items)
     * 2. the fire spreads to obsidian
     */
    public static boolean onFireLitOnObsidian(
        World fromWorld,
        TilePos firePos,
        @Nullable Entity triggeringEntity
    ) {
        IPGlobal.NetherPortalMode mode = IPGlobal.netherPortalMode;

        if (mode == IPGlobal.NetherPortalMode.normal || mode == IPGlobal.NetherPortalMode.adaptive) {
            BtaResourceKey<World> fromDimension = fromWorld.dimension();

            if (fromDimension == World.OVERWORLD) {
                CustomPortalGeneration gen =
                    mode == IPGlobal.NetherPortalMode.normal ?
                        IntrinsicPortalGeneration.intrinsicToNether :
                        diligentToNether;
                return gen.perform(fromWorld, firePos, triggeringEntity);
            }
            else if (fromDimension == World.NETHER) {
                CustomPortalGeneration gen =
                    mode == IPGlobal.NetherPortalMode.normal ?
                        IntrinsicPortalGeneration.intrinsicFromNether :
                        diligentFromNether;
                return gen.perform(fromWorld, firePos, triggeringEntity);
            }
        }

        return false;
    }

    public static boolean activatePortalHelper(
        World fromWorld,
        TilePos firePos
    ) {
        return portalHelper.perform(fromWorld, firePos, null);
    }

    public static boolean onCrouchingPlayerIgnite(
        World world,
        ServerPlayer player,
        TilePos firePos
    ) {
        if (IPGlobal.netherPortalMode == IPGlobal.NetherPortalMode.disabled) {
            return false;
        }

        if (!IPGlobal.lightVanillaNetherPortalWhenCrouching) {
            return false;
        }

        boolean dimensionCorrect =
            world.dimension() == World.OVERWORLD || world.dimension() == World.NETHER;

        if (!dimensionCorrect) {
            return false;
        }

        Optional<PortalShape> newPortal = PortalShape.findEmptyPortalShape(world, firePos, Direction.Axis.X);

        if (newPortal.isEmpty()) {
            return false;
        }

        PortalShape areaHelper = newPortal.get();
        areaHelper.createPortalBlocks();
        return true;
    }
}
