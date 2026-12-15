package qouteall.imm_ptl.core;

import net.minecraft.client.util.helper.Textures;
import net.minecraft.core.entity.Entity;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
//import net.minecraft.Util;
import net.minecraft.client.Minecraft;
//import net.minecraft.client.gui.screens.ConfirmLinkScreen;
//import net.minecraft.client.gui.screens.Screen;
//import net.minecraft.client.multiplayer.World;
//import net.minecraft.client.multiplayer.PlayerProfile;
//import net.minecraft.network.chat.Component;
//import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
//import qouteall.imm_ptl.core.compat.bta.BtaResourceLocation;
//import net.minecraft.server.packs.resources.Resource;
//import net.minecraft.core.entity.Entity;
//import net.minecraft.core.world.World;
//import org.joml.Vector3d;
import net.minecraft.core.net.PlayerProfile;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.ducks.IEClientWorld;
import qouteall.imm_ptl.core.platform_specific.O_O;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.StableClientTimer;
import qouteall.q_misc_util.Helper;

import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.lwjgl.opengl.GL11.GL_NO_ERROR;

@Environment(EnvType.CLIENT)
public class CHelper {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static int reportedErrorNum = 0;

    public static PlayerProfile getClientPlayerListEntry() {
        return Minecraft.getMinecraft().getSendQueue().getPlayer(
            Minecraft.getMinecraft().thePlayer.username
        );
    }

    public static World getClientWorld(BtaResourceKey<World> dimension) {
        return ClientWorldLoader.getWorld(dimension);
    }

    @Nullable
    public static List<Portal> getClientGlobalPortal(World world) {
        if (world instanceof World) {
            return ((IEClientWorld) world).ip_getGlobalPortals();
        }
        else {
            return null;
        }
    }

    public static Stream<Portal> getClientNearbyPortals(double range) {
        return IPMcHelper.getNearbyPortals(Minecraft.getMinecraft().thePlayer, range);
    }

    public static void checkGlError() {
        if (!IPGlobal.doCheckGlError) {
            return;
        }
        if (reportedErrorNum > 100) {
            return;
        }
        doCheckGlError();
    }

    public static void doCheckGlError() {
        int errorCode = GL11.glGetError();
        if (errorCode != GL_NO_ERROR) {
            Helper.err("OpenGL Error" + errorCode);
            new Throwable().printStackTrace();
            reportedErrorNum++;
        }
    }

    public static void printChat(String str) {
        Helper.log(str);
        printChat(Component.literal(str));
    }

    public static void printChat(Component text) {
//        Minecraft.getMinecraft().currentScreen.getChat().addMessage(text);
		// TODO: Impl
    }

    public static void openLinkConfirmScreen(
        Screen parent,
        String link
    ) {
		// TODO: Impl

//        Minecraft client = Minecraft.getMinecraft();
//        client.setScreen(new ConfirmLinkScreen(
//            (result) -> {
//                if (result) {
//                    try {
//                        Util.getPlatform().openUri(new URI(link));
//                    }
//                    catch (URISyntaxException e) {
//                        e.printStackTrace();
//                    }
//                }
//                client.setScreen(parent);
//            },
//            link, true
//        ));
    }

    public static Vector3d getCurrentCameraPos() {
        return Minecraft.getMinecraft().activeCamera.getPosition(new Vector3d());
    }

    public static Iterable<Entity> getWorldEntityList(World world) {
        if (!(world instanceof World)) {
            return (Iterable<Entity>) Collections.emptyList().iterator();
        }

        World clientWorld = (World) world;
        return clientWorld.getLoadedEntityList();
    }

    public static double getSmoothCycles(long unitTicks) {
        return (
            StableClientTimer.getStableTickTime() % unitTicks +
                StableClientTimer.getStablePartialTicks()
        ) / (double) unitTicks;
    }

    public static void disableDepthClamp() {
        if (IPGlobal.enableClippingMechanism) {
            GL11.glDisable(GL32.GL_DEPTH_CLAMP);
        }
    }

    public static void enableDepthClamp() {
        if (IPGlobal.enableClippingMechanism) {
            GL11.glEnable(GL32.GL_DEPTH_CLAMP);
        }
    }

    /**
     * Get `modid/textures/dimension/dimension_id.png` first.
     * If missing, then try to get the mod icon.
     * If still missing, return null.
     */
    @Nullable
    public static BtaResourceLocation getDimensionIconPath(BtaResourceKey<World> dimension) {
        BtaResourceLocation dimensionId = dimension.location();

        BtaResourceLocation dimIconPath = BtaResourceLocation.fromNamespaceAndPath(
            dimensionId.getNamespace(),
            "textures/dimension/" + dimensionId.getPath() + ".png"
        );

        BufferedImage resource = Minecraft.getMinecraft().textureManager.getImage(dimIconPath.getNamespace());

        if (resource == Textures.missingTexture) {
            LOGGER.info("Cannot load texture {}", dimIconPath);

            BtaResourceLocation modIconLocation = O_O.getModIconLocation(dimensionId.getNamespace());

            if (modIconLocation == null) {
                return null;
            }

            BtaResourceLocation modIconPath = McHelper.newResourceLocation(
                modIconLocation.getNamespace(),
                modIconLocation.getPath()
            );

            BufferedImage modIconResource = Minecraft.getMinecraft().textureManager.getImage(modIconPath.getNamespace());

            if (modIconResource == Textures.missingTexture) {
                LOGGER.info("Cannot load texture {}", modIconPath);
                return null;
            }

            return modIconPath;
        }

        return dimIconPath;
    }

}
