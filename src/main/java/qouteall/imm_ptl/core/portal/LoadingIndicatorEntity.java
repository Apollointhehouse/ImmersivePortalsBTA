package qouteall.imm_ptl.core.portal;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.TilePos;
import net.minecraft.core.particles.ParticleTypes;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityDimensions;
import net.minecraft.core.entity.EntityType;
import net.minecraft.core.entity.MobCategory;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import qouteall.q_misc_util.my_util.IntBox;

public class LoadingIndicatorEntity extends Entity {
    public static final EntityType<LoadingIndicatorEntity> entityType =
        FabricEntityTypeBuilder.create(
            MobCategory.MISC,
            (EntityType.EntityFactory<LoadingIndicatorEntity>) LoadingIndicatorEntity::new
        ).dimensions(
            EntityDimensions.fixed(1, 1)
        ).fireImmune().trackable(96, 20).build();

    private static final EntityDataAccessor<Component> TEXT = SynchedEntityData.defineId(
        LoadingIndicatorEntity.class, EntityDataSerializers.COMPONENT
    );
    private static final EntityDataAccessor<TilePos> BOX_LOW_POS = SynchedEntityData.defineId(
        LoadingIndicatorEntity.class, EntityDataSerializers.BLOCK_POS
    );
    private static final EntityDataAccessor<TilePos> BOX_HIGH_POS = SynchedEntityData.defineId(
        LoadingIndicatorEntity.class, EntityDataSerializers.BLOCK_POS
    );

    public boolean isValid = false;

    public LoadingIndicatorEntity(EntityType type, World world) {
        super(type, world);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide()) {
            tickClient();
        }
        else {
            // remove after quitting server and restarting
            if (!isValid) {
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private void tickClient() {
        addParticles();

        if (tickCount > 40) {
            PlayerLocal player = Minecraft.getMinecraft().player;

            if (player != null &&
                player.level() == level() &&
                player.position().distanceToSqr(position()) < 16 * 16
            ) {
                showMessageClient();
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private void addParticles() {
        int num = tickCount < 100 ? 50 : 20;

        IntBox box = getBox();
        TilePos size = box.getSize();
        RandomSource random = level().getRandom();

        for (int i = 0; i < num; i++) {
            Vector3d p = new Vector3d(
                random.nextDouble(), random.nextDouble(), random.nextDouble()
            ).multiply(Vector3d.atLowerCornerOf(size)).add(Vector3d.atLowerCornerOf(box.l));

            double speedMultiplier = 20;

            double vx = speedMultiplier * ((double) random.nextFloat() - 0.5D) * 0.5D;
            double vy = speedMultiplier * ((double) random.nextFloat() - 0.5D) * 0.5D;
            double vz = speedMultiplier * ((double) random.nextFloat() - 0.5D) * 0.5D;

            level().addParticle(
                ParticleTypes.PORTAL,
                p.x, p.y, p.z,
                vx, vy, vz
            );
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TEXT, Component.literal("Loading..."));
        builder.define(BOX_LOW_POS, TilePos.ZERO);
        builder.define(BOX_HIGH_POS, TilePos.ZERO);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {

    }

    public void inform(Component str) {
        setText(str);
    }

    public void setText(Component str) {
        getEntityData().set(TEXT, str);
    }

    public Component getText() {
        return getEntityData().get(TEXT);
    }

    public void setBox(IntBox box) {
        getEntityData().set(BOX_LOW_POS, box.l);
        getEntityData().set(BOX_HIGH_POS, box.h);
    }

    public IntBox getBox() {
        return new IntBox(
            getEntityData().get(BOX_LOW_POS),
            getEntityData().get(BOX_HIGH_POS)
        );
    }

    @Environment(EnvType.CLIENT)
    private void showMessageClient() {
        Gui inGameHud = Minecraft.getMinecraft().gui;
        inGameHud.setOverlayMessage(
            getText(), false
        );
    }
}
