package org.valkyrienskies.mod.mixin.feature.compass;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.core.api.ships.LoadedShip;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.entity.ShipMountedToData;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;

/**
 * Not in 1.20.1: a compass held by a player seated on a ship (whose position is in the shipyard and whose rotation is
 * relative to the ship), or in an item frame on a ship, pointed the wrong way. Use the position and rotation in the
 * world.
 */
@Mixin(CompassAngleState.class)
public abstract class MixinCompassAngleState {

    @WrapOperation(method = {"isValidCompassTargetPos", "getAngleFromEntityToPos"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ItemOwner;position()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 positionInWorld(final ItemOwner owner, final Operation<Vec3> original) {
        final Vec3 position = original.call(owner);
        final ShipTransform transform = vs$shipTransform(owner, position);
        if (transform == null) {
            return position;
        }
        final ShipMountedToData mounted = owner instanceof final Entity entity ? VSGameUtilsKt.getShipMountedToData(entity, null) : null;
        final Vector3dc inShip = mounted != null ? mounted.getMountPosInShip() : VectorConversionsMCKt.toJOML(position);
        return VectorConversionsMCKt.toMinecraft(transform.getShipToWorld().transformPosition(inShip, new Vector3d()));
    }

    @WrapOperation(method = "getWrappedVisualRotationY",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ItemOwner;getVisualRotationYInDegrees()F"))
    private static float rotationInWorld(final ItemOwner owner, final Operation<Float> original) {
        final float rotation = original.call(owner);
        final ShipTransform transform = vs$shipTransform(owner, owner.position());
        if (transform == null) {
            return rotation;
        }
        final Vector3d forward = transform.getShipToWorldRotation().transform(new Vector3d(0.0, 0.0, 1.0));
        return rotation + (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
    }

    /**
     * @return the transform of the ship the owner is seated on or placed in, or null if it is in the world
     */
    @Unique
    private static @Nullable ShipTransform vs$shipTransform(final ItemOwner owner, final Vec3 position) {
        LoadedShip ship = null;
        if (owner instanceof final Entity entity) {
            ship = VSGameUtilsKt.getShipMountedTo(entity);
        }
        if (ship == null && VSGameUtilsKt.isBlockInShipyard(owner.level(), position)) {
            ship = VSGameUtilsKt.getLoadedShipManagingPos(owner.level(), VectorConversionsMCKt.toJOML(position));
        }
        if (ship == null) {
            return null;
        }
        return ship instanceof final ClientShip clientShip ? clientShip.getRenderTransform() : ship.getTransform();
    }
}
