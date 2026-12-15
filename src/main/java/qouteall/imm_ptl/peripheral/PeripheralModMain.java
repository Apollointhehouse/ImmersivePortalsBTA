package qouteall.imm_ptl.peripheral;

import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.network.chat.Component;
import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;
import net.minecraft.core.item.BlockItem;
import net.minecraft.core.item.CreativeModeTab;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.biome.BiomeSource;
import net.minecraft.core.block.Block;
import net.minecraft.core.world.chunk.ChunkGenerator;
import qouteall.dimlib.api.DimensionAPI;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.peripheral.alternate_dimension.AlternateDimensions;
import qouteall.imm_ptl.peripheral.alternate_dimension.ChaosBiomeSource;
import qouteall.imm_ptl.peripheral.alternate_dimension.ErrorTerrainGenerator;
import qouteall.imm_ptl.peripheral.alternate_dimension.FormulaGenerator;
import qouteall.imm_ptl.peripheral.alternate_dimension.NormalSkylandGenerator;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackManagement;
import qouteall.imm_ptl.peripheral.portal_generation.IntrinsicPortalGeneration;
import qouteall.imm_ptl.peripheral.wand.ClientPortalWandPortalDrag;
import qouteall.imm_ptl.peripheral.wand.PortalWandInteraction;
import qouteall.imm_ptl.peripheral.wand.PortalWandItem;

import java.util.function.BiConsumer;

public class PeripheralModMain {

    public static final Block portalHelperBlock =
        new Block(FabricBlockSettings.of().noOcclusion().isRedstoneConductor((a, b, c) -> false));

    public static final BlockItem portalHelperBlockItem =
        new PortalHelperItem(PeripheralModMain.portalHelperBlock, new Item.Properties());

    public static final CreativeModeTab TAB =
        FabricItemGroup.builder()
            .icon(() -> new ItemStack(PortalWandItem.instance))
            .title(Component.translatable("imm_ptl.item_group"))
            .displayItems((enabledFeatures, entries) -> {
                PortalWandItem.addIntoCreativeTag(entries);

                CommandStickItem.addIntoCreativeTag(entries);

                entries.accept(PeripheralModMain.portalHelperBlockItem);
            })
            .build();

    @Environment(EnvType.CLIENT)
    public static void initClient() {
        IPOuterClientMisc.initClient();

        PortalWandItem.initClient();

        ClientPortalWandPortalDrag.init();
    }

    public static void init() {
        FormulaGenerator.init();

        IntrinsicPortalGeneration.init();

        DimStackManagement.init();

        AlternateDimensions.init();

        DimensionAPI.suppressExperimentalWarningForNamespace("immersive_portals");

        PortalWandItem.init();

        CommandStickItem.init();

        PortalWandInteraction.init();

        CommandStickItem.registerCommandStickTypes();

    }

    public static void registerItems(BiConsumer<BtaResourceLocation, Item> regFunc) {
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals", "portal_helper"),
            portalHelperBlockItem
        );

        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals:command_stick"),
            CommandStickItem.instance
        );

        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals:portal_wand"),
            PortalWandItem.instance
        );
    }

    public static void registerBlocks(BiConsumer<BtaResourceLocation, Block> regFunc) {
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals", "portal_helper"),
            portalHelperBlock
        );
    }

    public static void registerChunkGenerators(
        BiConsumer<BtaResourceLocation, MapCodec<? extends ChunkGenerator>> regFunc
    ) {
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals:error_terrain_generator"),
            ErrorTerrainGenerator.MAP_CODEC
        );
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals:normal_skyland_generator"),
            NormalSkylandGenerator.MAP_CODEC
        );
    }

    public static void registerBiomeSources(
        BiConsumer<BtaResourceLocation, MapCodec<? extends BiomeSource>> regFunc
    ) {
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals:chaos_biome_source"),
            ChaosBiomeSource.MAP_CODEC
        );
    }

    public static void registerCreativeTabs(
        BiConsumer<BtaResourceLocation, CreativeModeTab> regFunc
    ) {
        regFunc.accept(
            McHelper.newResourceLocation("immersive_portals", "general"),
            TAB
        );
    }
}
