package org.valkyrienskies.mod.mixin.feature.shipyard_leashing;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

/**
 * The distance check and the pull of the leash used to be part of PathfinderMob.tickLeash, see
 * {@link MixinPathfinderMob} for what is left there.
 */
@Mixin(Leashable.class)
public interface MixinLeashable {
    @WrapOperation(
        method = "leashDistanceTo",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getCenter()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 worldAwareCenter(final AABB instance, final Operation<Vec3> original,
        @Local(argsOnly = true) final Entity entity) {
        return VSGameUtilsKt.toWorldCoordinates(entity.level(), original.call(instance));
    }

    @WrapOperation(
        method = "computeElasticInteraction",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;")
    )
    private static Vec3 worldAwarePosition(final Entity instance, final Operation<Vec3> original) {
        return VSGameUtilsKt.toWorldCoordinates(instance.level(), original.call(instance));
    }
}
