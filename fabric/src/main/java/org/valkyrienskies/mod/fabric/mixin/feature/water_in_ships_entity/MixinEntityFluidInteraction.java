package org.valkyrienskies.mod.fabric.mixin.feature.water_in_ships_entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;
import org.joml.primitives.AABBd;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.Ship;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;

/**
 * Makes entities interact with the fluids on ships.
 *
 * <p>Fluid heights, eyes in fluid and currents are all collected in one pass over the blocks touching the entity. After
 * the vanilla pass, the same pass is repeated for every nearby ship with the entity transformed to the ship, adding to
 * what was collected before.
 */
@Mixin(EntityFluidInteraction.class)
public abstract class MixinEntityFluidInteraction {

    /**
     * The fluid interaction box of the entity on the current ship, null when not in ship context
     */
    @Unique
    private AABB vs$shipFluidBox = null;

    @Unique
    private AABB vs$shipBoundingBox = null;

    @Unique
    private final Vector3d vs$shipEyePos = new Vector3d();

    @Unique
    private boolean vs$eyeInWorldFluid = false;

    @WrapMethod(method = "update")
    private boolean updateWithShips(final Entity entity, final boolean ignoreCurrent,
        final Operation<Boolean> original) {
        boolean inFluid = original.call(entity, ignoreCurrent);

        final AABB fluidBox = entity.getFluidInteractionBox();
        if (fluidBox == null || entity.touchingUnloadedChunk()) {
            return inFluid;
        }

        final Level level = entity.level();
        final boolean sealed = ((IEntityDraggingInformationProvider) entity).vs$isInSealedArea();
        final AABB boundingBox = entity.getBoundingBox();
        vs$eyeInWorldFluid = !level.getFluidState(
            BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ())).isEmpty();

        try {
            for (final Ship ship : VSGameUtilsKt.getShipsIntersecting(level, fluidBox)) {
                vs$shipBoundingBox = vs$toShip(ship, boundingBox);
                ship.getWorldToShip().transformPosition(
                    vs$shipEyePos.set(entity.getX(), entity.getEyeY(), entity.getZ()));
                vs$shipFluidBox = vs$toShip(ship, fluidBox);
                inFluid |= original.call(entity, ignoreCurrent) && !sealed;
            }
        } finally {
            vs$shipFluidBox = null;
            vs$shipBoundingBox = null;
        }
        return inFluid;
    }

    @Unique
    private static AABB vs$toShip(final Ship ship, final AABB box) {
        return VectorConversionsMCKt.toMinecraft(
            new AABBd(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).transform(ship.getWorldToShip()));
    }

    @Unique
    private boolean vs$inShipContext() {
        return vs$shipFluidBox != null;
    }

    // region Keep what was collected by the previous passes

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE", target = "Ljava/util/List;removeIf(Ljava/util/function/Predicate;)Z")
    )
    private boolean keepTrackers(final List<?> trackers, final Predicate<?> reset, final Operation<Boolean> original) {
        return !vs$inShipContext() && original.call(trackers, reset);
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/ObjectCollection;forEach(Ljava/util/function/Consumer;)V")
    )
    private void keepCurrents(final ObjectCollection<?> currents, final Consumer<?> reset,
        final Operation<Void> original) {
        if (!vs$inShipContext()) {
            original.call(currents, reset);
        }
    }

    // endregion
    // region Move the entity to the ship

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getFluidInteractionBox()Lnet/minecraft/world/phys/AABB;")
    )
    private AABB useShipFluidBox(final Entity entity, final Operation<AABB> original) {
        return vs$inShipContext() ? vs$shipFluidBox : original.call(entity);
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;")
    )
    private AABB useShipBoundingBox(final Entity entity, final Operation<AABB> original) {
        return vs$inShipContext() ? vs$shipBoundingBox : original.call(entity);
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBlockX()I")
    )
    private int useShipEyeX(final Entity entity, final Operation<Integer> original) {
        return vs$inShipContext() ? Mth.floor(vs$shipEyePos.x) : original.call(entity);
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeY()D")
    )
    private double useShipEyeY(final Entity entity, final Operation<Double> original) {
        return vs$inShipContext() ? vs$shipEyePos.y : original.call(entity);
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBlockZ()I")
    )
    private int useShipEyeZ(final Entity entity, final Operation<Integer> original) {
        return vs$inShipContext() ? Mth.floor(vs$shipEyePos.z) : original.call(entity);
    }

    // endregion

    /**
     * Fluids on ships only matter for the eyes when those are not in a fluid of the world, and sources on ships fill
     * their whole block.
     */
    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;getHeightForCamera(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F")
    )
    private float shipFluidHeightForCamera(final FluidState fluidState, final BlockGetter level, final BlockPos pos,
        final Operation<Float> original) {
        final float height = original.call(fluidState, level, pos);
        if (!vs$inShipContext() || height == Float.NEGATIVE_INFINITY) {
            return height;
        }
        if (vs$eyeInWorldFluid) {
            return Float.NEGATIVE_INFINITY;
        }
        return fluidState.isSource() ? 1 : height;
    }
}
