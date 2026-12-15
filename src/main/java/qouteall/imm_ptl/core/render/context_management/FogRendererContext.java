package qouteall.imm_ptl.core.render.context_management;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.World;
import net.minecraft.client.renderer.FogRenderer;
import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.ducks.IECamera;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * {@link FogRenderer}
 * {@link qouteall.imm_ptl.core.mixin.client.multiworld_awareness.MixinFogRenderer}
 */
@SuppressWarnings("SpellCheckingInspection")
public class FogRendererContext {
    public float red;
    public float green;
    public float blue;
    public int targetBiomeFog = -1;
    public int previousBiomeFog = -1;
    public long biomeChangedTime = -1L;

    public static Consumer<FogRendererContext> copyContextFromObject;
    public static Consumer<FogRendererContext> copyContextToObject;
    public static Supplier<Vector3d> getCurrentFogColor;

    public static StaticFieldsSwappingManager<FogRendererContext> swappingManager;

    public static void init() {
        //load the class and apply mixin
        FogRenderer.class.hashCode();

        swappingManager = new StaticFieldsSwappingManager<>(
            copyContextFromObject, copyContextToObject, false,
            FogRendererContext::new
        );


    }

    public static void update() {
        swappingManager.setOuterDimension(RenderStates.originalPlayerDimension);
        swappingManager.resetChecks();
        if (ClientWorldLoader.getIsInitialized()) {
            ClientWorldLoader.getClientWorlds().forEach(world -> {
                BtaResourceKey<World> dimension = world.dimension();
                swappingManager.contextMap.computeIfAbsent(
                    dimension,
                    k -> new StaticFieldsSwappingManager.ContextRecord<>(
                        dimension,
                        new FogRendererContext(),
                        dimension != RenderStates.originalPlayerDimension
                    )
                );
            });
        }
    }

    public static Vector3d getFogColorOf(
        World destWorld, Vector3d pos
    ) {
        Minecraft client = Minecraft.getMinecraft();

        client.getProfiler().push("get_fog_color");

        World oldWorld = client.level;

        BtaResourceKey<World> newWorldKey = destWorld.dimension();

        swappingManager.contextMap.computeIfAbsent(
            newWorldKey,
            k -> new StaticFieldsSwappingManager.ContextRecord<>(
                k, new FogRendererContext(), true
            )
        );

        swappingManager.pushSwapping(newWorldKey);
        client.level = destWorld;

        Camera newCamera = new Camera();
        ((IECamera) newCamera).portal_setPos(pos);
        ((IECamera) newCamera).portal_setFocusedEntity(client.cameraEntity);

        try {
            FogRenderer.setupColor(
                newCamera,
                RenderStates.getPartialTick(),
                destWorld,
                client.options.getEffectiveRenderDistance(),
                client.gameRenderer.getDarkenWorldAmount(RenderStates.getPartialTick())
            );

            Vector3d result = getCurrentFogColor.get();

            return result;
        }
        finally {
            swappingManager.popSwapping();
            client.level = oldWorld;

            client.getProfiler().pop();
        }
    }

    public static void onPlayerTeleport(BtaResourceKey<World> from, BtaResourceKey<World> to) {
        swappingManager.updateOuterDimensionAndChangeContext(to);
    }

}
