package org.valkyrienskies.mod.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.api.ValkyrienSkies;
import org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider;

/**
 * Entities in a sealed area of a ship don't touch water, and their eyes are never inside of a fluid.
 */
@Mixin(EntityFluidInteraction.class)
public class MixinEntityFluidInteraction {

    @Unique
    private static boolean vs$isSealed(final Entity entity) {
        return ((IEntityDraggingInformationProvider) entity).vs$isInSealedArea()
            && ValkyrienSkies.isConnectivityEnabled(entity.level().isClientSide());
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/BlockGetter;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;")
    )
    private FluidState ignoreWaterWhenSealed(final BlockGetter level, final BlockPos pos,
        final Operation<FluidState> original, @Local(argsOnly = true) final Entity entity) {
        final FluidState fluidState = original.call(level, pos);
        return fluidState.is(FluidTags.WATER) && vs$isSealed(entity) ? Fluids.EMPTY.defaultFluidState() : fluidState;
    }

    @WrapOperation(
        method = "update",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;getHeightForCamera(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F")
    )
    private float keepEyesDryWhenSealed(final FluidState fluidState, final BlockGetter level, final BlockPos pos,
        final Operation<Float> original, @Local(argsOnly = true) final Entity entity) {
        return vs$isSealed(entity) ? Float.NEGATIVE_INFINITY : original.call(fluidState, level, pos);
    }
}
