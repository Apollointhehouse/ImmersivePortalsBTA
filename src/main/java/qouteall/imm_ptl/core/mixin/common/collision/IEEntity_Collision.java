package qouteall.imm_ptl.core.mixin.common.collision;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import net.minecraft.core.util.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(Entity.class)
public interface IEEntity_Collision {
    @Invoker("collideWithShapes")
    static Vector3d ip_CollideWithShapes(Vector3d vec3, AABB aABB, List<VoxelShape> list) {
        throw new UnsupportedOperationException();
    }
}
