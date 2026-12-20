package org.valkyrienskies.mod.mixin.feature.render_leashes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.LoadedShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;

/**
 * Leash rendering and leash culling moved from MobRenderer (1.20.1) to EntityRenderer (26.3).
 */
@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    // For leashes rendering
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;getRopeHoldPosition(F)Lnet/minecraft/world/phys/Vec3;"))
    public Vec3 getRopeHoldPosition(final Entity instance, final float partialTicks,
        final Operation<Vec3> getRopeHoldPosition) {
        final Vec3 origVec = getRopeHoldPosition.call(instance, partialTicks);
        final Vector3d vec = VectorConversionsMCKt.toJOML(origVec);

        final LoadedShip ship = VSGameUtilsKt.getLoadedShipManagingPos(instance.level(), vec);
        if (ship != null) {
            ship.getShipToWorld().transformPosition(vec);
            return VectorConversionsMCKt.toMinecraft(vec);
        } else {
            return origVec;
        }
    }

    /**
     * When a mob is leashed to a fence on a ship, the leash will not be rendered if the mob is outside the frustum
     * even if the leash knot is inside it. This happens because the leash is rendered together with the leashed mob.
     * In vanilla this problem is mitigated via checking whether the knot is inside the frustum.
     * <p>
     * 1.20.1 redirected the Frustum.isVisible call on the leash holder box in MobRenderer.shouldRender. In 26.3 that
     * box is computed once in EntityRenderer.shouldRender and checked with Frustum.isVisible, so the box is transformed
     * where it is computed.
     */
    @WrapOperation(
        method = "shouldRender",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;getBoundingBoxForCulling(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/world/phys/AABB;",
            ordinal = 1
        )
    )
    private AABB transformLeashHolderAABB(final EntityRenderer<?, ?> instance, final Entity leashHolder,
        final float partialTicks, final Operation<AABB> original) {
        return VSGameUtilsKt.transformRenderAABBToWorld(((ClientLevel) leashHolder.level()), leashHolder.position(),
            original.call(instance, leashHolder, partialTicks));
    }
}
