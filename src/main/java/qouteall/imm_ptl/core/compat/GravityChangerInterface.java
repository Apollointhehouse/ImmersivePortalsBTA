package qouteall.imm_ptl.core.compat;

import gravity_changer.api.GravityChangerAPI;
import gravity_changer.util.RotationUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.McHelper;
import qouteall.q_misc_util.my_util.DQuaternion;

public class GravityChangerInterface {
    public static Invoker invoker = new Invoker();

    public static class Invoker {
        public boolean isGravityChangerPresent() {
            return false;
        }

        public Vector3d getEyeOffset(Entity entity) {
            return new Vector3d(0, entity.getEyeHeight(), 0);
        }

        public Direction getGravityDirection(Entity entity) {
            return Direction.DOWN;
        }

        public Direction getBaseGravityDirection(Entity entity) {
            return Direction.DOWN;
        }

        public void setClientPlayerGravityDirection(Player player, Direction direction) {
            warnGravityChangerNotPresent();
        }

        public void setBaseGravityDirectionServer(Entity entity, Direction direction) {
            // nothing
        }

        @Nullable
        public DQuaternion getExtraCameraRotation(Direction gravityDirection) {
            return null;
        }

        public Vector3d getWorldVelocity(Entity entity) {
            return entity.getDeltaMovement();
        }

        public void setWorldVelocity(Entity entity, Vector3d newVelocity) {
            entity.setDeltaMovement(newVelocity);
        }

        public Vector3d transformPlayerToWorld(Direction gravity, Vector3d vec3d) {
            return vec3d;
        }

        public Vector3d transformWorldToPlayer(Direction gravity, Vector3d vec3d) {
            return vec3d;
        }

        public Direction transformDirPlayerToWorld(Direction gravity, Direction direction) {
            return direction;
        }

        public Direction transformDirWorldToPlayer(Direction gravity, Direction direction) {
            return direction;
        }
    }

    private static boolean warned = false;

    @Environment(EnvType.CLIENT)
    private static void warnGravityChangerNotPresent() {
        if (!warned) {
            warned = true;
            CHelper.printChat(Component.translatable("imm_ptl.missing_gravity_changer")
                .append(McHelper.getLinkText("https://modrinth.com/mod/gravity-api-fork"))
            );
        }
    }

    public static class OnGravityChangerPresent extends Invoker {
        @Override
        public boolean isGravityChangerPresent() {
            return true;
        }

        @Override
        public Vector3d getEyeOffset(Entity entity) {
            return GravityChangerAPI.getEyeOffset(entity);
        }

        @Override
        public Direction getGravityDirection(Entity entity) {
            return GravityChangerAPI.getGravityDirection(entity);
        }

        @Override
        public Direction getBaseGravityDirection(Entity entity) {
            return GravityChangerAPI.getBaseGravityDirection(entity);
        }

        @Override
        public void setBaseGravityDirectionServer(Entity entity, Direction direction) {
            GravityChangerAPI.setBaseGravityDirection(entity, direction);
        }

        @Override
        public void setClientPlayerGravityDirection(Player player, Direction direction) {
            setClientPlayerGravityDirectionClientOnly(player, direction);
        }

        @Environment(EnvType.CLIENT)
        private void setClientPlayerGravityDirectionClientOnly(
            Player player, Direction direction
        ) {
            Validate.isTrue(Minecraft.getMinecraft().isSameThread());

            GravityChangerAPI.instantlySetClientBaseGravityDirection(player, direction);
        }

        @Nullable
        @Override
        public DQuaternion getExtraCameraRotation(Direction gravityDirection) {
            if (gravityDirection == Direction.DOWN) {
                return null;
            }

            return DQuaternion.fromMcQuaternion(RotationUtil.getWorldRotationQuaternion(gravityDirection));
        }

        @Override
        public Vector3d getWorldVelocity(Entity entity) {
            return GravityChangerAPI.getWorldVelocity(entity);
        }

        @Override
        public void setWorldVelocity(Entity entity, Vector3d newVelocity) {
            GravityChangerAPI.setWorldVelocity(entity, newVelocity);
        }

        @Override
        public Vector3d transformPlayerToWorld(Direction gravity, Vector3d vec3d) {
            return RotationUtil.vecPlayerToWorld(vec3d, gravity);
        }

        @Override
        public Vector3d transformWorldToPlayer(Direction gravity, Vector3d vec3d) {
            return RotationUtil.vecWorldToPlayer(vec3d, gravity);
        }

        @Override
        public Direction transformDirPlayerToWorld(Direction gravity, Direction direction) {
            return RotationUtil.dirPlayerToWorld(direction, gravity);
        }

        @Override
        public Direction transformDirWorldToPlayer(Direction gravity, Direction direction) {
            return RotationUtil.dirWorldToPlayer(direction, gravity);
        }
    }
}
