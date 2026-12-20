package org.valkyrienskies.mod.mixin.feature.distance_replace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.util.EntityCompatKt;

/**
 * The reach checks of menus, block breaking and interactions used to go through the distance methods covered by
 * {@link MixinEntity}. They measure the distance from the eyes to a box now.
 */
@Mixin(Player.class)
public class MixinPlayer {
    @WrapOperation(
        method = {
            "isWithinBlockInteractionRange",
            "isWithinEntityInteractionRange(Lnet/minecraft/world/phys/AABB;D)Z"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/phys/AABB;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"
        )
    )
    private double distanceInclShips(final AABB box, final Vec3 eyePosition, final Operation<Double> original) {
        return EntityCompatKt.squaredEyeDistanceInclShips(Player.class.cast(this), box);
    }
}
